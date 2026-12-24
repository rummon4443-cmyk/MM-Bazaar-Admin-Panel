#!/usr/bin/env python3
"""Enforce feature isolation and Clean Architecture dependency direction."""
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
FEATURE_ROOT = ROOT / "feature"
ERRORS = []

def report(message):
    ERRORS.append(message)

# Every production feature must be a real domain/data/UI triplet, not just a
# directory shell. Dashboard section modules are presentation subfeatures.
REQUIRED_FEATURE_TRIPLETS = {
    "auth": ("auth-domain", "auth-data", "auth-ui"),
    "catalog": ("catalog-domain", "catalog-data", "catalog-ui"),
    "category-management": ("category-management-domain", "category-management-data", "category-management-ui"),
    "category-audit": ("category-audit-domain", "category-audit-data", "category-audit-ui"),
    "category-review": ("category-review-domain", "category-review-data", "category-review-ui"),
    "product-notifications": ("product-notifications-domain", "product-notifications-data", "product-notifications-ui"),
    "catalog-studio": ("catalog-studio-domain", "catalog-studio-data", "catalog-studio-ui"),
    "customer": ("customer-domain", "customer-data", "customer-ui"),
    "dashboard": ("dashboard-domain", "dashboard-data", "dashboard-ui"),
    "finance": ("finance-domain", "finance-data", "finance-ui"),
    "inventory": ("inventory-domain", "inventory-data", "inventory-ui"),
    "marketing": ("marketing-domain", "marketing-data", "marketing-ui"),
    "operations": ("operations-domain", "operations-data", "operations-ui"),
    "orders": ("orders-domain", "orders-data", "orders-ui"),
    "own-products": ("own-products-domain", "own-products-data", "own-products-ui"),
    "settings": ("settings-domain", "settings-data", "settings-ui"),
    "supplier": ("supplier-domain", "supplier-data", "supplier-ui"),
    "supplier-products": ("supplier-products-domain", "supplier-products-data", "supplier-products-ui"),
}

settings_file = ROOT / "settings.gradle.kts"
settings_text = settings_file.read_text(encoding="utf-8")
for owner, modules in REQUIRED_FEATURE_TRIPLETS.items():
    for module in modules:
        gradle_path = FEATURE_ROOT / owner / module / "build.gradle.kts"
        include_path = f":feature:{owner}:{module}"
        if not gradle_path.is_file():
            report(f"missing required feature module: {include_path}")
        if include_path not in settings_text:
            report(f"feature module is not included in settings.gradle.kts: {include_path}")

    domain_sources = list((FEATURE_ROOT / owner / modules[0]).glob("src/main/**/*.kt"))
    data_sources = list((FEATURE_ROOT / owner / modules[1]).glob("src/main/**/*.kt"))
    ui_sources = list((FEATURE_ROOT / owner / modules[2]).glob("src/main/**/*.kt"))

    if not any("Repository.kt" in source.name for source in domain_sources):
        report(f"{owner}: domain layer must expose a repository interface")
    if not any("Repository.kt" in source.name for source in data_sources):
        report(f"{owner}: data layer must implement its repository contract")
    if owner != "catalog" and not any("ViewModel.kt" in source.name for source in ui_sources):
        report(f"{owner}: UI layer must own at least one ViewModel/state holder")

    if owner == "catalog":
        for source in data_sources:
            source_text = source.read_text(encoding="utf-8")
            if re.search(r"client\\.(post|patch|delete|rpc)\\s*\\(", source_text):
                report("catalog-data must remain read-only; product mutations belong to own/supplier feature data")


# Folder names and Kotlin package aliases used by this repository.
PACKAGE_TO_FEATURE = {
    "auth": "auth",
    "catalog": "catalog",
    "categorymanagement": "category-management",
    "categoryaudit": "category-audit",
    "categoryreview": "category-review",
    "productnotifications": "product-notifications",
    "catalogstudio": "catalog-studio",
    "customer": "customer",
    "dashboard": "dashboard",
    "finance": "finance",
    "inventory": "inventory",
    "marketing": "marketing",
    "operations": "operations",
    "orders": "orders",
    "settings": "settings",
    "supplier": "supplier",
    "ownproducts": "own-products",
    "supplierproducts": "supplier-products",
}

def module_info(build_file):
    parts = build_file.relative_to(ROOT).parts
    owner = parts[1]
    module = parts[2].removesuffix(".gradle.kts")
    layer = module.rsplit("-", 1)[-1] if module.endswith(("-domain", "-data", "-ui")) else "section"
    return owner, module, layer

