const express = require("express");
const router = express.Router();
const controller = require("./auth.controller");

router.post("/session", controller.createSession);
router.post("/refresh", controller.refreshToken);
router.post("/logout", controller.logout);

module.exports = router;
