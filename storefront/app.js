(() => {
  "use strict";
  const SUPABASE_URL = "https://xayxwilczioscmldqxxj.supabase.co";
  const SUPABASE_ANON_KEY = "sb_publishable_piXc0n81QxyGhd-N2VPpvg_47MLQX41";
  const app = document.getElementById("app");
  const year = document.getElementById("year");
  if (year) year.textContent = String(new Date().getFullYear());

  const slugFromLocation = () => {
    const querySlug = new URLSearchParams(location.search).get("slug");
    if (querySlug) return querySlug.trim();
    const path = location.pathname.split("/").filter(Boolean);
    return path.length ? decodeURIComponent(path[path.length - 1]).trim() : "";
  };
  const escapeSlug = (value) => value.replace(/[!()*']/g, (char) => "%" + char.charCodeAt(0).toString(16).toUpperCase());
  const money = (value) => {
    const amount = Number(value);
    if (!Number.isFinite(amount)) return String(value ?? "");
    return new Intl.NumberFormat("en-BD", { maximumFractionDigits: 2 }).format(amount);
  };
  const safeUrl = (value) => {
    try { const url = new URL(value); return ["https:", "http:"].includes(url.protocol) ? url.href : ""; }
    catch { return ""; }
  };
  const node = (tag, className, text) => {
    const element = document.createElement(tag);
    if (className) element.className = className;
    if (text !== undefined) element.textContent = text;
    return element;
  };
  const state = (heading, message) => {
    app.replaceChildren();
    const card = node("section", "state-card");
    card.append(node("h1", "", heading), node("p", "", message));
    app.append(card);
  };
  const contactLink = (label, href, className) => {
    if (!href) return null;
    const link = node("a", "button " + className, label);
    link.href = href;
    if (href.startsWith("https:")) { link.target = "_blank"; link.rel = "noopener noreferrer"; }
    return link;
  };
  const render = (rows, slug) => {
    if (!rows.length) { state("ক্যাটালগ পাওয়া যায়নি", "লিংকটি সঠিক কি না দেখুন, অথবা ক্যাটালগটি প্রকাশিত আছে কি না নিশ্চিত করুন।"); return; }
    const catalog = rows[0];
    const template = ({
      premium_gold: "template-premium",
      modern_minimal: "template-modern",
      fashion_collection: "template-fashion",
      wholesale: "template-wholesale",
      simple_list: "template-simple"
    })[catalog.template] || "template-premium";
    document.body.classList.add(template);
    document.title = catalog.title + " | MM Bazaar";
    const description = document.querySelector('meta[name="description"]');
    if (description) description.content = catalog.description || "MM Bazaar product catalog";
    const ogTitle = document.querySelector('meta[property="og:title"]');
    if (ogTitle) ogTitle.content = catalog.title + " | MM Bazaar";

    const shell = node("div", "catalog");
    const hero = node("section", "hero");
    hero.append(node("span", "eyebrow", "MM BAZAAR • " + String(catalog.template || "catalog").replaceAll("_", " ").toUpperCase()));
    hero.append(node("h1", "", catalog.title));
    if (catalog.description) hero.append(node("p", "", catalog.description));
    const meta = node("div", "hero-meta");
    meta.append(node("span", "", rows.length + " টি পণ্য"));
    if (catalog.contact_name) meta.append(node("span", "", "যোগাযোগ: " + catalog.contact_name));
    hero.append(meta);
    shell.append(hero);

    const toolbar = node("div", "toolbar");
    toolbar.append(node("h2", "section-title", "পণ্যের তালিকা"), node("span", "product-count", rows.length + " PRODUCTS"));
    shell.append(toolbar);
    const grid = node("section", "product-grid");
    rows.forEach((row) => {
      const product = row.product_snapshot || {};
      const card = node("article", "product-card");
      const imageWrap = node("div", "product-image-wrap");
      const imageUrl = safeUrl(product.image_url || product.image || "");
      if (imageUrl) {
        const image = node("img", "product-image");
        image.src = imageUrl; image.alt = String(product.title || "Product"); image.loading = "lazy"; image.decoding = "async";
        image.onerror = () => imageWrap.replaceChildren(node("div", "image-fallback", "MM BAZAAR"));
        imageWrap.append(image);
      } else imageWrap.append(node("div", "image-fallback", "MM BAZAAR"));
      card.append(imageWrap);
      const info = node("div", "product-info");
      info.append(node("h3", "product-name", product.title || "Product"));
      if (catalog.show_descriptions && product.description) info.append(node("p", "product-description", product.description));
      if (catalog.show_prices) {
        const priceLine = node("div", "price-line");
        if (product.price !== undefined && product.price !== null && product.price !== "") priceLine.append(node("span", "price", "৳ " + money(product.price)));
        if (product.old_price && Number(product.old_price) > Number(product.price)) priceLine.append(node("span", "old-price", "৳ " + money(product.old_price)));
        info.append(priceLine);
      }
      if (catalog.show_stock && product.stock !== undefined && product.stock !== null) info.append(node("span", "stock", "স্টক: " + money(product.stock)));
      card.append(info); grid.append(card);
    });
    shell.append(grid);

    const phone = String(catalog.contact_phone || "").replace(/[^\d+]/g, "");
    const waPhone = String(catalog.whatsapp_phone || "").replace(/\D/g, "");
    const website = safeUrl(catalog.contact_website || "");
    if ((catalog.show_whatsapp && waPhone) || phone || website || catalog.contact_name) {
      const panel = node("section", "contact-panel");
      const copy = node("div", "contact-copy");
      copy.append(node("h2", "", "যোগাযোগ করুন"));
      const details = [catalog.contact_name, phone].filter(Boolean).join(" • ");
      copy.append(node("p", "", details || "পণ্য সম্পর্কে জানতে আমাদের সঙ্গে যোগাযোগ করুন।"));
      panel.append(copy);
      const actions = node("div", "contact-actions");
      if (catalog.show_whatsapp && waPhone) actions.append(contactLink("WhatsApp", "https://wa.me/" + waPhone + "?text=" + encodeURIComponent("আমি " + catalog.title + " ক্যাটালগ থেকে যোগাযোগ করছি।"), "button-primary"));
      if (phone) actions.append(contactLink("কল করুন", "tel:" + phone, "button-secondary"));
      if (website) actions.append(contactLink("ওয়েবসাইট", website, "button-secondary"));
      panel.append(actions); shell.append(panel);
    }
    app.replaceChildren(shell);
  };

  const load = async () => {
    const slug = slugFromLocation();
    if (!slug || slug === "index.html") { state("ক্যাটালগ লিংক প্রয়োজন", "প্রকাশিত ক্যাটালগের শেয়ার লিংক ব্যবহার করে এখানে প্রবেশ করুন।"); return; }
    try {
      const query = new URLSearchParams({
        select: "public_slug,title,description,template,show_prices,show_stock,show_descriptions,show_whatsapp,whatsapp_phone,contact_name,contact_phone,contact_website,expires_at,sort_order,product_snapshot",
        public_slug: "eq." + slug,
        order: "sort_order.asc"
      });
      const response = await fetch(SUPABASE_URL + "/rest/v1/catalog_studio_public_view?" + query.toString(), {
        headers: { apikey: SUPABASE_ANON_KEY, Authorization: "Bearer " + SUPABASE_ANON_KEY, Accept: "application/json" },
        cache: "no-store"
      });
      if (!response.ok) throw new Error("CATALOG_FETCH_" + response.status);
      const rows = await response.json();
      render(Array.isArray(rows) ? rows : [], slug);
    } catch (error) {
      console.error("Catalog storefront error:", error);
      state("ক্যাটালগ লোড করা যায়নি", "ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।");
    }
  };
  load();
})();