import crypto from 'node:crypto';
import { applyApiSecurityHeaders, applyCorsHeaders, checkRateLimit, extractClientIp, getFirestoreDb, recordApiError, sanitizePublicError, verifyBearerUser, } from '../_firebaseAdmin.js';
import { isSubscriptionActiveAt } from '../_paytabs.js';
import { canRefundScannerToken, computeNextScannerAllowedAt, evaluateScannerQuotaState, } from '../_scannerQuota.js';
import { computeRemainingDays, isPromoEntitlementActiveAt, resolveScannerEntitlement, } from '../_promo.js';
function timestampToMs(value) {
    if (!value)
        return null;
    if (typeof value.toMillis === 'function')
        return value.toMillis();
    if (typeof value.toDate === 'function')
        return value.toDate().getTime();
    if (value instanceof Date)
        return value.getTime();
    return null;
}
function toIsoOrNull(ms) {
    if (!ms || !Number.isFinite(ms))
        return null;
    return new Date(ms).toISOString();
}
export default async function handler(req, res) {
    applyApiSecurityHeaders(res, req);
    if (applyCorsHeaders(req, res))
        return;
    if (req.method !== 'GET' && req.method !== 'POST') {
        return res.status(405).json({ error: 'METHOD_NOT_ALLOWED' });
    }
    let userIdForLog;
    try {
        const ip = extractClientIp(req);
        const user = await verifyBearerUser(req);
        userIdForLog = user.uid;
        if (!(await checkRateLimit(`scanner_quota:${user.uid}:${ip}`, 30, 60_000))) {
            return res.status(429).json({ error: 'RATE_LIMITED' });
        }
        const action = req.method === 'GET' ? 'status' : String(req.body?.action || 'status').toLowerCase();
        const db = getFirestoreDb();
        const nowMs = Date.now();
        const nowDate = new Date(nowMs);
        const [subSnap, promoSnap] = await Promise.all([
            db.collection('subscriptions').doc(user.uid).get(),
            db.collection('promoEntitlements').doc(user.uid).get(),
        ]);
        const subData = subSnap.exists ? subSnap.data() : null;
        const expRaw = subData?.expiresAt;
        const expDate = expRaw && typeof expRaw.toDate === 'function' ? expRaw.toDate() : null;
        const isPaidActive = Boolean(subData && isSubscriptionActiveAt(String(subData.status || ''), expDate, nowDate));
        const promoData = promoSnap.exists ? promoSnap.data() : null;
        const promoExpMs = timestampToMs(promoData?.expiresAt);
        const isPromoActive = Boolean(promoData && isPromoEntitlementActiveAt(String(promoData.status || ''), promoExpMs, nowMs));
        const promoCode = promoData?.activeCode ? String(promoData.activeCode) : null;
        const usageRef = db.collection('scannerUsage').doc(user.uid);
        if (action === 'status') {
            const usageSnap = isPaidActive || isPromoActive ? null : await usageRef.get();
            const usage = usageSnap?.exists ? usageSnap.data() : null;
            const resolved = resolveScannerEntitlement({
                paidActive: isPaidActive,
                paidExpiresAtMs: expDate?.getTime() ?? null,
                promoActive: isPromoActive,
                promoExpiresAtMs: promoExpMs,
                promoCode,
                freeLastUsedAtMs: timestampToMs(usage?.lastUsedAt),
                freeNextAllowedAtMs: timestampToMs(usage?.nextAllowedAt),
                nowMs,
            });
            return res.status(200).json({
                allowed: resolved.allowed,
                canScan: resolved.allowed,
                isPremium: resolved.isPremium,
                isPromoActive: resolved.isPromoActive,
                entitlementSource: resolved.source,
                remainingFreeScans: resolved.remainingFreeScans,
                remainingSeconds: resolved.remainingSeconds,
                nextAllowedAtMs: resolved.nextAllowedAtMs,
                nextResetAt: resolved.allowed ? null : toIsoOrNull(resolved.nextAllowedAtMs),
                promoCode: resolved.promoCode,
                promoExpiresAtIso: toIsoOrNull(resolved.promoExpiresAtMs),
                promoRemainingDays: resolved.promoRemainingDays,
            });
        }
        if (action === 'reserve') {
            if (isPaidActive) {
                return res.status(200).json({
                    allowed: true,
                    canScan: true,
                    remainingFreeScans: 999999,
                    isPremium: true,
                    isPromoActive: false,
                    entitlementSource: 'PAID',
                    remainingSeconds: 0,
                    nextAllowedAtMs: null,
                    nextResetAt: null,
                    scanToken: `premium_${crypto.randomUUID()}`,
                });
            }
            if (isPromoActive) {
                return res.status(200).json({
                    allowed: true,
                    canScan: true,
                    remainingFreeScans: 999999,
                    isPremium: true,
                    isPromoActive: true,
                    entitlementSource: 'PROMO',
                    promoCode,
                    promoExpiresAtIso: toIsoOrNull(promoExpMs),
                    promoRemainingDays: computeRemainingDays(promoExpMs, nowMs),
                    remainingSeconds: 0,
                    nextAllowedAtMs: null,
                    nextResetAt: null,
                    scanToken: `promo_${crypto.randomUUID()}`,
                });
            }
            const scanToken = crypto.randomUUID();
            const result = await db.runTransaction(async (t) => {
                const usageSnap = await t.get(usageRef);
                const existing = usageSnap.exists ? usageSnap.data() : null;
                const currentStatus = evaluateScannerQuotaState({
                    lastUsedAtMs: timestampToMs(existing?.lastUsedAt),
                    nextAllowedAtMs: timestampToMs(existing?.nextAllowedAt),
                    isPremium: false,
                    nowMs,
                });
                if (!currentStatus.allowed) {
                    return { reserved: false, status: currentStatus, token: null };
                }
                const nextAllowedMs = computeNextScannerAllowedAt(nowMs);
                t.set(usageRef, {
                    userId: user.uid,
                    lastUsedAt: nowDate,
                    nextAllowedAt: new Date(nextAllowedMs),
                    prevLastUsedAt: existing?.lastUsedAt || null,
                    prevNextAllowedAt: existing?.nextAllowedAt || null,
                    pendingScanToken: scanToken,
                    reservedAtMs: nowMs,
                    lastRefundAt: existing?.lastRefundAt || null,
                    refunded: false,
                    updatedAt: nowDate,
                });
                return {
                    reserved: true,
                    status: {
                        allowed: true,
                        isPremium: false,
                        remainingSeconds: 24 * 60 * 60,
                        nextAllowedAtMs: nextAllowedMs,
                    },
                    token: scanToken,
                };
            });
            if (!result.reserved) {
                return res.status(429).json({
                    error: 'SCANNER_DAILY_LIMIT_REACHED',
                    ...result.status,
                    canScan: false,
                    remainingFreeScans: 0,
                    nextResetAt: toIsoOrNull(result.status.nextAllowedAtMs),
                });
            }
            return res.status(200).json({
                ...result.status,
                canScan: false,
                remainingFreeScans: 0,
                nextResetAt: toIsoOrNull(result.status.nextAllowedAtMs),
                scanToken: result.token,
            });
        }
        if (action === 'refund') {
            const scanToken = String(req.body?.scanToken || '').trim();
            if (!scanToken) {
                return res.status(400).json({ ok: false, refunded: false, error: 'MISSING_SCAN_TOKEN' });
            }
            const refunded = await db.runTransaction(async (t) => {
                const usageSnap = await t.get(usageRef);
                if (!usageSnap.exists)
                    return false;
                const existing = usageSnap.data();
                if (!canRefundScannerToken({
                    storedToken: existing.pendingScanToken,
                    requestedToken: scanToken,
                    alreadyRefunded: Boolean(existing.refunded),
                    reservedAtMs: Number.isFinite(existing.reservedAtMs) ? existing.reservedAtMs : timestampToMs(existing.lastUsedAt),
                    lastRefundAtMs: timestampToMs(existing.lastRefundAt),
                    nowMs,
                })) {
                    return false;
                }
                t.update(usageRef, {
                    lastUsedAt: existing.prevLastUsedAt || null,
                    nextAllowedAt: existing.prevNextAllowedAt || nowDate,
                    lastRefundAt: nowDate,
                    refunded: true,
                    updatedAt: nowDate,
                });
                return true;
            });
            return res.status(200).json({ ok: refunded, refunded });
        }
        return res.status(400).json({ error: 'INVALID_ACTION' });
    }
    catch (err) {
        const safe = sanitizePublicError(err, 'SCANNER_QUOTA_ERROR');
        await recordApiError({
            endpoint: '/api/scanner/quota',
            statusCode: safe.status,
            errorCode: String(err?.message || safe.code).slice(0, 140),
            userId: userIdForLog,
        });
        return res.status(safe.status).json({ error: safe.code });
    }
}
//# sourceMappingURL=quota.js.map