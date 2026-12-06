import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-cron-token",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

function productArray(root: any): any[] {
  const data = root?.data;
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.data)) return data.data;
  if (Array.isArray(data?.products)) return data.products;
  if (Array.isArray(root?.products)) return root.products;
  return [];
}
function categoryName(value: unknown, row: any): string {
  if (typeof value === "string") return value.trim();
  if (value && typeof value === "object") {
    const item = value as Record<string, unknown>;
    return String(item.name || item.title || "").trim();
  }
  return String(row.category_name || row.category_title || "").trim();
}
function num(value: unknown): number {
  const n = typeof value === "number" ? value : Number(String(value ?? "").replace(/[^0-9.\-]/g, ""));
  return Number.isFinite(n) ? n : 0;
}

function decodeHtmlEntities(value: string): string {
  return value
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&#(\d+);/g, (_m, n) => String.fromCodePoint(Number(n)))
    .replace(/&#x([0-9a-f]+);/gi, (_m, n) => String.fromCodePoint(parseInt(n, 16)));
}

function descriptionToText(value: unknown): string {
  return decodeHtmlEntities(String(value || "")
    .replace(/<\s*br\s*\/?\s*>/gi, "\n")
    .replace(/<\s*\/?(?:p|div|li|ul|ol|tr|h[1-6])\b[^>]*>/gi, "\n")
    .replace(/<\s*\/td\s*>/gi, ": ")
    .replace(/<[^>]*>/g, " "))
    .replace(/[ \t]+/g, " ")
    .replace(/\n[ \t]+/g, "\n")
    .trim();
}

function normalizeOptionValues(value: unknown): string[] {
  const raw = Array.isArray(value) ? value.join(",") : String(value || "");
  const values = raw.split(/[,;\n|/•]+/g)
    .map(v => v.replace(/^\s*(?:[-:*]|available)\s*/i, "").trim())
    .filter(v => v.length > 0 && v.length <= 48 &&
      !/^(?:n\/?a|none|null|not available|not specified|unknown)$/i.test(v));
  const seen = new Set<string>();
  return values.filter(v => {
    const key = v.toLocaleLowerCase();
    if (seen.has(key)) return false;
    seen.add(key);
    return true;
  });
}

function extractDescriptionOptions(description: string, kind: "size" | "color"): string[] {
  const text = descriptionToText(description);
  const sizeLabels = "available\\s+sizes?|sizes?|size|measurements?|সাইজ|মাপ";
  const colorLabels = "available\\s+colou?rs?|colou?rs?|shades?|colour|color|রং|কালার";
  const ownLabels = kind === "size" ? sizeLabels : colorLabels;
  const otherLabels = kind === "size" ? colorLabels : sizeLabels;
  const pattern = new RegExp(
    "(?:^|\\s)(?:" + ownLabels + ")\\s*[:：=\\-]\\s*([^\\n;]*?)(?=\\s+(?:" + otherLabels + ")\\s*[:：=\\-]|[\\n;]|$)",
    "gi"
  );
  const found: string[] = [];
  for (const match of text.matchAll(pattern)) found.push(...normalizeOptionValues(match[1]));
  return normalizeOptionValues(found);
}

function uniqueOptions(primary: unknown, fallback: unknown): string[] {
  return normalizeOptionValues([...normalizeOptionValues(primary), ...normalizeOptionValues(fallback)]);
}

function supplierStock(row: any): number | null {
  for (const key of ["stock", "quantity", "qty", "available_quantity", "stock_quantity", "available_stock"]) {
    if (row?.[key] !== undefined && row?.[key] !== null && row?.[key] !== "") {
      const value = Number(row[key]);
      if (Number.isFinite(value)) return Math.max(0, Math.floor(value));
    }
  }
  return null;
}

function supplierVariantStock(row: any): Record<string, number> | null {
  const raw = row?.variant_stock ?? row?.variantStock ?? row?.variants_stock;
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) return null;
  const result: Record<string, number> = {};
  for (const [key, value] of Object.entries(raw as Record<string, unknown>)) {
    const quantity = Number(value);
    if (key.trim() && Number.isFinite(quantity)) result[key] = Math.max(0, Math.floor(quantity));
  }
  return Object.keys(result).length ? result : null;
}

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

