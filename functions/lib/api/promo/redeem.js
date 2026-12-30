import { applyApiSecurityHeaders, applyCorsHeaders, checkRateLimit, extractClientIp, getFirebaseAdmin, getFirestoreDb, recordApiError, recordSystemEvent, sanitizePublicError, verifyBearerUser, } from '../_firebaseAdmin.js';
import { DEFAULT_PROMO_DURATION_DAYS, computePromoExpiryMs, computeRemainingDays, formatPromoSuccessMessage, isValidPromoCodeFormat, normalizePromoCode, validatePromoRedemption, } from '../_promo.js';
function timestampToMs(value) {
    if (!value)
        return null;
    if (typeof value.toMillis === 'function')
        return value.toMillis();
    if (typeof value.toDate === 'function')
        return value.toDate().getTime();
    if (value instanceof Date)
        return value.getTime();
    if (typeof value === 'number' && Number.isFinite(value))
        return value;
    return null;
}
const ERROR_STATUS_MAP = {
    INVALID_FORMAT: {
        status: 400,
        messageEn: 'Please enter a valid promo code (4–32 letters or numbers).',
        messageAr: 'يرجى إدخال كود ترويجي صالح (4–32 حرفاً أو رقماً).',
    },
    CODE_NOT_FOUND: {
        status: 404,
        messageEn: 'This promo code was not found. Please check the spelling and try again.',
        messageAr: 'كود الخصم غير موجود. تأكد من كتابته بشكل صحيح وحاول مرة أخرى.',
    },
    CODE_DISABLED: {
        status: 409,
        messageEn: 'This promo code is no longer active.',
        messageAr: 'هذا الكود الترويجي غير مفعّل حالياً.',
    },
    CODE_NOT_STARTED: {
        status: 409,
        messageEn: 'This promo code campaign has not started yet.',
        messageAr: 'لم تبدأ حملة هذا الكود الترويجي بعد.',
    },
    CODE_EXPIRED: {
        status: 409,
        messageEn: 'This promo code has expired.',
        messageAr: 'انتهت صلاحية هذا الكود الترويجي.',
    },
    CODE_MAX_REDEMPTIONS: {
        status: 409,
        messageEn: 'This promo code has reached its maximum number of redemptions.',
        messageAr: 'وصل هذا الكود إلى الحد الأقصى للاستخدام.',
    },
    ALREADY_REDEEMED: {
        status: 409,
        messageEn: 'You have already redeemed this promo code.',
        messageAr: 'لقد قمت باستخدام هذا الكود الترويجي مسبقاً.',
    },
    ALREADY_REDEEMED_CAMPAIGN: {
        status: 409,
        messageEn: 'You have already used a promo code from this campaign.',
        messageAr: 'لقد استخدمت كوداً من هذه الحملة مسبقاً.',
    },
};
export default async function handler(req, res) {
    applyApiSecurityHeaders(res, req);
    if (applyCorsHeaders(req, res))
        return;
    if (req.method !== 'POST') {
        return res.status(405).json({ error: 'METHOD_NOT_ALLOWED' });
    }
    let userIdForLog;
    try {
        const ip = extractClientIp(req);
        const user = await verifyBearerUser(req);
        userIdForLog = user.uid;
        // Strict per-user anti-brute-force rate limit keyed by verified Firebase UID
        if (!(await checkRateLimit(`promo_redeem:${user.uid}`, 10, 60_000))) {
            return res.status(429).json({
                error: 'RATE_LIMITED',
                messageEn: 'Too many promo attempts. Please wait a minute and try again.',
                messageAr: 'محاولات كثيرة جداً. يرجى الانتظار دقيقة ثم المحاولة مجدداً.',
            });
        }
        const rawCode = String(req.body?.code || '');
        const normalizedCode = normalizePromoCode(rawCode);
        if (!isValidPromoCodeFormat(normalizedCode)) {
            const meta = ERROR_STATUS_MAP.INVALID_FORMAT;
            return res.status(meta.status).json({
                ok: false,
                error: 'INVALID_FORMAT',
                messageEn: meta.messageEn,
                messageAr: meta.messageAr,
            });
        }
        const db = getFirestoreDb();
        const adm = getFirebaseAdmin();
        const nowMs = Date.now();
        const nowDate = new Date(nowMs);
        const codeRef = db.collection('promoCodes').doc(normalizedCode);
        const redemptionRef = db.collection('promoRedemptions').doc(`${normalizedCode}_${user.uid}`);
        const entitlementRef = db.collection('promoEntitlements').doc(user.uid);
        const userSummaryRef = db.collection('adminUserSummaries').doc(user.uid);
        const txResult = await db.runTransaction(async (t) => {
            const [codeSnap, existingRedemptionSnap, entitlementSnap] = await Promise.all([
                t.get(codeRef),
                t.get(redemptionRef),
                t.get(entitlementRef),
            ]);
            let record = null;
            let campaignRedemptionExists = false;
            if (codeSnap.exists) {
                const d = codeSnap.data();
                const campaignId = String(d.campaignId || normalizedCode).trim();
                record = {
                    code: normalizedCode,
                    campaignId,
                    campaignName: String(d.campaignName || campaignId),
                    active: d.active === true,
                    durationDays: Math.max(1, Number(d.durationDays || DEFAULT_PROMO_DURATION_DAYS)),
                    maxRedemptions: Math.max(0, Number(d.maxRedemptions || 0)),
                    currentRedemptions: Math.max(0, Number(d.currentRedemptions || 0)),
                    startsAtMs: timestampToMs(d.startsAt),
                    expiresAtMs: timestampToMs(d.expiresAt),
                    singlePerUser: d.singlePerUser !== false,
                };
                if (record.singlePerUser && campaignId && campaignId !== normalizedCode) {
                    const campRef = db.collection('promoCampaignLocks').doc(`${campaignId}_${user.uid}`);
                    const campSnap = await t.get(campRef);
                    campaignRedemptionExists = campSnap.exists;
                }
            }
            const validation = validatePromoRedemption({
                rawCode: normalizedCode,
                record,
                alreadyRedeemedByUser: existingRedemptionSnap.exists,
                alreadyRedeemedCampaignByUser: campaignRedemptionExists,
                nowMs,
            });
            if (!validation.valid || !record) {
                return { ok: false, errorCode: validation.errorCode || 'CODE_NOT_FOUND' };
            }
            const existingExpMs = entitlementSnap.exists ? timestampToMs(entitlementSnap.data()?.expiresAt) : null;
            const newExpiresMs = computePromoExpiryMs({
                nowMs,
                durationDays: record.durationDays,
                existingPromoExpiresAtMs: existingExpMs,
            });
            const newExpiresDate = new Date(newExpiresMs);
            t.update(codeRef, {
                currentRedemptions: adm.firestore.FieldValue.increment(1),
                lastRedeemedAt: nowDate,
                updatedAt: nowDate,
            });
            t.set(redemptionRef, {
                code: normalizedCode,
                campaignId: record.campaignId,
                campaignName: record.campaignName,
                userId: user.uid,
                userEmail: String(user.email || '').toLowerCase(),
                durationDays: record.durationDays,
                status: 'ACTIVE',
                redeemedAt: nowDate,
                expiresAt: newExpiresDate,
                updatedAt: nowDate,
            });
            if (record.singlePerUser && record.campaignId && record.campaignId !== normalizedCode) {
                t.set(db.collection('promoCampaignLocks').doc(`${record.campaignId}_${user.uid}`), {
                    campaignId: record.campaignId,
                    code: normalizedCode,
                    userId: user.uid,
                    redeemedAt: nowDate,
                });
            }
            t.set(entitlementRef, {
                userId: user.uid,
                status: 'ACTIVE',
                activeCode: normalizedCode,
                campaignId: record.campaignId,
                durationDays: record.durationDays,
                activatedAt: nowDate,
                expiresAt: newExpiresDate,
                source: 'PROMO_CODE',
                updatedAt: nowDate,
            }, { merge: true });
            // Keep admin summary read-only mirror synced without touching health records
            t.set(userSummaryRef, {
                promoStatus: 'ACTIVE',
                promoCode: normalizedCode,
                promoExpiresAt: newExpiresDate,
                updatedAt: nowDate,
            }, { merge: true });
            return {
                ok: true,
                code: normalizedCode,
                campaignId: record.campaignId,
                durationDays: record.durationDays,
                expiresAtMs: newExpiresMs,
                remainingDays: computeRemainingDays(newExpiresMs, nowMs),
            };
        });
        if (!txResult.ok) {
            const meta = ERROR_STATUS_MAP[txResult.errorCode] || ERROR_STATUS_MAP.CODE_NOT_FOUND;
            return res.status(meta.status).json({
                ok: false,
                error: txResult.errorCode,
                messageEn: meta.messageEn,
                messageAr: meta.messageAr,
            });
        }
        await recordSystemEvent({
            eventType: 'PROMO_REDEEMED',
            severity: 'INFO',
            message: `Promo ${txResult.code} redeemed for ${txResult.durationDays}d`,
            actorId: user.uid,
        });
        return res.status(200).json({
            ok: true,
            code: txResult.code,
            campaignId: txResult.campaignId,
            status: 'ACTIVE',
            durationDays: txResult.durationDays,
            remainingDays: txResult.remainingDays,
            expiresAtIso: new Date(txResult.expiresAtMs).toISOString(),
            messageEn: formatPromoSuccessMessage(txResult.durationDays, 'en'),
            messageAr: formatPromoSuccessMessage(txResult.durationDays, 'ar'),
        });
    }
    catch (err) {
        const safe = sanitizePublicError(err, 'PROMO_REDEEM_ERROR');
        await recordApiError({
            endpoint: '/api/promo/redeem',
            statusCode: safe.status,
            errorCode: String(err?.message || safe.code).slice(0, 140),
            userId: userIdForLog,
        });
        return res.status(safe.status).json({ ok: false, error: safe.code });
    }
}
//# sourceMappingURL=redeem.js.map