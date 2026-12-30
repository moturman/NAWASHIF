#!/usr/bin/env python3
"""
Deterministic 100% Full-Library Recipe Audit & Ledger Generator for Nawashef.

Inspects EVERY recipe source in the repository without deleting any record or
fabricating missing quantities, nutrition, steps, or images:
  1. NawashefDiscoveryCatalog.kt
  2. GlobalRecipesArabCatalog.kt
  3. GlobalRecipesAsiaEuropeCatalog.kt
  4. GlobalRecipesAmericasAfricaCatalog.kt
  5. app/src/main/assets/nawashef_world_recipes_deduped.json
  6. app/src/main/assets/nawashef_extended_recipes_ar.json

Outputs:
  - scripts/recipe_audit_ledger.json
  - scripts/recipe_audit_summary.json
"""

from __future__ import annotations

import json
import os
import re
from collections import Counter, defaultdict
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"
MODELS = ROOT / "app" / "src" / "main" / "java" / "com" / "example" / "data" / "model"
SCRIPTS = ROOT / "scripts"

AUDIT_VERSION = "2026.12.25-qg1"

QTY_RE = re.compile(
    r"(?:^|[\s(])(?:\d+(?:[.,/]\d+)?|[٠-٩]+(?:[.,/][٠-٩]+)?|[½¼¾⅓⅔⅛])",
    re.UNICODE,
)
UNIT_RE = re.compile(
    r"(?:\b(?:g|gr|gram|grams|kg|ml|l|tbsp|tsp|cup|cups|oz|lb|clove|cloves|slice|slices|piece|pieces|pinch)\b|"
    r"جم|غم|غرام|جرام|كجم|كيلو|مل|لتر|م\.ك|م\.ص|ملعقة|ملاعق|كوب|أكواب|فص|فصوص|حبة|حبات|شريحة|شرائح|رشة|ضمة|بصلة)",
    re.IGNORECASE | re.UNICODE,
)
WATERMARK_RE = re.compile(
    r"(?:shutterstock|gettyimages|istockphoto|alamy|depositphotos|123rf|dreamstime|watermark)",
    re.IGNORECASE,
)

# Culinary identity rules: (title keyword regex, required any-of ingredient tokens, optional forbidden tokens, step cue regex, rule_id)
IDENTITY_RULES = [
    ("MANSAF_IDENTITY", re.compile(r"(?:^|\s)(?:منسف|mansaf)(?:\s|$)", re.I),
     ["جميد", "لبن", "jameed"], ["سمك", "salmon", "shrimp"], None),
    ("MAQLUBA_IDENTITY", re.compile(r"(?:^|\s)(?:مقلوبة|maqluba|maklouba)(?:\s|$)", re.I),
     ["أرز", "رز", "rice"], [], re.compile(r"(?:قلب|اقلب|مقلوب|flip|invert|turn\s+upside)", re.I)),
    ("KABSA_IDENTITY", re.compile(r"(?:^|\s)(?:كبسة|kabsa)(?:\s|$)", re.I),
     ["أرز", "رز", "بسمتي", "rice"], [], None),
    ("MANDI_IDENTITY", re.compile(r"(?:^|\s)(?:مندي|mandi)(?:\s|$)", re.I),
     ["أرز", "رز", "بسمتي", "rice"], [], None),
    ("SHAKSHOUKA_IDENTITY", re.compile(r"(?:^|\s)(?:شكشوكة|shakshouka|shakshuka)(?:\s|$)", re.I),
     ["بيض", "egg"], ["شوفان", "oats"], None),
    ("HUMMUS_IDENTITY", re.compile(r"(?:^|\s)(?:حمص\s*بالطحينة|حمص\s*كلاسيك|hummus)(?:\s|$)", re.I),
     ["حمص", "طحينة", "chickpea", "tahini"], ["شوفان", "سمك"], None),
    ("FATTOUSH_IDENTITY", re.compile(r"(?:^|\s)(?:فتوش|fattoush)(?:\s|$)", re.I),
     ["خبز", "خس", "خيار", "طماطم", "سماق", "bread", "sumac"], [], None),
    ("TABBOULEH_IDENTITY", re.compile(r"(?:^|\s)(?:تبولة|tabbouleh|tabbouli)(?:\s|$)", re.I),
     ["بقدونس", "برغل", "parsley", "bulgur"], [], None),
    ("SALMON_IDENTITY", re.compile(r"(?:^|\s)(?:سلمون|salmon)(?:\s|$)", re.I),
     ["سلمون", "salmon"], [], None),
    ("CHICKEN_IDENTITY", re.compile(r"(?:^|\s)(?:دجاج|chicken)(?:\s|$)", re.I),
     ["دجاج", "chicken"], [], None),
]

