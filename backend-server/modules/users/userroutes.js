const express = require("express");
const router = express.Router();
const auth = require("../../middlewares/authmiddleware");
const validate = require("./uservalidation");
const controller = require("./usercontroller");

router.get("/me", auth, controller.getMe);
router.patch("/me", auth, validate, controller.updateMe);

module.exports = router;
