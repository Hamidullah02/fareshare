/**
 * Simple in-memory rate limiter.
 * Allows 10 requests per minute per IP.
 * No extra packages needed.
 */

const WINDOW_MS = 60 * 1000; // 1 minute
const MAX_REQUESTS = 10;

// Map of IP -> { count, resetAt }
const requests = new Map();

module.exports = (req, res, next) => {
    const ip = req.ip;
    const now = Date.now();

    const record = requests.get(ip);

    if (!record || now > record.resetAt) {
        // First request or window expired — reset
        requests.set(ip, { count: 1, resetAt: now + WINDOW_MS });
        return next();
    }

    if (record.count >= MAX_REQUESTS) {
        return res.status(429).json({ message: "Too many requests. Try again in a minute." });
    }

    record.count++;
    next();
};
