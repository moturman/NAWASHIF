/**
 * Local in-process concurrency stress benchmark for NAWASHEF 3.0 core pure handlers:
 * - Entitlement priority resolution (Paid > Promo > Free > Blocked)
 * - Rate-limit window evaluation
 * - Atomic promo redemption conflict/cap enforcement (serialized in-memory transaction model)
 *
 * NOTE: This benchmarks local CPU/handler logic inside Node.js. It does NOT simulate
 * distributed Firestore network round-trips, Cloud Run cold starts, or live Gemini API quotas.
 */
import { performance } from 'node:perf_hooks';
import {
  PROMO_DAY_MS,
  resolveScannerEntitlement,
  validatePromoRedemption,
} from './api/_promo.ts';
import { evaluateRateLimitWindow } from './api/_rateLimit.ts';

function percentile(sorted, p) {
  if (sorted.length === 0) return 0;
  const idx = Math.min(sorted.length - 1, Math.max(0, Math.ceil((p / 100) * sorted.length) - 1));
  return sorted[idx];
}

async function runStage(concurrency) {
  const nowMs = Date.now();
  const latencies = new Float64Array(concurrency);
  let errors = 0;
  let rateLimited = 0;
  let promoAccepted = 0;
  let promoRejectedCapOrDup = 0;

  // Simulated atomic promo store capped at 250 redemptions
  const promoRecord = {
    code: 'NAWASHEF2M',
    campaignId: 'BENCH_60D',
    campaignName: 'Benchmark',
    active: true,
    durationDays: 60,
    maxRedemptions: 250,
    currentRedemptions: 0,
    startsAtMs: nowMs - PROMO_DAY_MS,
    expiresAtMs: nowMs + 30 * PROMO_DAY_MS,
    singlePerUser: true,
  };
  const redeemedUsers = new Set();

  const startWall = performance.now();
  const tasks = new Array(concurrency);
  for (let i = 0; i < concurrency; i++) {
    tasks[i] = Promise.resolve().then(() => {
      const t0 = performance.now();
      try {
        const uid = `user_${i % Math.max(10, Math.floor(concurrency * 0.8))}`;

        // 1. Rate-limit evaluation
        const rl = evaluateRateLimitWindow({
          currentCount: i % 35,
          resetAtMs: nowMs + 60_000,
          nowMs,
          maxRequests: 30,
          windowMs: 60_000,
        });
        if (!rl.allowed) rateLimited++;

        // 2. Scanner entitlement resolution
        const ent = resolveScannerEntitlement({
          paidActive: i % 10 === 0,
          paidExpiresAtMs: nowMs + 30 * PROMO_DAY_MS,
          promoActive: i % 5 === 1,
          promoExpiresAtMs: nowMs + 60 * PROMO_DAY_MS,
          promoCode: 'NAWASHEF2M',
          freeLastUsedAtMs: nowMs - 60_000,
          freeNextAllowedAtMs: i % 3 === 0 ? nowMs + 86_000_000 : nowMs - 1000,
          nowMs,
        });
        if (typeof ent.allowed !== 'boolean') errors++;

        // 3. Atomic promo redemption race (first 250 unique users succeed; zero over-allocation)
        const check = validatePromoRedemption({
          rawCode: 'NAWASHEF2M',
          record: promoRecord,
          alreadyRedeemedByUser: redeemedUsers.has(uid),
          nowMs,
        });
        if (check.valid) {
          redeemedUsers.add(uid);
          promoRecord.currentRedemptions++;
          promoAccepted++;
        } else {
          promoRejectedCapOrDup++;
        }
      } catch {
        errors++;
      } finally {
        latencies[i] = performance.now() - t0;
      }
    });
  }

  await Promise.all(tasks);
  const totalMs = performance.now() - startWall;
  const sorted = Array.from(latencies).sort((a, b) => a - b);
  const memMb = (process.memoryUsage().heapUsed / (1024 * 1024)).toFixed(1);

  return {
    concurrency,
    totalMs: Number(totalMs.toFixed(2)),
    throughputOpsSec: Math.round((concurrency / totalMs) * 1000),
    p50Ms: Number(percentile(sorted, 50).toFixed(4)),
    p95Ms: Number(percentile(sorted, 95).toFixed(4)),
    p99Ms: Number(percentile(sorted, 99).toFixed(4)),
    errors,
    rateLimited,
    promoAccepted,
    promoCapIntegrityOk: promoRecord.currentRedemptions <= promoRecord.maxRedemptions,
    promoRejectedCapOrDup,
    heapMb: Number(memMb),
  };
}

const stages = [100, 500, 1000, 5000, 10000];
const results = [];
for (const c of stages) {
  results.push(await runStage(c));
}
console.log(JSON.stringify({ scope: 'LOCAL_IN_PROCESS_CORE_HANDLERS_ONLY', results }, null, 2));
