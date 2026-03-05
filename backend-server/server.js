const app = require("./app");
const pool = require("./config/db");

const PORT = process.env.PORT || 5000;

app.listen(PORT, async () => {
    console.log(`🚀 Server running on port ${PORT}`);

    try {
        await pool.query("SELECT 1");
        console.log("✅ Database connected");
    } catch (err) {
        console.error("❌ Failed to connect to database:", err.message);
    }
});