GENERIC_STEP_PHRASES = [
    "حضّر المكونات واطهِ حسب النوع حتى النضج",
    "اغسل المكونات وجهّزها وقطّع ما يلزم",
    "حضّر التتبيلة أو خليط الطهي المناسب",
    "Prepare ingredients and cook until properly done",
    "Prepare according to listed ingredients",
    "حسب طبيعة الطبق",
    "حسب نوع الحلوى",
    "حتى تنضج المكونات تمامًا وتتماسك النكهات",
    "يُقدم الطبق دافئًا أو باردًا",
]


def normalize_text(text: str) -> str:
    t = text.strip().lower()
    t = re.sub(r"[ًٌٍَُِّْـ]", "", t)
    t = re.sub(r"[إأآا]", "ا", t)
    t = re.sub(r"ة", "ه", t)
    t = re.sub(r"ى", "ي", t)
    t = re.sub(r"[^\w\u0600-\u06FF]+", " ", t)
    return re.sub(r"\s+", " ", t).strip()


def extract_balanced_call(text: str, start_idx: int) -> tuple[str, int]:
    """Given index of '(', return inner text and closing index."""
    depth = 0
    in_str = False
    escape = False
    for i in range(start_idx, len(text)):
        ch = text[i]
        if in_str:
            if escape:
                escape = False
            elif ch == "\\":
                escape = True
            elif ch == '"':
                in_str = False
            continue
        if ch == '"':
            in_str = True
        elif ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
            if depth == 0:
                return text[start_idx + 1 : i], i + 1
    return text[start_idx + 1 :], len(text)


def extract_string_arg(block: str, name: str) -> str:
    m = re.search(rf'\b{re.escape(name)}\s*=\s*"((?:\\.|[^"\\])*)"', block)
    return m.group(1) if m else ""


def extract_int_arg(block: str, name: str) -> int | None:
    m = re.search(rf'\b{re.escape(name)}\s*=\s*(-?\d+)', block)
    return int(m.group(1)) if m else None


def extract_double_arg(block: str, name: str) -> float | None:
    m = re.search(rf'\b{re.escape(name)}\s*=\s*(-?\d+(?:\.\d+)?)', block)
    return float(m.group(1)) if m else None


def extract_list_strings(block: str, name: str) -> list[str]:
    m = re.search(rf'\b{re.escape(name)}\s*=\s*listOf\s*\(', block)
    if not m:
        return []
    inner, _ = extract_balanced_call(block, m.end() - 1)
    return re.findall(r'"((?:\\.|[^"\\])*)"', inner)


def extract_structured_ingredients(block: str) -> list[dict[str, Any]]:
    m = re.search(r'\bstructuredIngredients\s*=\s*listOf\s*\(', block)
    if not m:
        return []
    inner, _ = extract_balanced_call(block, m.end() - 1)
    items = []
    pos = 0
    while True:
        sm = re.search(r'\bsi\s*\(', inner[pos:])
        if not sm:
            break
        paren_idx = pos + sm.end() - 1
        call_body, end_idx = extract_balanced_call(inner, paren_idx)
        pos = end_idx
        # Parse positional args: nameAr, nameEn, amountG, unitAr, unitEn, cal, p, c, f, fiber
        strings = re.findall(r'"((?:\\.|[^"\\])*)"', call_body)
        nums = re.findall(r'(?<=,)\s*(\d+(?:\.\d+)?)', call_body)
        if len(strings) >= 4 and len(nums) >= 6:
            # Find exact sequence by splitting top-level commas
            parts = []
            cur = []
            in_s = False
            esc = False
            for ch in call_body:
                if in_s:
                    cur.append(ch)
                    if esc:
                        esc = False
                    elif ch == "\\":
                        esc = True
                    elif ch == '"':
                        in_s = False
                else:
                    if ch == '"':
                        in_s = True
                        cur.append(ch)
                    elif ch == ",":
                        parts.append("".join(cur).strip())
                        cur = []
                    else:
                        cur.append(ch)
            if cur:
                parts.append("".join(cur).strip())
            if len(parts) >= 10:
                try:
                    items.append({
                        "nameAr": parts[0].strip('"'),
                        "nameEn": parts[1].strip('"'),
                        "amountG": float(parts[2]),
                        "unitAr": parts[3].strip('"'),
                        "unitEn": parts[4].strip('"'),
                        "calories": int(float(parts[5])),
                        "proteinG": float(parts[6]),
                        "carbsG": float(parts[7]),
                        "fatG": float(parts[8]),
                        "fiberG": float(parts[9]),
                    })
                except ValueError:
                    pass
    return items


