require("dotenv").config();
const cloudinary = require("cloudinary").v2;
const streamifier = require("streamifier");

// Configure Cloudinary from the environment variables the user provided
cloudinary.config({
    cloud_name: process.env.CLOUD_NAME,
    api_key: process.env.STORAGE_API,
    api_secret: process.env.STORAGE_API_SECRET,
});

/**
 * Uploads a file buffer     directly to Cloudinary via stream.
 * @param {Buffer} buffer        - File buffer from Multer memory limits
 * @param {string} originalName  - Original filename (kept for logging/fallback)
 * @param {string} folder        - Bucket folder: 'profiles' | 'nids' | 'selfies'
 * @returns {Promise<string>}    Secure HTTPS URL of the uploaded image
 */
exports.uploadImage = (buffer, originalName, folder) => {
    return new Promise((resolve, reject) => {
        if (!process.env.STORAGE_API || !process.env.STORAGE_API_SECRET || !process.env.CLOUD_NAME) {
            return reject(new Error("Cloudinary credentials missing in .env (CLOUD_NAME, STORAGE_API, STORAGE_API_SECRET)"));
        }

        const ext = originalName.split(".").pop();
        const publicId = `${Date.now()}_${Math.random().toString(36).substring(7)}`;

        const uploadStream = cloudinary.uploader.upload_stream(
            {
                folder: `fareshare/${folder}`,
                public_id: publicId,
                resource_type: "image",
                format: ext !== "blob" ? ext : "jpg", // default to jpg if unknown
            },
            (error, result) => {
                if (result) {
                    resolve(result.secure_url);
                } else {
                    reject(new Error(`Cloudinary Upload failed: ${error?.message || 'Unknown error'}`));
                }
            }
        );

        // Turn the buffer into a readable stream and pipe it to Cloudinary
        streamifier.createReadStream(buffer).pipe(uploadStream);
    });
};
