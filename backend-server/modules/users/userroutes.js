const express = require("express");
const router = express.Router();
const multer = require("multer");

// Use memory storage for Multer since we upload buffers straight to Supabase
const upload = multer({ storage: multer.memoryStorage() });

const auth = require("../../middlewares/authmiddleware");
const validate = require("./uservalidation");
const controller = require("./usercontroller");

router.get("/me", auth, controller.getMe);
router.patch("/me", auth, validate, controller.updateMe);
router.post("/me/image", auth, upload.single("image"), controller.saveimage);
router.post("/me/selfie", auth, upload.single("selfie"), controller.uploadSelfie);
router.post(
    "/me/nid",
    auth,
    upload.fields([{ name: "front", maxCount: 1 }, { name: "back", maxCount: 1 }]),
    controller.uploadNid
);


module.exports = router;
