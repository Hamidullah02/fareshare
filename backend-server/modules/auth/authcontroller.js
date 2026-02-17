const authService = require("./auth.service");

exports.createSession = async (req, res, next) => {
  try {
    const { firebaseToken } = req.body;
    if (!firebaseToken) {
      return res.status(400).json({ message: "Firebase token required" });
    }

    const tokens = await authService.createSession(firebaseToken);
    res.json(tokens);
  } catch (err) {
    next(err);
  }
};

exports.refreshToken = async (req, res, next) => {
  try {
    const { refreshToken } = req.body;
    const tokens = await authService.refreshSession(refreshToken);
    res.json(tokens);
  } catch (err) {
    next(err);
  }
};

exports.logout = async (req, res) => {
  res.json({ message: "Logged out" });
};
