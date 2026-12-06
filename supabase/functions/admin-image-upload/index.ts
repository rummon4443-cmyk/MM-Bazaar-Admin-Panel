import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { ...cors, "Content-Type": "application/json" },
  });

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);

  const authHeader = req.headers.get("Authorization");
  if (!authHeader?.startsWith("Bearer ")) {
    return reply({ error: "Authentication required" }, 401);
  }

  const url = Deno.env.get("SUPABASE_URL") || "";
  const anon = Deno.env.get("SUPABASE_ANON_KEY") || "";
  const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !anon || !service) {
    return reply({ error: "Supabase function secrets are missing" }, 500);
  }

  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return reply({ error: "Invalid JSON body" }, 400);
  }

  const encoded = typeof body.image_base64 === "string" ? body.image_base64 : "";
  if (!encoded || encoded.length > 7 * 1024 * 1024) {
    return reply({ error: "Image payload is missing or too large" }, 413);
  }
  if (body.content_type !== "image/jpeg") {
    return reply({ error: "Only JPEG images are accepted" }, 415);
  }

  const userClient = createClient(url, anon, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: allowed, error: authError } = await userClient.rpc("admin_can_manage_products");
  if (authError || allowed !== true) {
    return reply({ error: "আপনার ছবি আপলোড করার অনুমতি নেই" }, 403);
  }

  let bytes: Uint8Array;
  try {
    const binary = atob(encoded);
    if (binary.length === 0 || binary.length > 5 * 1024 * 1024) {
      return reply({ error: "Image must be between 1 byte and 5 MB" }, 413);
    }
    bytes = Uint8Array.from(binary, (character) => character.charCodeAt(0));
  } catch {
    return reply({ error: "Invalid Base64 image data" }, 400);
  }

  // The Android uploader always encodes JPEG. Verify its signature before storage.
  if (bytes.length < 3 || bytes[0] !== 0xff || bytes[1] !== 0xd8 || bytes[2] !== 0xff) {
    return reply({ error: "Uploaded content is not a valid JPEG" }, 415);
  }

  const admin = createClient(url, service, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: userData, error: userError } = await userClient.auth.getUser();
  if (userError || !userData.user) return reply({ error: "Invalid user session" }, 401);

  const objectPath = `admin/${userData.user.id}/${crypto.randomUUID()}.jpg`;
  const { error: uploadError } = await admin.storage
    .from("product-images")
    .upload(objectPath, bytes, {
      contentType: "image/jpeg",
      cacheControl: "31536000",
      upsert: false,
    });
  if (uploadError) {
    return reply({ error: `Supabase Storage upload failed: ${uploadError.message}` }, 500);
  }

  const { data } = admin.storage.from("product-images").getPublicUrl(objectPath);
  return reply({ public_url: data.publicUrl, path: objectPath });
});
