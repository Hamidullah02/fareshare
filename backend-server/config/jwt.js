module.exports = {
  accessSecret: process.env.JWT_ACCESS_SECRET,
  accessExpiry: process.env.JWT_ACCESS_EXPIRES || "15m",
  refreshSecret: process.env.JWT_REFRESH_SECRET || "super_secret_refresh",
  refreshExpiry: process.env.JWT_REFRESH_EXPIRES || "30d",
};