def resolve_default_world_image(category: str, allergens: list[str]) -> str:
    if category == "BREAKFAST":
        return "R.drawable.food_avocado_labneh_1796849255502"
    if category in ("DESSERTS", "DRINKS"):
        return "R.drawable.food_berry_parfait_1796849255564"
    if category == "SNACKS":
        return "R.drawable.img_slide_community"
    if "Fish" in allergens or "Shellfish" in allergens:
        return "R.drawable.img_recipe_salmon"
    return "R.drawable.food_grilled_bowl_1796849263737"


def parse_discovery_catalog() -> list[dict[str, Any]]:
    path = MODELS / "NawashefDiscoveryCatalog.kt"
    text = path.read_text(encoding="utf-8")
    recipes = []
    # Restrict search to builtin list (avoid data class declaration)
    marker = "val recipes: List<DiscoveryRecipe>"
    start_search = text.find(marker)
    if start_search == -1:
        start_search = 0
    pos = start_search
    while True:
        m = re.search(r'\bDiscoveryRecipe\s*\(', text[pos:])
        if not m:
            break
        paren_idx = pos + m.end() - 1
        body, end_idx = extract_balanced_call(text, paren_idx)
        pos = end_idx
        rid = extract_string_arg(body, "id")
        if not rid:
            continue
        img_m = re.search(r'\bimageResId\s*=\s*(R\.drawable\.[a-zA-Z0-9_]+)', body)
        cat_m = re.search(r'\bcategory\s*=\s*FoodCategoryFilter\.([A-Z_]+)', body)
        ing_ar = extract_list_strings(body, "ingredientsAr")
        ing_en = extract_list_strings(body, "ingredientsEn")
        st_ar = extract_list_strings(body, "stepsAr")
        st_en = extract_list_strings(body, "stepsEn")
        allergens = extract_list_strings(body, "allergens")
        img_url = extract_string_arg(body, "imageUrl")
        img_key = img_url if img_url else (img_m.group(1) if img_m else "")
        recipes.append({
            "id": rid,
            "source_file": "NawashefDiscoveryCatalog.kt",
            "source_type": "KOTLIN_BUILTIN",
            "title_ar": extract_string_arg(body, "titleAr"),
            "title_en": extract_string_arg(body, "titleEn"),
            "cuisine": extract_string_arg(body, "cuisineEn") or extract_string_arg(body, "cuisineAr"),
            "category": cat_m.group(1) if cat_m else "LUNCH",
            "prep_min": extract_int_arg(body, "prepMinutes") or 0,
            "cook_min": extract_int_arg(body, "cookMinutes") or 0,
            "servings": extract_int_arg(body, "servings") or 1,
            "calories": extract_int_arg(body, "calories") or 0,
            "protein_g": extract_double_arg(body, "proteinG") or 0.0,
            "carbs_g": extract_double_arg(body, "carbsG") or 0.0,
            "fat_g": extract_double_arg(body, "fatG") or 0.0,
            "fiber_g": extract_double_arg(body, "fiberG"),
            "sugar_g": None,
            "saturated_fat_g": None,
            "sodium_mg": None,
            "has_structured_ingredients": False,
            "ingredients_ar": ing_ar,
            "ingredients_en": ing_en,
            "steps_ar": st_ar,
            "steps_en": st_en,
            "allergens": allergens,
            "image_url": img_url,
            "image_drawable": img_m.group(1) if img_m else "",
            "image_key": img_key,
            "nutrition_source": extract_string_arg(body, "nutritionSource") or "USDA FoodData Central & Regional Tables",
            "nutrition_is_estimate": False,
            "overlaps_builtin": False,
            "has_exact_quantities_flag": None,
        })
    return recipes