# Gradle module graph: only the app and explicit UI composition roots may
# assemble multiple features. A feature's own modules stay inside its boundary.
for build_file in sorted(FEATURE_ROOT.glob("**/build.gradle.kts")):
    owner, module, layer = module_info(build_file)
    content = build_file.read_text(encoding="utf-8")
    for target in re.findall(r'project\(\s*["\'](:feature:[^"\']+)["\']\s*\)', content):
        target_parts = target.split(":")
        target_owner = target_parts[2] if len(target_parts) > 2 else ""
        target_module = target_parts[-1]
        if owner == "shell" and module == "shell-ui":
            if not target_module.endswith("-ui"):
                report(f"{build_file.relative_to(ROOT)}: shell composition root may depend only on feature UI modules, found {target}")
            continue
        if owner == "dashboard" and module == "dashboard-ui" and target_owner == "dashboard":
            continue
        if target_owner != owner:
            report(f"{build_file.relative_to(ROOT)}: feature {owner}/{module} depends on another feature module {target}")
            continue
        if layer == "domain":
            report(f"{build_file.relative_to(ROOT)}: domain must not depend on feature module {target}")
        elif layer == "data" and not target_module.endswith("-domain"):
            report(f"{build_file.relative_to(ROOT)}: data may depend only on its own domain module, found {target}")
        elif layer == "ui" and not target_module.endswith("-domain") and not (owner == "dashboard" and target_module.startswith("section-")):
            report(f"{build_file.relative_to(ROOT)}: UI may depend only on its own domain module, found {target}")

    if layer == "domain":
        forbidden = (
            "com.android.application", "com.android.library", "org.jetbrains.kotlin.android",
            'project(":core:data")', 'project(":core:ui")',
            'project(":core:state")', 'project(":core:network")',
            'project(":core:datastore")', "org.jetbrains.kotlin.plugin.serialization",
            "com.squareup.retrofit", "io.ktor", "androidx.", "com.supabase.",
            "kotlinx-serialization", "kotlinx.serialization",
        )
        for marker in forbidden:
            if marker in content:
                report(f"{build_file.relative_to(ROOT)}: domain has forbidden platform/infrastructure dependency: {marker}")

# Kotlin source imports: understand both the legacy package layout
# (domain.catalog / data.catalog) and the newer feature.catalog.data layout.
OLD_IMPORT = re.compile(
    r'^\s*import\s+com\.mmbazaar\.admin\.(domain|data|ui)\.([A-Za-z0-9_]+)(?:\.|$)',
    re.MULTILINE,
)
NEW_IMPORT = re.compile(
    r'^\s*import\s+com\.mmbazaar\.admin\.feature\.([A-Za-z0-9_-]+)\.(domain|data|ui)(?:\.|$)',
    re.MULTILINE,
)

for source in sorted(FEATURE_ROOT.glob("**/src/**/*.kt")):
    relative = source.relative_to(ROOT)
    parts = relative.parts
    owner = parts[1]
    module = parts[2]
    layer = module.rsplit("-", 1)[-1] if module.endswith(("-domain", "-data", "-ui")) else "section"
    text = source.read_text(encoding="utf-8")
    imports = []
    for match in OLD_IMPORT.finditer(text):
        package_layer, package_feature = match.groups()
        imports.append((PACKAGE_TO_FEATURE.get(package_feature.lower()), package_layer, match.group(0).strip()))
    for match in NEW_IMPORT.finditer(text):
        package_feature, package_layer = match.groups()
        imports.append((package_feature, package_layer, match.group(0).strip()))

    for target_owner, target_layer, statement in imports:
        if target_owner is None:
            continue
        if target_owner != owner:
            # The navigation shell is the only feature-level composition root;
            # it may assemble feature UI APIs, never feature data/domain internals.
            if owner == "shell" and module == "shell-ui" and target_layer == "ui":
                continue
            report(f"{relative}: cross-feature import from {target_owner}: {statement}")
        elif layer == "domain" and target_layer != "domain":
            report(f"{relative}: domain imports non-domain layer: {statement}")
        elif layer == "data" and target_layer == "ui":
            report(f"{relative}: data imports UI layer: {statement}")
        elif layer == "ui" and target_layer == "data":
            report(f"{relative}: UI imports data layer directly: {statement}")

# Domain source must remain pure Kotlin and free of platform/serialization APIs.
for source in sorted(FEATURE_ROOT.glob("**/*-domain/src/**/*.kt")):
    text = source.read_text(encoding="utf-8")
    for imported in re.findall(r'^\s*import\s+([^\s]+)', text, re.MULTILINE):
        if imported.startswith((
            "android.", "androidx.", "com.supabase.", "io.ktor.", "retrofit2.",
            "kotlinx.serialization.", "com.mmbazaar.admin.data.",
        )):
            report(f"{source.relative_to(ROOT)}: domain imports infrastructure API {imported}")

if ERRORS:
    print("Feature architecture violations:")
    print("\n".join(f" - {error}" for error in ERRORS))
    sys.exit(1)

print("Feature module and source boundaries: PASS")
print("Composition roots: app + shell UI; dashboard UI is checked as a feature module.")

