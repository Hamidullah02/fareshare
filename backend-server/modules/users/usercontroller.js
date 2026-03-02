const userService = require("./userservice");

exports.getMe = async (req, res, next) => {
  try {
    const user = await userService.getById(req.user.id);
    res.json(user);
  } catch (err) {
    next(err);
  }
};

exports.updateMe = async (req, res, next) => {
  try {
    const updated = await userService.updateProfile(req.user.id, req.body);
    res.json(updated);
  } catch (err) {
    next(err);
  }
};

const uploadUtil = require("../../utils/upload");

exports.saveimage = async (req, res, next) => {
  try {
    if (!req.file) return res.status(400).json({ message: "No image provided" });

    // Upload to Supabase
    const imageUrl = await uploadUtil.uploadImage(
      req.file.buffer,
      req.file.originalname,
      "profiles"
    );

    // Save URL to DB
    const updatedUser = await userService.updateProfile(req.user.id, {
      profile_photo_url: imageUrl
    });

    res.json(updatedUser);
  } catch (err) {
    next(err);
  }
};

exports.uploadNid = async (req, res, next) => {
  try {
    const files = req.files; // Expecting { front: [file], back: [file] }
    if (!files || !files.front || !files.back) {
      return res.status(400).json({ message: "Both NID front and back images are required" });
    }

    const { nid_number } = req.body;
    if (!nid_number) {
      return res.status(400).json({ message: "NID number is required" });
    }

    const frontUrl = await uploadUtil.uploadImage(
      files.front[0].buffer,
      files.front[0].originalname,
      "nids"
    );
    const backUrl = await uploadUtil.uploadImage(
      files.back[0].buffer,
      files.back[0].originalname,
      "nids"
    );

    const updatedUser = await userService.updateNidStatus(req.user.id, {
      nid_number,
      nid_front_url: frontUrl,
      nid_back_url: backUrl,
      nid_status: "pending"
    });

    res.json(updatedUser);
  } catch (err) {
    next(err);
  }
};

exports.uploadSelfie = async (req, res, next) => {
  try {
    if (!req.file) return res.status(400).json({ message: "Selfie image is required" });

    const selfieUrl = await uploadUtil.uploadImage(
      req.file.buffer,
      req.file.originalname,
      "selfies"
    );

    const updatedUser = await userService.updateSelfie(req.user.id, selfieUrl);

    res.json(updatedUser);
  } catch (err) {
    next(err);
  }
};