def parse_world_catalog_kt(filename: str) -> list[dict[str, Any]]:
    path = MODELS / filename
    text = path.read_text(encoding="utf-8")
    recipes = []
    pos = 0
    while True:
        m = re.search(r'\bworldRecipe\s*\(', text[pos:])
        if not m:
            break
        paren_idx = pos + m.end() - 1
        body, end_idx = extract_balanced_call(text, paren_idx)
        pos = end_idx
        rid = extract_string_arg(body, "id")
        if not rid:
            continue
        cat_m = re.search(r'\bcategory\s*=\s*FoodCategoryFilter\.([A-Z_]+)', body)
        cat = cat_m.group(1) if cat_m else "LUNCH"
        allergens = extract_list_strings(body, "allergens")
        si_items = extract_structured_ingredients(body)
        servings = extract_int_arg(body, "servings") or 1
        total_cal = sum(x["calories"] for x in si_items)
        total_p = round(sum(x["proteinG"] for x in si_items), 1)
        total_c = round(sum(x["carbsG"] for x in si_items), 1)
        total_f = round(sum(x["fatG"] for x in si_items), 1)
        total_fib = round(sum(x["fiberG"] for x in si_items), 1)
        ing_ar = [f"{x['unitAr']} {x['nameAr']}".strip() for x in si_items]
        ing_en = [f"{x['unitEn']} {x['nameEn']}".strip() for x in si_items]
        img_m = re.search(r'\bimageResId\s*=\s*(R\.drawable\.[a-zA-Z0-9_]+)', body)
        drawable = img_m.group(1) if img_m else resolve_default_world_image(cat, allergens)
        recipes.append({
            "id": rid,
            "source_file": filename,
            "source_type": "KOTLIN_WORLD_STRUCTURED",
            "title_ar": extract_string_arg(body, "titleAr"),
            "title_en": extract_string_arg(body, "titleEn"),
            "cuisine": extract_string_arg(body, "cuisineId"),
            "category": cat,
            "prep_min": extract_int_arg(body, "prepMinutes") or 0,
            "cook_min": extract_int_arg(body, "cookMinutes") or 0,
            "servings": servings,
            "calories": total_cal,
            "protein_g": total_p,
            "carbs_g": total_c,
            "fat_g": total_f,
            "fiber_g": total_fib,
            "sugar_g": None,
            "saturated_fat_g": None,
            "sodium_mg": None,
            "has_structured_ingredients": len(si_items) > 0,
            "ingredients_ar": ing_ar,
            "ingredients_en": ing_en,
            "steps_ar": extract_list_strings(body, "stepsAr"),
            "steps_en": extract_list_strings(body, "stepsEn"),
            "allergens": allergens,
            "image_url": "",
            "image_drawable": drawable,
            "image_key": drawable,
            "nutrition_source": "USDA FoodData Central & Regional Tables",
            "nutrition_is_estimate": False,
            "overlaps_builtin": False,
            "has_exact_quantities_flag": all(x["amountG"] > 0 for x in si_items) if si_items else False,
        })
    return recipes


