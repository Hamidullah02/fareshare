const { Pool } = require("pg");
const dns = require("dns").promises;
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL is not set.");
  process.exit(1);
}

const RETRY_SIGNALS = ["Connection terminated", "ETIMEDOUT", "ECONNRESET"];

let _pool = null;

/**
 * Resolves the DB hostname to an IPv4 address at first call, then
 * creates a pg Pool using the raw IP — bypassing Render's IPv6-preferring
 * DNS resolution which Supabase's Supavisor session pooler doesn't handle well.
 */
async function ensurePool() {
  if (_pool) return _pool;

  let host;
  let port;
  let user;
  let password;
  let database;

  try {
    const u = new URL(process.env.DB_URL);
    host = u.hostname;
    port = parseInt(u.port) || 5432;
    user = u.username;
    password = decodeURIComponent(u.password);
    database = u.pathname.slice(1);
  } catch (e) {
    console.error("FATAL: Could not parse DB_URL:", e.message);
    process.exit(1);
  }

  // Resolve to IPv4 explicitly — Render's Linux defaults to IPv6 AAAA records
  // but Supabase Supavisor session pooler only reliably accepts IPv4.
  try {
    const [ipv4] = await dns.resolve4(host);
    console.log(`🔌 DB → ${ipv4}:${port}/${database} (${host} resolved to IPv4)`);
    host = ipv4;
  } catch (e) {
    console.warn(`⚠️  IPv4 resolve failed for ${host}, using hostname: ${e.message}`);
    console.log(`🔌 DB → ${host}:${port}/${database}`);
  }

  _pool = new Pool({
    host,
    port,
    user,
    password,
    database,
    ssl: { rejectUnauthorized: false },
    max: 3,
    min: 0,
    idleTimeoutMillis: 10000,
    connectionTimeoutMillis: 15000,
    keepAlive: true,
    keepAliveInitialDelayMillis: 10000,
  });

  _pool.on("error", (err) => {
    console.error("⚠️  pg pool error (non-fatal):", err.message);
  });

  return _pool;
}

const db = {
  async query(text, params) {
    const pool = await ensurePool();
    try {
      return await pool.query(text, params);
    } catch (err) {
      const isRetryable = RETRY_SIGNALS.some((s) => err.message?.includes(s));
      if (isRetryable) {
        console.warn("⚡ DB connection dropped, retrying…");
        return await (await ensurePool()).query(text, params);
      }
      throw err;
    }
  },
  get pool() { return _pool; },
};

module.exports = db;
