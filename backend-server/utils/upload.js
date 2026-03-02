require("dotenv").config();
const { createClient } = require("@supabase/supabase-js");

const supabaseUrl = process.env.SUPABASE_URL;
const supabaseKey = process.env.SUPABASE_KEY;

if (!supabaseUrl || !supabaseKey) {
    console.warn("⚠️ Supabase URL or Key is missing from .env");
}

const supabase = createClient(supabaseUrl, supabaseKey);

/**
 * Uploads a file buffer to Supabase Storage
 * @param {Buffer} buffer - The file buffer from Multer
 * @param {string} originalName - Original file name to extract extension
 * @param {string} folder - The folder name in the bucket (e.g., 'profiles', 'nids')
 * @returns {Promise<string>} The public URL of the uploaded image
 */
exports.uploadImage = async (buffer, originalName, folder) => {
    try {
        const ext = originalName.split(".").pop();
        const fileName = `${folder}/${Date.now()}_${Math.random().toString(36).substring(7)}.${ext}`;

        const { data, error } = await supabase.storage
            .from("fareshare-bucket")
            .upload(fileName, buffer, {
                contentType: `image/${ext}`,
                upsert: false,
            });

        if (error) {
            throw error;
        }

        // Get public URL
        const { data: urlData } = supabase.storage
            .from("fareshare-bucket")
            .getPublicUrl(fileName);

        return urlData.publicUrl;
    } catch (error) {
        console.error("Supabase Upload Error:", error);
        throw new Error("Failed to upload image");
    }
};
