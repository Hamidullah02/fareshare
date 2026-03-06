const express = require("express");
const router = express.Router();
const db = require("../../config/db");

/**
 * GET /api/diagnostics/db
 * No auth required — for the testdb.html page.
 * Returns DB connectivity status, round-trip time, and host info.
 */
router.get("/db", async (req, res) => {
    const t0 = Date.now();

    // Extract hostname from DB_URL for diagnosis
    let dbHost = "unknown";
    try {
        const url = new URL(process.env.DB_URL || "");
        dbHost = url.hostname;
    } catch (_) { }

    try {
        const result = await db.query("SELECT version(), NOW() as server_time");
        const queryMs = Date.now() - t0;

        res.json({
            db: "connected",
            queryMs,
            dbHost,
            isPooler: dbHost.includes("pooler.supabase.com"),
            serverTime: result.rows[0].server_time,
            pgVersion: result.rows[0].version.split(" ").slice(0, 2).join(" "),
        });
    } catch (err) {
        res.status(500).json({
            db: "failed",
            error: err.message,
            dbHost,
            isPooler: dbHost.includes("pooler.supabase.com"),
            hint: dbHost.includes("supabase.co") && !dbHost.includes("pooler")
                ? "Direct Supabase host detected — change DB_URL to the Session pooler URL (aws-0-*.pooler.supabase.com:5432)"
                : "Check DB_URL in Render environment variables",
        });
    }
});

module.exports = router;
