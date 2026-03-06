const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL is not set.");
  process.exit(1);
}

// Log what we're connecting to (no password)
try {
  const u = new URL(process.env.DB_URL.split("?")[0]);
  console.log(`🔌 DB → ${u.hostname}:${u.port || 5432}/${u.pathname.slice(1)} (user: ${u.username})`);
} catch (_) { }

// If using port 6543 (PgBouncer transaction mode), disable prepared statements
const connectionString = process.env.DB_URL.includes(":6543")
  ? (process.env.DB_URL.includes("pgbouncer=true")
    ? process.env.DB_URL
    : process.env.DB_URL + (process.env.DB_URL.includes("?") ? "&" : "?") + "pgbouncer=true")
  : process.env.DB_URL;

const pool = new Pool({
  connectionString,
  ssl: { rejectUnauthorized: false },
  max: 3,
  min: 0,
  idleTimeoutMillis: 10000,
  connectionTimeoutMillis: 15000,
  keepAlive: true,
  keepAliveInitialDelayMillis: 10000,
});

pool.on("error", (err) => {
  console.error("⚠️  pg pool error:", err.message);
});

const RETRY_SIGNALS = ["Connection terminated", "ETIMEDOUT", "ECONNRESET"];

const db = {
  async query(text, params) {
    try {
      return await pool.query(text, params);
    } catch (err) {
      const isRetryable = RETRY_SIGNALS.some((s) => err.message?.includes(s));
      if (isRetryable) {
        console.warn("⚡ DB connection dropped, retrying…");
        return await pool.query(text, params);
      }
      throw err;
    }
  },
  get pool() { return pool; },
};

module.exports = db;
