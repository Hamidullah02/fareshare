// Validates request body for PATCH /users/me

module.exports = (req, res, next) => {
    const { full_name, gender, date_of_birth, community_tag } = req.body;

    if (full_name !== undefined) {
        if (typeof full_name !== "string" || full_name.trim().length < 2) {
            return res.status(400).json({ message: "full_name must be at least 2 characters" });
        }
    }

    if (gender !== undefined && !["male", "female", "other"].includes(gender)) {
        return res.status(400).json({ message: "gender must be male, female, or other" });
    }

    if (date_of_birth !== undefined) {
        const d = new Date(date_of_birth);
        if (isNaN(d.getTime())) {
            return res.status(400).json({ message: "date_of_birth must be a valid date (YYYY-MM-DD)" });
        }
        // Must be at least 16 years old
        const minAge = new Date();
        minAge.setFullYear(minAge.getFullYear() - 16);
        if (d > minAge) {
            return res.status(400).json({ message: "User must be at least 16 years old" });
        }
    }

    if (community_tag !== undefined && typeof community_tag !== "string") {
        return res.status(400).json({ message: "community_tag must be a string" });
    }

    next();
};


