require("dotenv").config();
const { createClient } = require("@supabase/supabase-js");

const supabaseUrl = process.env.SUPABASE_URL;
const supabaseKey = process.env.SUPABASE_KEY;

// Lazy singleton — created on first upload, not at startup
let _supabase = null;
function getClient() {
    if (!_supabase) {
        if (!supabaseUrl || !supabaseKey) {
            throw new Error("SUPABASE_URL and SUPABASE_KEY must be set in .env");
        }
        _supabase = createClient(supabaseUrl, supabaseKey);
    }
    return _supabase;
}

/**
 * Uploads a file buffer to Supabase Storage.
 * @param {Buffer} buffer        - File buffer from Multer
 * @param {string} originalName  - Original filename (to extract extension)
 * @param {string} folder        - Bucket folder: 'profiles' | 'nids' | 'selfies'
 * @returns {Promise<string>}    Public URL of the uploaded file
 */
exports.uploadImage = async (buffer, originalName, folder) => {
    const supabase = getClient();
    const ext = originalName.split(".").pop();
    const fileName = `${folder}/${Date.now()}_${Math.random().toString(36).substring(7)}.${ext}`;

    const { error } = await supabase.storage
        .from("fareshare-bucket")
        .upload(fileName, buffer, {
            contentType: `image/${ext}`,
            upsert: false,
        });

    if (error) throw new Error(`Upload failed: ${error.message}`);

    const { data: urlData } = supabase.storage
        .from("fareshare-bucket")
        .getPublicUrl(fileName);

    return urlData.publicUrl;
};
