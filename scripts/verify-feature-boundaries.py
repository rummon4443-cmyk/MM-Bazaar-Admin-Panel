#!/usr/bin/env python3
"""Static guard for feature module dependency direction."""
from pathlib import Path
import re
import sys

errors = []
for build_file in sorted(Path("feature").glob("**/build.gradle.kts")):
    parts = build_file.parts
    if len(parts) < 3:
        continue
    owner = parts[1]
    module = parts[2]
    text = build_file.read_text(encoding="utf-8")

    # Feature modules may depend on their own domain/data/ui siblings and shared core.
    # The shell is the navigation composition layer; dashboard-ui composes dashboard sections.
    for target_owner, target_module in re.findall(
        r'project\(\s*["\']:(?:feature):([^:]+):([^"\']+)["\']\s*\)', text
    ):
        if target_owner == owner:
            continue
        if owner == "shell" and module == "shell-ui":
            continue
        if owner == "dashboard" and module == "dashboard-ui" and target_owner == "dashboard":
            continue
        errors.append(
            f"{build_file}: {owner}/{module} directly depends on "
            f"another feature module {target_owner}/{target_module}"
        )

    if module.endswith("-domain"):
        forbidden = (
            "com.android.application",
            "com.android.library",
            'project(":core:data")',
            'project(":core:ui")',
            'project(":core:state")',
            "com.squareup.retrofit",
            "io.ktor",
            "androidx.",
        )
        for marker in forbidden:
            if marker in text:
                errors.append(f"{build_file}: domain module contains forbidden dependency/config: {marker}")

if errors:
    print("Feature architecture violations:")
    print("\n".join(f" - {error}" for error in errors))
    sys.exit(1)

print("Feature module dependency boundaries: PASS")