def parse_world_json() -> list[dict[str, Any]]:
    path = ASSETS / "nawashef_world_recipes_deduped.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    out = []
    for obj in data.get("recipes", []):
        est = obj.get("nutrition_per_serving_estimate") or {}
        out.append({
            "id": str(obj.get("id", "")).strip(),
            "source_file": "nawashef_world_recipes_deduped.json",
            "source_type": "JSON_WORLD_DEDUPED",
            "title_ar": str(obj.get("name_ar", "")).strip(),
            "title_en": str(obj.get("name_en", "")).strip(),
            "cuisine": str(obj.get("cuisine", "")).strip(),
            "category": str(obj.get("meal_type", "")).strip(),
            "prep_min": int(obj.get("prep_time_min") or 0),
            "cook_min": int(obj.get("cook_time_min") or 0),
            "servings": int(obj.get("servings") or 0),
            "calories": int(est.get("calories_kcal") or 0),
            "protein_g": float(est.get("protein_g") or 0.0),
            "carbs_g": float(est.get("carbs_g") or 0.0),
            "fat_g": float(est.get("fat_g") or 0.0),
            "fiber_g": float(est.get("fiber_g") or 0.0) if est.get("fiber_g") is not None else None,
            "sugar_g": None,
            "saturated_fat_g": None,
            "sodium_mg": None,
            "has_structured_ingredients": False,
            "ingredients_ar": list(obj.get("ingredients") or []),
            "ingredients_en": list(obj.get("ingredients") or []),
            "steps_ar": list(obj.get("instructions") or []),
            "steps_en": list(obj.get("instructions") or []),
            "allergens": list(obj.get("inferred_allergens") or []),
            "image_url": str(obj.get("image_url", "")).strip(),
            "image_drawable": "",
            "image_key": str(obj.get("image_url", "")).strip(),
            "nutrition_source": str(obj.get("nutrition_note", "")).strip(),
            "nutrition_is_estimate": bool(obj.get("nutrition_is_estimate", True)),
            "overlaps_builtin": bool(obj.get("overlaps_builtin_catalog", False)),
            "has_exact_quantities_flag": bool(obj.get("has_exact_quantities", False)),
        })
    return out


def parse_extended_json() -> list[dict[str, Any]]:
    path = ASSETS / "nawashef_extended_recipes_ar.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    out = []
    for obj in data.get("recipes", []):
        img_url = str(obj.get("img", "")).strip()
        out.append({
            "id": str(obj.get("id", "")).strip(),
            "source_file": "nawashef_extended_recipes_ar.json",
            "source_type": "JSON_EXTENDED_AR",
            "title_ar": str(obj.get("t", "")).strip(),
            "title_en": "",
            "cuisine": str(obj.get("cu", "")).strip(),
            "category": str(obj.get("c", "")).strip(),
            "prep_min": int(obj.get("pt") or 0),
            "cook_min": int(obj.get("ct") or 0),
            "servings": int(obj.get("sv") or 0),
            "calories": int(obj.get("cal") or 0),
            "protein_g": float(obj.get("p") or 0.0),
            "carbs_g": float(obj.get("cb") or 0.0),
            "fat_g": float(obj.get("f") or 0.0),
            "fiber_g": float(obj.get("fib")) if obj.get("fib") is not None else None,
            "sugar_g": float(obj.get("sug")) if obj.get("sug") is not None else None,
            "saturated_fat_g": float(obj.get("sf")) if obj.get("sf") is not None else None,
            "sodium_mg": float(obj.get("na")) if obj.get("na") is not None else None,
            "has_structured_ingredients": False,
            "ingredients_ar": list(obj.get("ig") or []),
            "ingredients_en": [],
            "steps_ar": list(obj.get("st") or []),
            "steps_en": [],
            "allergens": [],
            "image_url": img_url,
            "image_drawable": "",
            "image_key": img_url,
            "nutrition_source": "",
            "nutrition_is_estimate": True,
            "overlaps_builtin": False,
            "has_exact_quantities_flag": False,
        })
    return out


