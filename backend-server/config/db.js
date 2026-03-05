const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL is not set.");
  process.exit(1);
}

const pool = new Pool({
  connectionString: process.env.DB_URL,
  ssl: { rejectUnauthorized: false },
  max: 3,                        // keep low for Supabase free tier limit
  min: 0,                        // don't hold idle connections open
  idleTimeoutMillis: 10000,      // release idle connections after 10 s
  connectionTimeoutMillis: 10000,
  keepAlive: true,               // prevent server-side connection drops
  keepAliveInitialDelayMillis: 10000,
});

pool.on("error", (err) => {
  // Don't crash on stale client errors — pool will create a fresh one
  console.error("⚠️  pg pool error (non-fatal):", err.message);
});

/**
 * query — drop-in replacement for pool.query() that retries once on
 * "Connection terminated unexpectedly" (happens when Render's idle
 * connections get dropped by Supabase before the request arrives).
 */
async function query(text, params) {
  const retryErrors = ["Connection terminated", "ETIMEDOUT", "ECONNRESET"];
  try {
    return await pool.query(text, params);
  } catch (err) {
    const shouldRetry = retryErrors.some((msg) => err.message?.includes(msg));
    if (shouldRetry) {
      console.warn("⚡ DB connection dropped, retrying once…");
      return await pool.query(text, params);
    }
    throw err;
  }
}

// Expose both pool (for transactions) and query (for simple calls)
module.exports = { query, pool };
