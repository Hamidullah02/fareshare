const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL environment variable is not set.");
  process.exit(1);
}

// Append pgbouncer=true so prepared statements are disabled
// (required when using Supabase connection pooler on port 6543)
const connectionString = process.env.DB_URL.includes("pgbouncer=true")
  ? process.env.DB_URL
  : `${process.env.DB_URL}?pgbouncer=true`;

const pool = new Pool({
  connectionString,
  ssl: { rejectUnauthorized: false },
  // Sane connection limits for Render free tier + PgBouncer
  max: 5,
  idleTimeoutMillis: 30000,
  connectionTimeoutMillis: 5000,
});

module.exports = pool;
