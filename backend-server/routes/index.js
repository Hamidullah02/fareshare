const express = require("express");
const router = express.Router();

const authRoutes = require("../modules/auth/authroute");
const userRoutes = require("../modules/users/userroutes");
const rideRoutes = require("../modules/ride/rideroutes");
const diagnosticsRoutes = require("../modules/diagnostics/diagnosticsroute");

// mount routes
router.use("/auth", authRoutes);
router.use("/users", userRoutes);
router.use("/rides", rideRoutes);
router.use("/diagnostics", diagnosticsRoutes);

module.exports = router;
