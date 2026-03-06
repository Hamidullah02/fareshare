const express = require("express");
const router = express.Router();
const db = require("../../config/db");

/**
 * GET /api/diagnostics/db
 * No auth required — for the testdb.html page.
 */
router.get("/db", async (req, res) => {
    const t0 = Date.now();

    // Parse DB_URL for diagnostics (never expose password)
    let dbHost = "unknown";
    let connInfo = {};
    try {
        const u = new URL(process.env.DB_URL || "");
        dbHost = u.hostname;
        connInfo = {
            host: u.hostname,
            port: u.port || "5432 (default)",
            user: u.username,                   // should be postgres.XXXXX (with project ref)
            database: u.pathname.slice(1),       // should be "postgres"
            urlLength: (process.env.DB_URL || "").length, // detect trailing whitespace
        };
    } catch (_) { connInfo = { parseError: true }; }

    try {
        const result = await db.query("SELECT version(), NOW() as server_time");
        const queryMs = Date.now() - t0;

        res.json({
            db: "connected",
            queryMs,
            connInfo,
            isPooler: dbHost.includes("pooler.supabase.com"),
            serverTime: result.rows[0].server_time,
            pgVersion: result.rows[0].version.split(" ").slice(0, 2).join(" "),
        });
    } catch (err) {
        res.status(500).json({
            db: "failed",
            error: err.message,
            connInfo,
            isPooler: dbHost.includes("pooler.supabase.com"),
            hint: [
                connInfo.user && !connInfo.user.includes(".")
                    ? "⚠ Username should be postgres.XXXXX (with project ref), not just 'postgres'"
                    : null,
                dbHost.includes("supabase.co") && !dbHost.includes("pooler")
                    ? "⚠ Direct Supabase host — change to pooler URL"
                    : null,
                "Check DB_URL in Render environment variables",
            ].filter(Boolean),
        });
    }
});

module.exports = router;
