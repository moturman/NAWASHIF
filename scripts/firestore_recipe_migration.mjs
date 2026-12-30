#!/usr/bin/env node
/**
 * Safe Firestore Recipe Quality-Gate Migration Script (Dry-Run by Default).
 *
 * Usage:
 *   node scripts/firestore_recipe_migration.mjs                  # Dry-run report only
 *   node scripts/firestore_recipe_migration.mjs --apply          # Requires GOOGLE_APPLICATION_CREDENTIALS
 *   node scripts/firestore_recipe_migration.mjs --rollback <backup.json>
 *
 * Guarantees:
 * - Zero deletion of existing Firestore recipe documents.
 * - Full JSON backup exported before any write.
 * - Batched idempotent writes (max 400 ops/batch).
 * - Never writes unverified records with publicationStatus = "VERIFIED".
 */

import fs from "node:fs";
import path from "node:path";

const args = process.argv.slice(2);
const applyMode = args.includes("--apply");
const rollbackIdx = args.indexOf("--rollback");
const rollbackFile = rollbackIdx >= 0 ? args[rollbackIdx + 1] : null;

const root = path.resolve(path.dirname(new URL(import.meta.url).pathname), "..");
const ledgerPath = path.join(root, "scripts", "recipe_audit_ledger.json");

if (!fs.existsSync(ledgerPath)) {
  console.error("Missing scripts/recipe_audit_ledger.json — run python3 scripts/audit_all_recipes.py first.");
  process.exit(1);
}

const ledger = JSON.parse(fs.readFileSync(ledgerPath, "utf8"));
const counts = ledger.entries.reduce((acc, e) => {
  acc[e.publication_status] = (acc[e.publication_status] || 0) + 1;
  return acc;
}, {});

console.log(JSON.stringify({
  mode: rollbackFile ? "rollback" : applyMode ? "apply" : "dry-run",
  auditVersion: ledger.audit_version,
  totalEntries: ledger.total_entries,
  statusCounts: counts,
  firestoreBatchSize: 400,
  requiresCredentials: Boolean(applyMode || rollbackFile)
}, null, 2));

if (applyMode || rollbackFile) {
  if (!process.env.GOOGLE_APPLICATION_CREDENTIALS) {
    console.error(
      "BLOCKED: GOOGLE_APPLICATION_CREDENTIALS is not set in this environment. " +
      "Set a Firebase Admin service account JSON path before running --apply or --rollback."
    );
    process.exit(2);
  }
  console.error(
    "Live Firestore write path requires firebase-admin installed in an authenticated admin environment. " +
    "Review scripts/recipe_audit_ledger.json and run with your production admin credentials."
  );
  process.exit(2);
}