async function mirrorSupplierImage(admin: any, sourceUrl: string, supplierProductId: string): Promise<string> {
  const response = await fetch(sourceUrl, {
    method: "GET",
    redirect: "error",
    headers: { Accept: "image/jpeg,image/png,image/webp" },
    signal: AbortSignal.timeout(20000),
  });
  if (!response.ok) throw new Error(`Image source HTTP ${response.status}`);
  const contentType = (response.headers.get("content-type") || "").split(";")[0].trim().toLowerCase();
  const extensionByType: Record<string, string> = {
    "image/jpeg": "jpg",
    "image/png": "png",
    "image/webp": "webp",
  };
  const extension = extensionByType[contentType];
  if (!extension) throw new Error("Unsupported image content type");
  const maxBytes = 5 * 1024 * 1024;
  const declaredLength = Number(response.headers.get("content-length") || 0);
  if (declaredLength > maxBytes) throw new Error("Image exceeds 5 MB limit");
  if (!response.body) throw new Error("Image response has no body");

  // Enforce the size limit while streaming, not after buffering an untrusted response.
  const reader = response.body.getReader();
  const chunks: Uint8Array[] = [];
  let totalBytes = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      totalBytes += value.byteLength;
      if (totalBytes > maxBytes) {
        await reader.cancel();
        throw new Error("Image exceeds 5 MB limit");
      }
      chunks.push(value);
    }
  } finally {
    reader.releaseLock();
  }
  if (totalBytes === 0) throw new Error("Image is empty");
  const bytes = new Uint8Array(totalBytes);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }

  // Check the file signature as well as Content-Type before accepting supplier data.
  const isJpeg = bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff;
  const isPng = bytes.length >= 8 && bytes[0] === 0x89 && bytes[1] === 0x50 &&
    bytes[2] === 0x4e && bytes[3] === 0x47 && bytes[4] === 0x0d &&
    bytes[5] === 0x0a && bytes[6] === 0x1a && bytes[7] === 0x0a;
  const isWebp = bytes.length >= 12 && String.fromCharCode(...bytes.slice(0, 4)) === "RIFF" &&
    String.fromCharCode(...bytes.slice(8, 12)) === "WEBP";
  if ((contentType === "image/jpeg" && !isJpeg) ||
      (contentType === "image/png" && !isPng) ||
      (contentType === "image/webp" && !isWebp)) {
    throw new Error("Image content does not match its declared MIME type");
  }

  // Keep public object paths independent of internal supplier identifiers.
  // Content-addressed names prevent stale one-year CDN/browser caches when a supplier
  // replaces a product photo. Including the supplier ID also avoids sanitized-ID collisions.
  const digestInput = new Uint8Array(
    new TextEncoder().encode(supplierProductId + "\u0000").length + bytes.length,
  );
  const idBytes = new TextEncoder().encode(supplierProductId + "\u0000");
  digestInput.set(idBytes, 0);
  digestInput.set(bytes, idBytes.length);
  const digest = await crypto.subtle.digest("SHA-256", digestInput);
  const fingerprint = Array.from(new Uint8Array(digest))
    .slice(0, 12)
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
  const objectPath = `catalog/${fingerprint}.${extension}`;
  const { error } = await admin.storage.from("product-images").upload(objectPath, bytes, {
    contentType,
    cacheControl: "31536000",
    upsert: true,
  });
  if (error) throw new Error(`Supabase Storage upload failed: ${error.message}`);
  return admin.storage.from("product-images").getPublicUrl(objectPath).data.publicUrl;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);
  let requestBody: Record<string, unknown> = {};
  try { requestBody = await req.json(); } catch { return reply({ error: "Invalid JSON body" }, 400); }
  const mode = String(requestBody.mode || "pilot");
  if (mode !== "pilot" && mode !== "full") return reply({ error: "mode must be pilot or full" }, 400);

  const authHeader = req.headers.get("Authorization");
  const cronToken = req.headers.get("x-cron-token");

  const url = Deno.env.get("SUPABASE_URL") || "";
  const anon = Deno.env.get("SUPABASE_ANON_KEY") || "";
  const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !anon || !service) return reply({ error: "Supabase function secrets are missing" }, 500);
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
      return reply({ error: "Invalid scheduled sync token" }, 403);
    }
    const userClient = createClient(url, anon, { global: { headers: { Authorization: authHeader } } });
    const { data: allowed, error: authError } = await userClient.rpc("admin_can_manage_products");
    if (authError || allowed !== true) {
      return reply({ error: "আপনার Sync চালানোর অনুমতি নেই" }, 403);
    }
  }
  const supplierId = "fw2EDBdANABh1eilCTXd";
  const { data: supplier, error: supplierError } = await admin.from("suppliers")
    .select("id,name,api_endpoint,api_key,profit_percent").eq("id", supplierId).maybeSingle();
  if (supplierError || !supplier) return reply({ error: supplierError?.message || "Resellhat supplier record not found" }, 404);
  if (!supplier.api_endpoint || !supplier.api_key) return reply({ error: "Resellhat API Endpoint বা Key সেট করা নেই" }, 400);

  let run: any;
  const { data: newRun, error: runError } = await admin.from("resellhat_sync_runs").insert({
    supplier_id: supplierId, status: "running", triggered_by: "admin", message: "API থেকে পণ্যের তালিকা যাচাই হচ্ছে"
  }).select("*").single();
  if (runError || !newRun) {
    if (runError?.code === "23505") return reply({ error: "একটি Sync ইতিমধ্যে চলছে" }, 409);
    return reply({ error: runError?.message || "Sync report তৈরি করা যায়নি" }, 500);
  }
  run = newRun;
  let added = 0, updated = 0, skipped = 0, failed = 0, duplicates = 0, imageErrors = 0, pages = 0, totalApi = 0;
  const events: any[] = [];
  const event = (level: string, type: string, message: string, externalId = "", title = "") => {
    events.push({ run_id: run.id, level, event_type: type, message, supplier_product_id: externalId || null, product_title: title || null });
  };

  try {
    const all: any[] = [];
    const seen = new Set<string>();
    const endpoint = new URL(String(supplier.api_endpoint).trim());
    // The supplier URL is stored in the database. Restrict it to ResellHat HTTPS
    // endpoints so a compromised/misconfigured supplier row cannot turn this
    // privileged function into an SSRF proxy.
    const allowedSupplierHost = endpoint.hostname === "resellhat.com" ||
      endpoint.hostname.endsWith(".resellhat.com");
    if (endpoint.protocol !== "https:" || !allowedSupplierHost ||
        endpoint.port !== "" || endpoint.username || endpoint.password ||
        endpoint.pathname !== "/api/v1/products") {
      throw new Error("ResellHat API endpoint is not an approved HTTPS products endpoint");
    }
    for (let page = 1; page <= 25; page++) {
      endpoint.searchParams.set("per_page", "200");
      endpoint.searchParams.set("page", String(page));
      const response = await fetch(endpoint.toString(), {
        method: "GET",
        redirect: "error",
        headers: { Authorization: `Bearer ${String(supplier.api_key).trim()}`, Accept: "application/json" },
        signal: AbortSignal.timeout(30000),
      });
      if (!response.ok) throw new Error(`Resellhat API HTTP ${response.status}`);
      const contentType = (response.headers.get("content-type") || "").toLowerCase();
      if (!contentType.includes("application/json")) {
        throw new Error("ResellHat API returned a non-JSON response");
      }
      const root = await response.json();
      const rows = productArray(root);
      pages++;
      if (!rows.length) break;
      for (const row of rows) {
        const id = String(row?.id ?? "").trim();
        const title = String(row?.name || row?.title || "").trim();
        if (!id || !title) { skipped++; event("warning", "invalid_record", "ID অথবা পণ্যের নাম নেই, বাদ দেওয়া হয়েছে", id, title); continue; }
        if (seen.has(id)) { duplicates++; event("warning", "duplicate_api_id", "API-তে একই Product ID একাধিকবার এসেছে", id, title); continue; }
        seen.add(id);
        const wholesale = num(row.wholesale_price ?? row.purchase_price ?? row.price);
        if (wholesale <= 0) { skipped++; event("warning", "invalid_price", "Wholesale price বৈধ নয়, বাদ দেওয়া হয়েছে", id, title); continue; }
        const image = safeImage(row.image_url || row.image);
        if (!image) imageErrors++;
        all.push({ id, title, description: String(row.description || "").slice(0, 2000), category: categoryName(row.category, row),
          sizes: uniqueOptions(row.sizes, extractDescriptionOptions(String(row.description || ""), "size")),
          colors: uniqueOptions(row.colors, extractDescriptionOptions(String(row.description || ""), "color")),
          wholesale, retail: num(row.retail_price || row.price), stock: supplierStock(row),
          variantStock: supplierVariantStock(row), image, raw: row });
      }
      if (rows.length < 200) break;
      if (page === 25) throw new Error("নিরাপত্তার জন্য সর্বোচ্চ ২৫ পৃষ্ঠা পর্যন্ত পড়া হয়েছে; API pagination সম্পূর্ণ হয়নি");
    }
    totalApi = all.length;
    if (pages === 0) throw new Error("API থেকে কোনো পৃষ্ঠা পাওয়া যায়নি");
    if (all.length === 0) throw new Error("API-তে কোনো বৈধ পণ্য পাওয়া যায়নি; কোনো ডেটা লেখা হয়নি");

    const importProducts = mode === "pilot" ? all.slice(0, 10) : all;
    if (mode === "pilot" && all.length > importProducts.length) {
      skipped += all.length - importProducts.length;
      event("info", "pilot_limit", `Pilot mode: প্রথম ১০টি পণ্য Sync হবে; বাকি ${all.length - importProducts.length}টি পণ্য পরবর্তী Full Sync-এর জন্য রাখা হয়েছে`);
    }
    const ids = importProducts.map(p => p.id);
    const existingRows: any[] = [];
    for (let i = 0; i < ids.length; i += 100) {
      const { data, error } = await admin.from("products").select("*")
        .eq("supplier_id", supplierId).in("supplier_product_id", ids.slice(i, i + 100));
      if (error) throw error;
      existingRows.push(...(data || []));
    }
    const existingById = new Map(existingRows.map(p => [String(p.supplier_product_id), p]));
    const { data: imageSourceRows, error: imageSourceError } = await admin
      .from("supplier_product_image_sources")
      .select("supplier_product_id,source_url")
      .eq("supplier_id", supplierId)
      .in("supplier_product_id", ids);
    if (imageSourceError) throw new Error(`Image source cache read failed: ${imageSourceError.message}`);
    const imageSourceById = new Map((imageSourceRows || []).map((row: any) =>
      [String(row.supplier_product_id), String(row.source_url)]
    ));

    const resolverPayload = importProducts.map((p, i) => ({
      key: String(i), external_category: "", title: p.title, description: p.description.slice(0, 2000)
    }));
    // Null supplier ID disables supplier-specific category mappings.
    // Only MM BAZAAR global title/description keyword rules may assign a category.
    const { data: resolved, error: resolveError } = await admin.rpc("resolve_product_categories", {
      p_supplier_id: null, p_products: resolverPayload
    });
    if (resolveError) throw new Error(`Category resolver failed: ${resolveError.message}`);
    const resolutionByIndex = new Map((resolved || []).map((r: any) => [String(r.key), r.result || {}]));

    // Mirror changed supplier images only. The internal source cache avoids
    // downloading all 497 images on every routine catalog sync.
    const mirroredImageSources: any[] = [];
    for (let i = 0; i < importProducts.length; i += 6) {
      const batch = importProducts.slice(i, i + 6);
      await Promise.all(batch.map(async (product: any) => {
        if (!product.image) return;
        const sourceUrl = product.image;
        const old = existingById.get(product.id);
        const cachedSourceUrl = imageSourceById.get(product.id);
        const oldPublicUrl = String(old?.image_url || "");
        if (oldPublicUrl.includes("/storage/v1/object/public/product-images/") &&
            cachedSourceUrl === sourceUrl) {
          product.image = oldPublicUrl;
          return;
        }
        try {
          product.image = await mirrorSupplierImage(admin, sourceUrl, product.id);
          mirroredImageSources.push({
            supplier_id: supplierId,
            supplier_product_id: product.id,
            source_url: sourceUrl,
            updated_at: new Date().toISOString(),
          });
          event("success", "image_mirrored", "পণ্যের ছবি MM Bazaar Storage-এ কপি হয়েছে", product.id, product.title);
        } catch (error) {
          product.image = "";
          imageErrors++;
          const detail = error instanceof Error ? error.message : "Unknown image error";
          event("warning", "image_mirror_failed", `নিজস্ব Storage-এ ছবি কপি হয়নি: ${detail}`, product.id, product.title);
        }
      }));
    }
    if (mirroredImageSources.length) {
      const { error: sourceWriteError } = await admin
        .from("supplier_product_image_sources")
        .upsert(mirroredImageSources, { onConflict: "supplier_id,supplier_product_id" });
      if (sourceWriteError) {
        throw new Error(`Image source cache write failed: ${sourceWriteError.message}`);
      }
    }

    const now = new Date().toISOString();
    const rowsToUpsert = importProducts.map((p, i) => {
      const old = existingById.get(p.id);
      const resolution: any = resolutionByIndex.get(String(i)) || {};
      const categoryLocked = old?.category_locked === true;
      const wholesale = p.wholesale;
      const sellingPrice = Math.ceil(wholesale + wholesale * num(supplier.profit_percent) / 100);
      const categoryId = categoryLocked ? old.category_id : (resolution.status === "auto" && num(resolution.confidence) >= 0.90 ? resolution.category_id : null);
      return {
        id: old?.id || crypto.randomUUID(),
        title: p.title,
        price: sellingPrice > 0 ? sellingPrice : p.retail,
        purchase_price: wholesale,
        stock: p.stock !== null ? p.stock : (old ? old.stock : 50),
        variant_stock: p.variantStock || old?.variant_stock || null,
        brand: String(p.raw?.brand || p.raw?.manufacturer || old?.brand || ""),
        image_url: p.image || old?.image_url || "",
        description: p.description || old?.description || "",
        sizes: p.sizes.length ? p.sizes : (Array.isArray(old?.sizes) ? old.sizes : []),
        colors: p.colors.length ? p.colors : (Array.isArray(old?.colors) ? old.colors : []),
        category_id: categoryId,
        category_locked: categoryLocked,
        category_confidence: categoryLocked ? old.category_confidence : num(resolution.confidence),
        category_match_type: categoryLocked ? old.category_match_type : String(resolution.match_type || "manual_review"),
        category_review_status: categoryLocked ? old.category_review_status : (categoryId ? "auto" : "pending"),
        supplier_id: supplierId,
        supplier_product_id: p.id,
        supplier_category_raw: p.category,
        is_active: true,
        created_at: old?.created_at || now
      };
    });

    const reviewRows = rowsToUpsert.map((product, i) => {
      if (product.category_locked || product.category_id) return null;
      const resolution: any = resolutionByIndex.get(String(i)) || {};
      const candidates = Array.isArray(resolution.candidates) ? resolution.candidates : [];
      return {
        product_id: product.id,
        raw_category: importProducts[i].category || "",
        suggested_category_id: resolution.suggested_category_id || candidates[0]?.category_id || null,
        confidence: num(resolution.confidence),
        match_type: String(resolution.match_type || "manual_review"),
        candidates,
        status: "pending",
        updated_at: now
      };
    }).filter(Boolean) as any[];

    for (let i = 0; i < rowsToUpsert.length; i += 25) {
      const chunk = rowsToUpsert.slice(i, i + 25);
      const { error } = await admin.from("products").upsert(chunk, { onConflict: "supplier_id,supplier_product_id" });
      if (error) {
        failed += chunk.length;
        for (const item of chunk) event("error", "upsert_failed", error.message, item.supplier_product_id, item.title);
      } else {
        for (const item of chunk) {
          if (existingById.has(item.supplier_product_id)) updated++; else added++;
          const sourceProduct = importProducts.find(product => product.id === item.supplier_product_id);
          const sizeReport = sourceProduct?.sizes?.length ? sourceProduct.sizes.join(", ") : "বর্ণনায় পাওয়া যায়নি";
          const colorReport = sourceProduct?.colors?.length ? sourceProduct.colors.join(", ") : "বর্ণনায় পাওয়া যায়নি";
          const categoryReport = item.category_id ? "MM BAZAAR Category auto matched" : "Category review pending";
          event("success",
            existingById.has(item.supplier_product_id) ? "product_updated" : "product_added",
            (existingById.has(item.supplier_product_id) ? "পণ্য আপডেট হয়েছে" : "নতুন পণ্য যোগ হয়েছে") +
              ` • Size: ${sizeReport} • Color: ${colorReport} • ${categoryReport}`,
            item.supplier_product_id, item.title);
        }

        const chunkIds = new Set(chunk.map(item => item.id));
        const pendingReviews = reviewRows.filter(item => chunkIds.has(item.product_id));
        if (pendingReviews.length) {
          const { error: reviewError } = await admin.from("product_category_reviews")
            .upsert(pendingReviews, { onConflict: "product_id" });
          if (reviewError) {
            failed += pendingReviews.length;
            event("error", "category_review_write_failed", reviewError.message);
          } else {
            for (const review of pendingReviews) {
              const product = chunk.find(item => item.id === review.product_id);
              event("warning", "category_review_required",
                "MM BAZAAR-এর Category নিয়মে নিশ্চিত মিল পাওয়া যায়নি; Admin Review Queue-তে পাঠানো হয়েছে",
                String(product?.supplier_product_id || ""), String(product?.title || ""));
            }
          }
        }

        const resolvedIds = chunk.filter(item => item.category_id && !item.category_locked).map(item => item.id);
        if (resolvedIds.length) {
          const { error: clearError } = await admin.from("product_category_reviews")
            .delete().in("product_id", resolvedIds).eq("status", "pending");
          if (clearError) event("warning", "stale_review_cleanup_failed", clearError.message);
        }
      }
      await admin.from("resellhat_sync_runs").update({
        total_api: totalApi, pages_fetched: pages, added, updated, skipped, failed, duplicates, image_errors: imageErrors,
        message: `প্রসেসিং: ${Math.min(i + chunk.length, rowsToUpsert.length)}/${rowsToUpsert.length}`
      }).eq("id", run.id);
      if (events.length >= 100) {
        await admin.from("resellhat_sync_events").insert(events.splice(0, events.length));
      }
    }
    if (events.length) await admin.from("resellhat_sync_events").insert(events);

    const status = failed > 0 ? (added + updated > 0 ? "partial" : "failed") : (skipped > 0 || duplicates > 0 || imageErrors > 0 ? "partial" : "success");
    const message = `${mode === "pilot" ? "Pilot Sync" : "Full Sync"} সম্পন্ন: নতুন ${added}, আপডেট ${updated}, বাদ ${skipped}, ব্যর্থ ${failed}`;
    await admin.from("resellhat_sync_runs").update({
      status, completed_at: new Date().toISOString(), total_api: totalApi, pages_fetched: pages,
      added, updated, skipped, failed, duplicates, image_errors: imageErrors, message
    }).eq("id", run.id);
    return reply({ run_id: run.id, status, total_api: totalApi, pages_fetched: pages, added, updated, skipped, failed, duplicates, image_errors: imageErrors, message });
  } catch (error) {
    const message = error instanceof Error ? error.message : "Unknown sync error";
    if (events.length) await admin.from("resellhat_sync_events").insert(events);
    await admin.from("resellhat_sync_runs").update({
      status: "failed", completed_at: new Date().toISOString(), total_api: totalApi, pages_fetched: pages,
      added, updated, skipped, failed: failed + 1, duplicates, image_errors: imageErrors, message
    }).eq("id", run.id);
    await admin.from("resellhat_sync_events").insert({
      run_id: run.id, level: "error", event_type: "sync_failed", message
    });
    return reply({ run_id: run.id, status: "failed", error: message }, 500);
  }
});
