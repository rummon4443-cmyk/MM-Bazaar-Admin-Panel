#!/usr/bin/env python3
"""Static guard for feature module dependency direction and source boundaries."""
from pathlib import Path
import re
import sys

errors = []
feature_names = {
    "auth", "catalog", "catalogstudio", "customer", "dashboard", "finance",
    "inventory", "marketing", "operations", "orders", "settings", "supplier",
}
for build_file in sorted(Path("feature").glob("**/build.gradle.kts")):
    parts = build_file.parts
    if len(parts) < 3:
        continue
    owner, module = parts[1], parts[2]
    content = build_file.read_text(encoding="utf-8")
    for target_owner, target_module in re.findall(
        r"""project\(\s*["']:(?:feature):([^:]+):([^"']+)["']\s*\)""", content
    ):
        if target_owner == owner:
            continue
        if owner == "shell" and module == "shell-ui":
            continue
        errors.append(
            f"{build_file}: {owner}/{module} directly depends on "
            f"another feature module {target_owner}/{target_module}"
        )

    if module.endswith("-domain"):
        forbidden = (
            "com.android.application", "com.android.library",
            'project(":core:data")', 'project(":core:ui")',
            'project(":core:state")', 'project(":core:network")',
            'project(":core:datastore")', "org.jetbrains.kotlin.plugin.serialization",
            "com.squareup.retrofit",
            "io.ktor", "androidx.", "com.supabase.",
            "kotlinx-serialization", "kotlinx.serialization",
        )
        for marker in forbidden:
            if marker in content:
                errors.append(f"{build_file}: domain module contains forbidden dependency/config: {marker}")

# Feature UI/data/domain source must not import another feature's internals.
for source in Path("feature").glob("**/src/**/*.kt"):
    parts = source.parts
    if len(parts) < 3:
        continue
    owner = parts[1].replace("-", "")
    if owner == "shell" or (parts[1] == "dashboard" and parts[2] == "dashboard-ui"):
        continue  # Navigation/dashboard composition roots.
    text = source.read_text(encoding="utf-8")
    for imported in re.findall(r'^\s*import\s+com\.mmbazaar\.admin\.(?:domain|data|ui)\.([A-Za-z0-9_]+)', text, re.MULTILINE):
        target = imported.replace("-", "").lower()
        if target in feature_names and target != owner:
            errors.append(f"{source}: imports internal package of feature '{target}'")

# Domain source must remain free of platform, serialization, infrastructure, and legacy data-model packages.
for source in Path("feature").glob("**/*-domain/src/**/*.kt"):
    text = source.read_text(encoding="utf-8")
    for imported in re.findall(r'^\s*import\s+([^\s]+)', text, re.MULTILINE):
        if imported.startswith(("android.", "androidx.", "com.supabase.", "io.ktor.", "retrofit2.", "kotlinx.serialization.", "com.mmbazaar.admin.data.")):
            errors.append(f"{source}: domain source imports infrastructure API {imported}")
    if re.search(r"\\bkotlinx\\.serialization\\b", text) and not re.search(r"^\\s*import\\s+kotlinx\\.serialization", text, re.MULTILINE):
            errors.append(f"{source}: domain source contains fully-qualified serialization API usage")

if errors:
    print("Feature architecture violations:")
    print("\n".join(f" - {error}" for error in errors))
    sys.exit(1)

print("Feature module and source boundaries: PASS")
