const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL is not set.");
  process.exit(1);
}

const pgPool = new Pool({
  connectionString: process.env.DB_URL,
  ssl: { rejectUnauthorized: false },
  max: 3,
  min: 0,
  idleTimeoutMillis: 10000,
  connectionTimeoutMillis: 10000,
  keepAlive: true,
  keepAliveInitialDelayMillis: 10000,
});

pgPool.on("error", (err) => {
  console.error("⚠️  pg pool error (non-fatal):", err.message);
});

const RETRY_SIGNALS = ["Connection terminated", "ETIMEDOUT", "ECONNRESET"];

/**
 * Exported as an object so every service can keep using:
 *   const pool = require("../../config/db");
 *   pool.query(sql, params);
 *
 * .query() retries once on transient connection drops that happen
 * when Render's idle connections are reset by Supabase.
 */
const db = {
  // Retry-wrapped query — use this everywhere
  async query(text, params) {
    try {
      return await pgPool.query(text, params);
    } catch (err) {
      const isRetryable = RETRY_SIGNALS.some((s) => err.message?.includes(s));
      if (isRetryable) {
        console.warn("⚡ DB connection dropped, retrying…");
        return await pgPool.query(text, params);
      }
      throw err;
    }
  },

  // Expose raw pool for transaction blocks (BEGIN/COMMIT/ROLLBACK)
  get pool() { return pgPool; },
};

module.exports = db;
