const express = require("express");
const router = express.Router();

const authRoutes = require("../modules/auth/authroute");
const userRoutes = require("../modules/users/userroutes");
const rideRoutes = require("../modules/ride/rideroutes");

// mount routes
router.use("/auth", authRoutes);
router.use("/users", userRoutes);
router.use("/rides", rideRoutes);

module.exports = router;
