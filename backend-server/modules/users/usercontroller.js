const userService = require("./userservice");
const uploadUtil = require("../../utils/upload");

// ── Own Profile ──────────────────────────────────────────────────

exports.getMe = async (req, res, next) => {
  try {
    const user = await userService.getById(req.user.id);
    res.json(user);
  } catch (err) { next(err); }
};

exports.updateMe = async (req, res, next) => {
  try {
    const updated = await userService.updateProfile(req.user.id, req.body);
    res.json(updated);
  } catch (err) { next(err); }
};

// ── Public Profile ───────────────────────────────────────────────

exports.getPublicProfile = async (req, res, next) => {
  try {
    const user = await userService.getPublicById(req.params.id);
    if (!user) return res.status(404).json({ message: "User not found" });
    res.json(user);
  } catch (err) { next(err); }
};

// ── Photo Uploads ────────────────────────────────────────────────

exports.saveimage = async (req, res, next) => {
  try {
    if (!req.file) return res.status(400).json({ message: "No image provided" });
    const imageUrl = await uploadUtil.uploadImage(req.file.buffer, req.file.originalname, "profiles");
    const updatedUser = await userService.updateProfile(req.user.id, { profile_photo_url: imageUrl });
    res.json(updatedUser);
  } catch (err) { next(err); }
};

exports.uploadNid = async (req, res, next) => {
  try {
    const files = req.files;
    if (!files || !files.front || !files.back) {
      return res.status(400).json({ message: "Both NID front and back are required" });
    }
    const { nid_number } = req.body;
    if (!nid_number) return res.status(400).json({ message: "NID number is required" });

    const frontUrl = await uploadUtil.uploadImage(files.front[0].buffer, files.front[0].originalname, "nids");
    const backUrl = await uploadUtil.uploadImage(files.back[0].buffer, files.back[0].originalname, "nids");

    const updatedUser = await userService.updateNidStatus(req.user.id, {
      nid_number, nid_front_url: frontUrl, nid_back_url: backUrl, nid_status: "pending"
    });
    res.json(updatedUser);
  } catch (err) { next(err); }
};

exports.uploadSelfie = async (req, res, next) => {
  try {
    if (!req.file) return res.status(400).json({ message: "Selfie image is required" });
    const selfieUrl = await uploadUtil.uploadImage(req.file.buffer, req.file.originalname, "selfies");
    const updatedUser = await userService.updateSelfie(req.user.id, selfieUrl);
    res.json(updatedUser);
  } catch (err) { next(err); }
};

// ── FCM Token ────────────────────────────────────────────────────

exports.saveFcmToken = async (req, res, next) => {
  try {
    const { fcm_token } = req.body;
    if (!fcm_token) return res.status(400).json({ message: "fcm_token is required" });
    await userService.saveFcmToken(req.user.id, fcm_token);
    res.json({ message: "FCM token registered" });
  } catch (err) { next(err); }
};

// ── Emergency Contacts ───────────────────────────────────────────

exports.getEmergencyContacts = async (req, res, next) => {
  try {
    const contacts = await userService.getEmergencyContacts(req.user.id);
    res.json(contacts);
  } catch (err) { next(err); }
};

exports.addEmergencyContact = async (req, res, next) => {
  try {
    const { name, phone, relationship } = req.body;
    if (!name || !phone) return res.status(400).json({ message: "name and phone are required" });
    const contact = await userService.addEmergencyContact(req.user.id, { name, phone, relationship });
    res.status(201).json(contact);
  } catch (err) {
    if (err.status) return res.status(err.status).json({ message: err.message });
    next(err);
  }
};

exports.deleteEmergencyContact = async (req, res, next) => {
  try {
    await userService.deleteEmergencyContact(req.user.id, req.params.id);
    res.status(204).send();
  } catch (err) {
    if (err.status) return res.status(err.status).json({ message: err.message });
    next(err);
  }
};


