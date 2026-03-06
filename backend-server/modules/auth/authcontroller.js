const authService = require("./authservice");

exports.createSession = async (req, res, next) => {
  try {
    const { firebaseToken } = req.body;
    const ip = req.ip;
    const userAgent = req.headers["user-agent"];

    if (!firebaseToken) return res.status(400).json({ message: "Firebase token required" });

    const result = await authService.createSession(firebaseToken, ip, userAgent);

    res.json({
      accessToken: result.accessToken,
      refreshToken: result.refreshToken,
      user: {
        id: result.user.id,
        phone_number: result.user.phone_number,
        nid_status: result.user.nid_status,
        trust_score: result.user.trust_score,
      },
    });
  } catch (err) {
    next(err);
  }
};

exports.refreshToken = async (req, res, next) => {
  try {
    const { refreshToken } = req.body;
    if (!refreshToken) return res.status(400).json({ message: "Refresh token required" });

    const result = await authService.refreshAccessToken(refreshToken);
    res.json(result);
  } catch (err) {
    next(err);
  }
};

exports.logout = async (req, res, next) => {
  try {
    const { refreshToken } = req.body;
    if (!refreshToken) return res.status(400).json({ message: "Refresh token required" });

    await authService.logout(refreshToken);
    res.json({ message: "Logged out successfully" });
  } catch (err) {
    next(err);
  }
};


