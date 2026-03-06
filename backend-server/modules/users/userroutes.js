const express = require("express");
const router = express.Router();
const multer = require("multer");
const upload = multer({ storage: multer.memoryStorage(), limits: { fileSize: 5 * 1024 * 1024 } }); // 5MB limit
const auth = require("../../middlewares/authmiddleware");
const validate = require("./uservalidation");
const controller = require("./usercontroller");


// ── Own Profile ──────────────────────────────────────────────────
router.get("/me", auth, controller.getMe);
router.patch("/me", auth, validate, controller.updateMe);

// ── Photo Uploads ────────────────────────────────────────────────
router.post("/me/photo", auth, upload.single("image"), controller.saveimage);
router.post("/me/selfie", auth, upload.single("selfie"), controller.uploadSelfie);
router.post(
    "/me/nid",
    auth,
    upload.fields([{ name: "front", maxCount: 1 }, { name: "back", maxCount: 1 }]),
    controller.uploadNid
);

// ── FCM Token ────────────────────────────────────────────────────
router.post("/me/fcm-token", auth, controller.saveFcmToken);

// ── Emergency Contacts ───────────────────────────────────────────
router.get("/me/emergency-contacts", auth, controller.getEmergencyContacts);
router.post("/me/emergency-contacts", auth, controller.addEmergencyContact);
router.delete("/me/emergency-contacts/:id", auth, controller.deleteEmergencyContact);

// ── Public Profile (read-only, safe subset) ──────────────────────
router.get("/:id/public", auth, controller.getPublicProfile);

module.exports = router;


