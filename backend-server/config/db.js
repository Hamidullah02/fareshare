const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL environment variable is not set.");
  process.exit(1);
}

// Single connection pool — shared across the whole app
const pool = new Pool({
  connectionString: process.env.DB_URL,
  ssl: { rejectUnauthorized: false },
});

module.exports = pool;
