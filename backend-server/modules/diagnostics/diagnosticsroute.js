const express = require("express");
const router = express.Router();
const pool = require("../../config/db");

// GET /api/diagnostics/db — quick sanity check for the database connection
router.get("/db", async (req, res) => {
    try {
        const result = await pool.query("SELECT NOW() AS server_time, version() AS pg_version");
        const { host, port, database } = pool.options || {};
        res.json({
            db: "connected",
            server_time: result.rows[0].server_time,
            pg_version: result.rows[0].pg_version.split(" ").slice(0, 2).join(" "),
            host, port, database,
        });
    } catch (err) {
        res.status(500).json({ db: "failed", error: err.message });
    }
});

module.exports = router;
