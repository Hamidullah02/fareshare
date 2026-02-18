const app = require("./app");
const pool = require("./config/db");

const PORT = process.env.PORT || 5000;

async function start() {
    try {
        // Test DB connection before accepting requests
        await pool.query("SELECT 1");
        console.log("✅ Database connected");

        app.listen(PORT, () => {
            console.log(`🚀 Server running on port ${PORT}`);
        });
    } catch (err) {
        console.error("❌ Failed to connect to database:", err.message);
        process.exit(1);
    }
}

start();
