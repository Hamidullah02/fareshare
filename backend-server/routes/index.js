const express = require("express");
const router = express.Router();

const authRoutes = require("../modules/auth/authroute");
const userRoutes = require("../modules/users/userroutes");

// mount routes
router.use("/auth", authRoutes);
router.use("/users", userRoutes);

module.exports = router;
