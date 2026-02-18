require("dotenv").config();
const express = require("express");
const path = require("path");

const app = express();

// Middlewares
app.use(express.json());

// Serve test UI
app.use(express.static(path.join(__dirname, "public")));

// Routes
const routes = require("./routes");
app.use("/api", routes);

// Health check
app.get("/", (req, res) => {
  res.json({ status: "FareShare backend running" });
});

// Error handler (must be last)
const errorHandler = require("./middlewares/errormiddleware");
app.use(errorHandler);

module.exports = app;