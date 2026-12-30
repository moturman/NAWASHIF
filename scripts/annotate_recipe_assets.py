#!/usr/bin/env python3
"""
Non-destructive backup & honest quality-gate annotation for JSON recipe assets.
- Copies original assets to scripts/backups/ before modifying.
- NEVER deletes any recipe record.
- NEVER fabricates quantities, nutrition, steps, or image URLs.
- Adds honest top-level `quality_gate_version` and per-recipe `publication_status` + `audit_issues`
  derived from scripts/recipe_audit_ledger.json.
"""

from __future__ import annotations

import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"
SCRIPTS = ROOT / "scripts"
BACKUPS = SCRIPTS / "backups"

AUDIT_VERSION = "2026.12.25-qg1"


def main() -> None:
    BACKUPS.mkdir(parents=True, exist_ok=True)
    ledger_path = SCRIPTS / "recipe_audit_ledger.json"
    ledger = json.loads(ledger_path.read_text(encoding="utf-8"))
    by_id = {entry["id"]: entry for entry in ledger["entries"]}

    for filename in ("nawashef_extended_recipes_ar.json", "nawashef_world_recipes_deduped.json"):
        src = ASSETS / filename
        backup = BACKUPS / f"{filename}.bak"
        if not backup.exists():
            shutil.copy2(src, backup)
        data = json.loads(src.read_text(encoding="utf-8"))
        recipes = data.get("recipes", [])
        data["quality_gate_version"] = AUDIT_VERSION
        data["quarantined_from_user_feeds"] = True
        data["quality_gate_note"] = (
            "Audited by scripts/audit_all_recipes.py. Records remain preserved for admin review "
            "and remediation; unverified records are quarantined from user-facing screens."
        )
        annotated = 0
        for rec in recipes:
            rid = str(rec.get("id", "")).strip()
            entry = by_id.get(rid)
            if entry:
                rec["publication_status"] = entry["publication_status"]
                rec["audit_issues"] = entry["issues"]
                rec["quality_gate_version"] = AUDIT_VERSION
                annotated += 1
        src.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print(f"Annotated {filename}: {annotated}/{len(recipes)} records (backup: {backup.name})")


if __name__ == "__main__":
    main()
