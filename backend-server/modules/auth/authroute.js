const express = require("express");
const router = express.Router();
const controller = require("./authcontroller");

router.post("/session", controller.createSession);  // login
router.post("/refresh", controller.refreshToken);   // refresh access token
router.post("/logout", controller.logout);                     // logout

module.exports = router;
