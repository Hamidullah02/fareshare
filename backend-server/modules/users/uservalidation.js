/**
 * Validates request body for PATCH /users/me
 */
module.exports = (req, res, next) => {
    const { full_name, gender, date_of_birth } = req.body;

    if (full_name !== undefined && typeof full_name !== "string") {
        return res.status(400).json({ message: "full_name must be a string" });
    }

    if (gender !== undefined && !["male", "female", "other"].includes(gender)) {
        return res.status(400).json({ message: "gender must be male, female, or other" });
    }

    if (date_of_birth !== undefined) {
        const d = new Date(date_of_birth);
        if (isNaN(d.getTime())) {
            return res.status(400).json({ message: "date_of_birth must be a valid date (YYYY-MM-DD)" });
        }
    }

    next();
};
