const jwt = require("jsonwebtoken");
const { accessSecret } = require("../config/jwt");

module.exports = (req, res, next) => {
  const auth = req.headers.authorization;
  if (!auth) return res.status(401).json({ message: "Unauthorized" });

  const token = auth.split(" ")[1];

  try {
    req.user = jwt.verify(token, accessSecret);
    next();
  } catch {
    res.status(401).json({ message: "Invalid token" });
  }
};
