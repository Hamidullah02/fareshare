const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL is not set.");
  process.exit(1);
}

const pool = new Pool({
  connectionString: process.env.DB_URL,
  // SSL required for Render's external URL, not needed on internal network
  ssl: process.env.DB_URL.includes("render.com")
    ? { rejectUnauthorized: false }
    : false,
  max: 5,
  idleTimeoutMillis: 30000,
  connectionTimeoutMillis: 10000,
});

pool.on("error", (err) => {
  console.error("pg pool error:", err.message);
});

module.exports = pool;
