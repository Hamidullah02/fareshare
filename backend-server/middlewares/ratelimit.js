const requests = new Map();

/**
 * Simple in-memory rate limiter: max 10 requests per minute per IP.
 * Suitable for MVP — replace with redis-based solution for production.
 */
module.exports = function rateLimit(req, res, next) {
    const ip = req.ip || req.connection.remoteAddress || "unknown";
    const now = Date.now();
    const window = 60 * 1000; // 1 minute
    const max = 10;

    const entry = requests.get(ip) || { count: 0, start: now };

    if (now - entry.start > window) {
        // Reset window
        requests.set(ip, { count: 1, start: now });
        return next();
    }

    if (entry.count >= max) {
        return res.status(429).json({ message: "Too many requests, please try again later." });
    }

    entry.count++;
    requests.set(ip, entry);
    next();
};
