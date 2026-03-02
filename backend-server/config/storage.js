require('dotenv').config();

if(!process.env.SUPABASE_URL || !process.env.SUPABASE_KEY) {
  console.error("Supabase credentials are not set in environment variables.");
  process.exit(1);
}

const {storageclient}=require('@supabase/storage-js');

const STORAGE_URL=`${process.env.SUPABASE_URL}/storage/v1`;
const SERVICE_KEY=process.env.SUPABASE_KEY;

const storageclient=new storageclient(STORAGE_URL, {
    apikey: SERVICE_KEY,
    Authorization: `Bearer ${SERVICE_KEY}`,
});

module.exports = storageclient; 
