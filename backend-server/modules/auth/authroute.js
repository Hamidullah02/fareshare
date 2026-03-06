const express = require("express");
const router = express.Router();
const rateLimit = require("../../middlewares/ratelimit");
const controller = require("./authcontroller");

router.post("/session", rateLimit, controller.createSession);  // login
router.post("/refresh", rateLimit, controller.refreshToken);   // refresh access token
router.post("/logout", controller.logout);                     // logout

module.exports = router;


