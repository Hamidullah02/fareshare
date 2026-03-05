/**
 * Migration script — run once to set up the database.
 * Usage: node db/migrate.js
 */
require("dotenv").config();
const fs = require("fs");
const path = require("path");
const { Pool } = require("pg");

const pool = new Pool({
    connectionString: process.env.DB_URL,
    ssl: { rejectUnauthorized: false },
});

// SQL files to run in order (order matters for foreign keys)
const migrations = [
    "./db/auth/user.sql",
    "./db/auth/session.sql",
    "./db/auth/login_logs.sql",
    // Phase 1 — User extension
    "./db/users/extend_users.sql",
    "./db/users/emergency_contacts.sql",
    // Phase 2 — Rides
    "./db/rides/rides.sql",
];

async function migrate() {
    console.log("🔄 Running migrations...");

    for (const filePath of migrations) {
        const fullPath = path.resolve(filePath);
        const sql = fs.readFileSync(fullPath, "utf-8");

        try {
            await pool.query(sql);
            console.log(`✅ ${filePath}`);
        } catch (err) {
            console.error(`❌ Failed: ${filePath}\n   ${err.message}`);
            process.exit(1);
        }
    }

    console.log("✅ All migrations complete.");
    await pool.end();
}

migrate();
