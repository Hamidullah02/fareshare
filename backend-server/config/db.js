const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL is not set.");
  process.exit(1);
}

try {
  const u = new URL(process.env.DB_URL.split("?")[0]);
  console.log(`🔌 DB → ${u.hostname}:${u.port || 5432}/${u.pathname.slice(1)}`);
} catch (_) { }

const pool = new Pool({
  connectionString: process.env.DB_URL,
  // SSL: needed for external Render URL, not for internal — this works for both
  ssl: process.env.DB_URL.includes("render.com")
    ? { rejectUnauthorized: false }
    : false,
  max: 5,
  min: 0,
  idleTimeoutMillis: 30000,
  connectionTimeoutMillis: 10000,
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
        console.warn("⚡ Retrying query after connection drop…");
        return await pool.query(text, params);
      }
      throw err;
    }
  },
  get pool() { return pool; },
};

module.exports = db;