def audit_all() -> tuple[dict[str, Any], dict[str, Any]]:
    all_raw: list[dict[str, Any]] = []
    all_raw.extend(parse_discovery_catalog())
    all_raw.extend(parse_world_catalog_kt("GlobalRecipesArabCatalog.kt"))
    all_raw.extend(parse_world_catalog_kt("GlobalRecipesAsiaEuropeCatalog.kt"))
    all_raw.extend(parse_world_catalog_kt("GlobalRecipesAmericasAfricaCatalog.kt"))
    all_raw.extend(parse_world_json())
    all_raw.extend(parse_extended_json())

    # Active (non-overlapping) records
    active_raw = [r for r in all_raw if not r["overlaps_builtin"]]
    overlaps = [r for r in all_raw if r["overlaps_builtin"]]

    # Duplicate ID & title maps across active records
    id_counts = Counter(r["id"].lower() for r in active_raw)
    title_norm_counts = Counter(normalize_text(r["title_ar"] or r["title_en"]) for r in active_raw)
    title_norm_ids: dict[str, list[str]] = defaultdict(list)
    for r in active_raw:
        tn = normalize_text(r["title_ar"] or r["title_en"])
        if tn:
            title_norm_ids[tn].append(r["id"])

    # Step sequence frequency across active records
    step_sig_counts = Counter()
    first_step_counts = Counter()
    for r in active_raw:
        steps = r["steps_ar"] or r["steps_en"]
        sig = " | ".join(normalize_text(s) for s in steps if s.strip())
        if sig:
            step_sig_counts[sig] += 1
        if steps:
            first_step_counts[normalize_text(steps[0])] += 1

    # Image key frequency across active records
    image_key_counts = Counter()
    for r in active_raw:
        if r["image_key"]:
            image_key_counts[r["image_key"]] += 1

    ledger_entries = []
    status_counts = Counter()
    issue_counts = Counter()
    source_status_counts: dict[str, Counter] = defaultdict(Counter)
    macro_mismatch_examples = []
    identity_failure_examples = []
    seen_ids = set()

    for idx, r in enumerate(active_raw):
        issues: list[str] = []
        rid = r["id"]
        rid_lower = rid.lower()
        batch_id = f"BATCH-{(idx // 100) + 1:03d}"

        if rid_lower in seen_ids:
            issues.append("DUPLICATE_ID")
        seen_ids.add(rid_lower)

        title_ar = r["title_ar"]
        title_en = r["title_en"]
        title_blob = f"{title_ar} {title_en}".strip()
        if not title_blob:
            issues.append("MISSING_TITLE")

        ings = r["ingredients_ar"] or r["ingredients_en"]
        steps = r["steps_ar"] or r["steps_en"]
        ings_blob = " ".join(ings).lower()
        steps_blob = " ".join(steps).lower()

        # 1. Ingredient checks
        has_ingredients = len(ings) >= 2
        if not has_ingredients:
            issues.append("INSUFFICIENT_INGREDIENTS")

        has_quantified_ingredients = False
        if r["has_structured_ingredients"]:
            has_quantified_ingredients = bool(r["has_exact_quantities_flag"])
        elif ings:
            quantified_count = sum(1 for line in ings if QTY_RE.search(line) and UNIT_RE.search(line))
            ratio = quantified_count / len(ings)
            has_quantified_ingredients = (ratio >= 0.7) and (r["has_exact_quantities_flag"] is not False)
        if not has_quantified_ingredients:
            issues.append("MISSING_EXACT_QUANTITIES")

        # 2. Step checks
        if len(steps) < 3:
            issues.append("INSUFFICIENT_STEPS")
        step_sig = " | ".join(normalize_text(s) for s in steps if s.strip())
        if step_sig and step_sig_counts[step_sig] > 1:
            issues.append(f"DUPLICATE_STEP_TEMPLATE(x{step_sig_counts[step_sig]})")
            issue_counts["DUPLICATE_STEP_TEMPLATE"] += 1
        elif any(phrase.lower() in steps_blob for phrase in GENERIC_STEP_PHRASES):
            issues.append("GENERIC_TEMPLATE_STEP")
        if steps and first_step_counts[normalize_text(steps[0])] >= 20:
            issues.append("GENERIC_REPEATED_FIRST_STEP")

        # 3. Dish identity checks
        for rule_id, title_re, req_any, forbidden_any, step_cue in IDENTITY_RULES:
            if title_re.search(title_blob):
                if req_any and not any(tok.lower() in ings_blob for tok in req_any):
                    issues.append(f"{rule_id}_MISSING_SIGNATURE_INGREDIENT")
                    if len(identity_failure_examples) < 15:
                        identity_failure_examples.append({
                            "id": rid, "title": title_ar or title_en, "rule": rule_id,
                            "reason": "missing_signature_ingredient", "ingredients": ings
                        })
                if forbidden_any and any(tok.lower() in ings_blob for tok in forbidden_any):
                    issues.append(f"{rule_id}_FORBIDDEN_INGREDIENT")
                    if len(identity_failure_examples) < 15:
                        identity_failure_examples.append({
                            "id": rid, "title": title_ar or title_en, "rule": rule_id,
                            "reason": "forbidden_ingredient", "ingredients": ings
                        })
                if step_cue and not step_cue.search(steps_blob):
                    issues.append(f"{rule_id}_MISSING_SIGNATURE_TECHNIQUE")

        # 4. Nutrition checks
        cal = r["calories"]
        p, c, f = r["protein_g"], r["carbs_g"], r["fat_g"]
        has_macros = cal > 0 and (p > 0 or c > 0 or f > 0)
        macro_kcal = p * 4.0 + c * 4.0 + f * 9.0
        macro_delta = abs(macro_kcal - cal) if has_macros else None
        macro_pct_err = (macro_delta / max(cal, 1)) * 100.0 if macro_delta is not None else None

        nutrition_ok = True
        if not has_macros:
            issues.append("MISSING_NUTRITION")
            nutrition_ok = False
        else:
            if r["nutrition_is_estimate"]:
                issues.append("ESTIMATED_UNCALCULATED_NUTRITION")
                nutrition_ok = False
            if macro_delta is not None and macro_delta > max(65.0, cal * 0.22):
                issues.append("MACRO_CALORIE_MISMATCH")
                nutrition_ok = False
                if len(macro_mismatch_examples) < 15:
                    macro_mismatch_examples.append({
                        "id": rid, "source": r["source_file"], "title": title_ar or title_en,
                        "reported_kcal": cal, "macro_kcal": round(macro_kcal, 1),
                        "protein_g": p, "carbs_g": c, "fat_g": f,
                        "delta_kcal": round(macro_delta, 1), "pct_error": round(macro_pct_err or 0, 1)
                    })
            if p < 0 or c < 0 or f < 0 or cal < 15 or cal > 3500:
                issues.append("IMPLAUSIBLE_NUTRITION_RANGE")
                nutrition_ok = False

        # Mandatory 8-field completeness tracking
        missing_micro = []
        if r["fiber_g"] is None:
            missing_micro.append("fiberG")
        if r["sugar_g"] is None:
            missing_micro.append("sugarG")
        if r["saturated_fat_g"] is None:
            missing_micro.append("saturatedFatG")
        if r["sodium_mg"] is None:
            missing_micro.append("sodiumMg")
        if missing_micro:
            issues.append("INCOMPLETE_MICRONUTRITION(" + ",".join(missing_micro) + ")")

        # 5. Timing checks
        if r["prep_min"] <= 0 and r["cook_min"] <= 0:
            issues.append("INVALID_COOKING_TIME")
        if r["servings"] <= 0:
            issues.append("INVALID_SERVINGS")

        # 6. Image checks
        img_url = r["image_url"]
        img_key = r["image_key"]
        image_ok = False
        if not img_key:
            issues.append("MISSING_IMAGE")
        elif img_url:
            if not img_url.startswith("https://"):
                issues.append("NON_HTTPS_IMAGE_URL")
            elif WATERMARK_RE.search(img_url):
                issues.append("WATERMARKED_IMAGE_URL")
            elif image_key_counts[img_key] > 1:
                issues.append(f"DUPLICATE_IMAGE_URL(x{image_key_counts[img_key]})")
            else:
                image_ok = True
        else:
            # Bundled drawable fallback
            if image_key_counts[img_key] > 1:
                issues.append(f"SHARED_DRAWABLE_PLACEHOLDER(x{image_key_counts[img_key]})")
            else:
                image_ok = True

        # 7. Title duplication across catalog
        tn = normalize_text(title_ar or title_en)
        if tn and title_norm_counts[tn] > 1:
            issues.append(f"DUPLICATE_NORMALIZED_TITLE(x{title_norm_counts[tn]})")

        # Track normalized issue counters
        for iss in issues:
            base = iss.split("(")[0]
            if base != "DUPLICATE_STEP_TEMPLATE":
                issue_counts[base] += 1

        # Determine honest Publication Status (STRICT: zero false VERIFIED!)
        has_critical_identity_or_struct = any(
            x.startswith("DUPLICATE_ID")
            or x.startswith("MISSING_TITLE")
            or x.startswith("INSUFFICIENT_INGREDIENTS")
            or x.startswith("INSUFFICIENT_STEPS")
            or x.endswith("_FORBIDDEN_INGREDIENT")
            for x in issues
        )
        has_content_review_blocker = any(
            x.startswith("MISSING_EXACT_QUANTITIES")
            or x.startswith("DUPLICATE_STEP_TEMPLATE")
            or x.startswith("GENERIC_TEMPLATE_STEP")
            or x.startswith("GENERIC_REPEATED_FIRST_STEP")
            or x.endswith("_MISSING_SIGNATURE_INGREDIENT")
            or x.endswith("_MISSING_SIGNATURE_TECHNIQUE")
            or x.startswith("INVALID_COOKING_TIME")
            or x.startswith("INVALID_SERVINGS")
            for x in issues
        )
        has_nutrition_blocker = (not nutrition_ok) or bool(missing_micro)
        has_image_blocker = not image_ok

        if has_critical_identity_or_struct:
            status = "REJECTED"
        elif has_content_review_blocker:
            status = "NEEDS_REVIEW"
        elif has_nutrition_blocker:
            status = "NUTRITION_PENDING"
        elif has_image_blocker:
            status = "IMAGE_PENDING"
        else:
            status = "VERIFIED"

        status_counts[status] += 1
        source_status_counts[r["source_file"]][status] += 1

        ledger_entries.append({
            "batch_id": batch_id,
            "id": rid,
            "source_file": r["source_file"],
            "source_type": r["source_type"],
            "title_ar": title_ar,
            "title_en": title_en,
            "publication_status": status,
            "nutrition_ok": nutrition_ok,
            "missing_micronutrients": missing_micro,
            "image_ok": image_ok,
            "image_key": img_key,
            "has_quantified_ingredients": has_quantified_ingredients,
            "macro_kcal_reported": cal,
            "macro_kcal_computed": round(macro_kcal, 1) if has_macros else None,
            "issue_count": len(issues),
            "issues": issues,
        })

    # Top duplicate step sequences
    top_step_templates = [
        {"count": cnt, "preview": sig[:160]}
        for sig, cnt in step_sig_counts.most_common(10)
        if cnt > 1
    ]

    # Top reused image keys
    reused_images = [
        {"image_key": key, "count": cnt}
        for key, cnt in image_key_counts.most_common(20)
        if cnt > 1
    ]

    # Source breakdown
    source_totals = Counter(r["source_file"] for r in all_raw)
    summary = {
        "audit_version": AUDIT_VERSION,
        "total_raw_records_discovered": len(all_raw),
        "overlapping_records_skipped_from_active_pool": len(overlaps),
        "total_active_unique_records_audited": len(active_raw),
        "unique_ids_active": len(seen_ids),
        "duplicate_ids_active": len(active_raw) - len(seen_ids),
        "unique_step_sequences_active": len(step_sig_counts),
        "total_batches_of_100": (len(active_raw) + 99) // 100,
        "source_raw_counts": dict(source_totals),
        "publication_status_counts": dict(status_counts),
        "publication_status_by_source": {k: dict(v) for k, v in source_status_counts.items()},
        "issue_counts": dict(issue_counts.most_common()),
        "top_duplicate_step_templates": top_step_templates,
        "reused_image_assets": reused_images,
        "duplicate_normalized_titles_count": sum(1 for k, v in title_norm_counts.items() if k and v > 1),
        "duplicate_normalized_title_samples": [
            {"normalized_title": k, "count": v, "ids": title_norm_ids[k][:6]}
            for k, v in title_norm_counts.most_common(15)
            if k and v > 1
        ],
        "macro_mismatch_examples": macro_mismatch_examples,
        "identity_failure_examples": identity_failure_examples,
        "overlapping_world_json_ids": [r["id"] for r in overlaps],
    }

    ledger = {
        "audit_version": AUDIT_VERSION,
        "summary_ref": "scripts/recipe_audit_summary.json",
        "total_entries": len(ledger_entries),
        "entries": ledger_entries,
    }
    return ledger, summary


def main() -> None:
    SCRIPTS.mkdir(parents=True, exist_ok=True)
    ledger, summary = audit_all()
    (SCRIPTS / "recipe_audit_ledger.json").write_text(
        json.dumps(ledger, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    (SCRIPTS / "recipe_audit_summary.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
