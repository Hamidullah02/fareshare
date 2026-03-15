const express = require("express");
const router = express.Router();
const auth = require("../../middlewares/authmiddleware");
const controller = require("./ridecontroller");

// ── Route Options (must be before /:id routes) ──────────────────
router.post("/route-options", auth, controller.getRouteOptions);

// ── Rides ────────────────────────────────────────────────────────
router.post("/", auth, controller.createRide);
router.get("/nearby", auth, controller.getNearbyRides);
router.get("/mine", auth, controller.getMyRides);
router.get("/:id", auth, controller.getRideById);
router.patch("/:id", auth, controller.updateRide);
router.delete("/:id", auth, controller.cancelRide);
router.patch("/:id/lock", auth, controller.lockRide);
router.patch("/:id/complete", auth, controller.completeRide);
router.delete("/:id/delete", auth, controller.deleteRide);

// ── Join Requets ────────────────────────────────────────────────
router.post("/:id/join", auth, controller.joinRide);
router.delete("/:id/leave", auth, controller.leaveRide);
router.get("/:id/join", auth, controller.getJoinRequests);
router.post("/:id/join/:reqId/approve", auth, controller.approveJoinRequest);
router.post("/:id/join/:reqId/reject", auth, controller.rejectJoinRequest);

// ── Ratings ──────────────────────────────────────────────────────
router.post("/:id/rate", auth, controller.rateRide);

module.exports = router;

