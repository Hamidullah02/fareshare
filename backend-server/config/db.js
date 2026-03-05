const { Pool } = require("pg");
require("dotenv").config();

if (!process.env.DB_URL) {
  console.error("FATAL: DB_URL environment variable is not set.");
  process.exit(1);
}

// Use DB_URL directly — must be the Supabase Session-Mode pooler URL:
// postgresql://postgres.[ref]:[pass]@aws-0-[region].pooler.supabase.com:5432/postgres
// (Session mode, NOT transaction mode. Get it from Supabase → Settings → Database → Connection Pooling)
const pool = new Pool({
  connectionString: process.env.DB_URL,
  ssl: { rejectUnauthorized: false },
  max: 5,
  idleTimeoutMillis: 30000,
  connectionTimeoutMillis: 8000,
});

pool.on("error", (err) => {
  console.error("Unexpected pool client error:", err.message);
});

module.exports = pool;
