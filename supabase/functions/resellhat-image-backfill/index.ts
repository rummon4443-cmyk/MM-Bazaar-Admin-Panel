import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-cron-token",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { ...cors, "Content-Type": "application/json" },
  });

function safeImage(value: unknown): string {
  const raw = String(value || "").trim();
  if (!raw) return "";
  try {
    const u = new URL(raw);
    if (u.protocol !== "https:") return "";
    if (!(u.hostname === "resellhat.com" || u.hostname.endsWith(".resellhat.com") ||
          u.hostname === "i.ibb.co" || u.hostname.endsWith(".ibb.co"))) return "";
    return u.toString();
  } catch { return ""; }
}

async function mirrorImage(admin: any, sourceUrl: string, supplierProductId: string): Promise<string> {
  const response = await fetch(sourceUrl, {
    method: "GET",
    redirect: "error",
    headers: { Accept: "image/jpeg,image/png,image/webp" },
    signal: AbortSignal.timeout(20000),
  });
  if (!response.ok) throw new Error(`Image source HTTP ${response.status}`);
  const contentType = (response.headers.get("content-type") || "").split(";")[0].trim().toLowerCase();
  const extensions: Record<string, string> = {
    "image/jpeg": "jpg", "image/png": "png", "image/webp": "webp",
  };
  const extension = extensions[contentType];
  if (!extension) throw new Error("Unsupported image content type");
  const maxBytes = 5 * 1024 * 1024;
  const declaredLength = Number(response.headers.get("content-length") || 0);
  if (declaredLength > maxBytes || !response.body) throw new Error("Image is too large or has no body");

  const reader = response.body.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel();
        throw new Error("Image exceeds 5 MB limit");
      }
      chunks.push(value);
    }
  } finally {
    reader.releaseLock();
  }
  if (!total) throw new Error("Image is empty");
  const bytes = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }

  const jpeg = bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff;
  const png = bytes.length >= 8 && bytes[0] === 0x89 && bytes[1] === 0x50 &&
    bytes[2] === 0x4e && bytes[3] === 0x47 && bytes[4] === 0x0d &&
    bytes[5] === 0x0a && bytes[6] === 0x1a && bytes[7] === 0x0a;
  const webp = bytes.length >= 12 && String.fromCharCode(...bytes.slice(0, 4)) === "RIFF" &&
    String.fromCharCode(...bytes.slice(8, 12)) === "WEBP";
  if ((contentType === "image/jpeg" && !jpeg) || (contentType === "image/png" && !png) ||
      (contentType === "image/webp" && !webp)) {
    throw new Error("Image content does not match MIME type");
  }

  // Keep public object paths independent of internal supplier identifiers.
  const idBytes = new TextEncoder().encode(supplierProductId + "\u0000");
  const digestInput = new Uint8Array(idBytes.length + bytes.length);
  digestInput.set(idBytes, 0);
  digestInput.set(bytes, idBytes.length);
  const digest = await crypto.subtle.digest("SHA-256", digestInput);
  const fingerprint = Array.from(new Uint8Array(digest)).slice(0, 12)
    .map((byte) => byte.toString(16).padStart(2, "0")).join("");
  const objectPath = `catalog/${fingerprint}.${extension}`;
  const { error } = await admin.storage.from("product-images").upload(objectPath, bytes, {
    contentType, cacheControl: "31536000", upsert: true,
  });
  if (error) throw new Error(`Storage upload failed: ${error.message}`);
  return admin.storage.from("product-images").getPublicUrl(objectPath).data.publicUrl;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);

  const authHeader = req.headers.get("Authorization");
  const cronToken = req.headers.get("x-cron-token");
  const url = Deno.env.get("SUPABASE_URL") || "";
  const anon = Deno.env.get("SUPABASE_ANON_KEY") || "";
  const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !anon || !service) return reply({ error: "Supabase secrets are missing" }, 500);
  if (!cronToken && !authHeader?.startsWith("Bearer ")) {
    return reply({ error: "Authentication required" }, 401);
  }

  const admin = createClient(url, service, { auth: { persistSession: false, autoRefreshToken: false } });
  let authorizedByCron = false;
  if (cronToken) {
    const { data: cronAllowed, error: cronAuthError } = await admin.rpc(
      "validate_resellhat_cron_token",
      { p_token: cronToken },
    );
    authorizedByCron = !cronAuthError && cronAllowed === true;
  }

  if (!authorizedByCron) {
    if (!authHeader?.startsWith("Bearer ")) {
      return reply({ error: "Invalid scheduled migration token" }, 403);
    }
    const userClient = createClient(url, anon, { global: { headers: { Authorization: authHeader } } });
    const { data: allowed, error: authError } = await userClient.rpc("admin_can_manage_products");
    if (authError || allowed !== true) return reply({ error: "আপনার অনুমতি নেই" }, 403);
  }

  let body: Record<string, unknown> = {};
  try { body = await req.json(); } catch { return reply({ error: "Invalid JSON" }, 400); }
  const cursor = typeof body.cursor === "string" && body.cursor ? body.cursor : null;
  const batchSize = Math.min(20, Math.max(1, Number(body.limit) || 20));
  const supplierId = "fw2EDBdANABh1eilCTXd";
  let query = admin.from("products").select("id,supplier_product_id,image_url")
    .eq("supplier_id", supplierId).order("id", { ascending: true }).limit(batchSize);
  if (cursor) query = query.gt("id", cursor);
  const { data: rows, error: queryError } = await query;
  if (queryError) return reply({ error: queryError.message }, 500);

  let migrated = 0;
  let failed = 0;
  let skipped = 0;
  const errors: Array<{ product_id: string; reason: string }> = [];
  const batchRows = rows || [];
  // Four concurrent downloads keep each Edge Function invocation comfortably
  // below the runtime limit even when individual source hosts are slow.
  for (let i = 0; i < batchRows.length; i += 4) {
    await Promise.all(batchRows.slice(i, i + 4).map(async (row: any) => {
      const sourceUrl = safeImage(row.image_url);
      if (!sourceUrl) { skipped++; return; }
      try {
        const publicUrl = await mirrorImage(admin, sourceUrl, String(row.supplier_product_id || row.id));
        const { data: changed, error: updateError } = await admin.from("products")
          .update({ image_url: publicUrl })
          .eq("id", row.id)
          .eq("image_url", row.image_url)
          .select("id");
        if (updateError) throw updateError;
        if (changed?.length) {
          const { error: sourceError } = await admin.from("supplier_product_image_sources").upsert({
            supplier_id: supplierId,
            supplier_product_id: String(row.supplier_product_id || row.id),
            source_url: sourceUrl,
            updated_at: new Date().toISOString(),
          }, { onConflict: "supplier_id,supplier_product_id" });
          if (sourceError) throw new Error(`Image source cache write failed: ${sourceError.message}`);
          migrated++;
        } else skipped++;
      } catch (error) {
        failed++;
        if (errors.length < 10) errors.push({
          product_id: String(row.supplier_product_id || row.id),
          reason: error instanceof Error ? error.message : "Unknown image error",
        });
      }
    }));
  }

  const lastRow = rows?.length ? rows[rows.length - 1] : null;
  return reply({
    processed: rows?.length || 0,
    migrated,
    failed,
    skipped,
    next_cursor: lastRow?.id || cursor,
    done: (rows?.length || 0) < batchSize,
    errors,
  });
});
