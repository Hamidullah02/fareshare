const express = require("express");
const router = express.Router();

const authRoutes = require("../modules/auth/authroute");
const userRoutes = require("../modules/users/userroutes");
const rideRoutes = require("../modules/ride/rideroutes");
const pool = require("../config/db");

// mount routes
router.use("/auth", authRoutes);
router.use("/users", userRoutes);
router.use("/rides", rideRoutes);

// diagnostic route for testdb.html
router.get("/diagnostics/db", async (req, res) => {
    const t0 = performance.now();
    try {
        await pool.query("SELECT 1");
        const ms = Math.round(performance.now() - t0);

        // safely extract the host from the connection string to show to user
        let host = "unknown";
        if (process.env.DB_URL) {
            try {
                const url = new URL(process.env.DB_URL);
                host = url.hostname;
            } catch (e) { }
        }

        res.json({ db: "connected", queryMs: ms, dbHost: host });
    } catch (err) {
        let host = "unknown";
        if (process.env.DB_URL && process.env.DB_URL.includes("@")) {
            host = process.env.DB_URL.split("@")[1].split(":")[0].split("/")[0];
        }
        res.status(500).json({ error: err.message, db: "failed", dbHost: host });
    }
});

module.exports = router;
