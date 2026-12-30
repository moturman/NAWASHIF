import { applyApiSecurityHeaders, applyCorsHeaders, checkRateLimit, extractClientIp, getFirestoreDb, isOperationalAdminClaims, recordApiError, recordSystemEvent, sanitizePublicError, verifyBearerUser, } from '../_firebaseAdmin.js';
import { DEFAULT_PROMO_DURATION_DAYS, buildPromoRedemptionsCsv, generateBatchPromoCodes, isValidPromoCodeFormat, normalizePromoCode, } from '../_promo.js';
function toIso(value) {
    if (!value)
        return '';
    if (typeof value.toDate === 'function')
        return value.toDate().toISOString();
    if (value instanceof Date)
        return value.toISOString();
    return '';
}
function parseOptionalIsoDate(raw) {
    const s = String(raw ?? '').trim();
    if (!s)
        return null;
    const ms = Date.parse(s);
    if (!Number.isFinite(ms))
        return null;
    return new Date(ms);
}
export default async function handler(req, res) {
    applyApiSecurityHeaders(res, req);
    if (applyCorsHeaders(req, res))
        return;
    let callerUid;
    try {
        const ip = extractClientIp(req);
        const caller = await verifyBearerUser(req);
        callerUid = caller.uid;
        if (!isOperationalAdminClaims(caller)) {
            return res.status(403).json({ error: 'FORBIDDEN: Operational admin required' });
        }
        if (!(await checkRateLimit(`admin_promos:${caller.uid}:${ip}`, 40, 60_000))) {
            return res.status(429).json({ error: 'RATE_LIMITED' });
        }
        const db = getFirestoreDb();
        const nowDate = new Date();
        if (req.method === 'GET') {
            const search = String(req.query?.search || '').trim().toLowerCase();
            const format = String(req.query?.format || 'json').trim().toLowerCase();
            const [codesSnap, redemptionsSnap] = await Promise.all([
                db.collection('promoCodes').orderBy('updatedAt', 'desc').limit(300).get(),
                db.collection('promoRedemptions').orderBy('redeemedAt', 'desc').limit(500).get(),
            ]);
            const codes = codesSnap.docs.map((doc) => {
                const d = doc.data();
                return {
                    code: doc.id,
                    campaignId: String(d.campaignId || doc.id),
                    campaignName: String(d.campaignName || doc.id),
                    active: d.active === true,
                    durationDays: Number(d.durationDays || DEFAULT_PROMO_DURATION_DAYS),
                    maxRedemptions: Number(d.maxRedemptions || 0),
                    currentRedemptions: Number(d.currentRedemptions || 0),
                    singlePerUser: d.singlePerUser !== false,
                    startsAtIso: toIso(d.startsAt),
                    expiresAtIso: toIso(d.expiresAt),
                    createdAtIso: toIso(d.createdAt),
                    updatedAtIso: toIso(d.updatedAt),
                };
            });
            const redemptions = redemptionsSnap.docs
                .map((doc) => {
                const d = doc.data();
                return {
                    id: doc.id,
                    code: String(d.code || ''),
                    campaignId: String(d.campaignId || ''),
                    userId: String(d.userId || ''),
                    userEmail: String(d.userEmail || ''),
                    durationDays: Number(d.durationDays || DEFAULT_PROMO_DURATION_DAYS),
                    status: String(d.status || 'ACTIVE'),
                    redeemedAtIso: toIso(d.redeemedAt),
                    expiresAtIso: toIso(d.expiresAt),
                };
            })
                .filter((r) => {
                if (!search)
                    return true;
                return (r.code.toLowerCase().includes(search) ||
                    r.campaignId.toLowerCase().includes(search) ||
                    r.userEmail.toLowerCase().includes(search) ||
                    r.userId.toLowerCase().includes(search));
            });
            const activeCodesCount = codes.filter((c) => c.active).length;
            const totalRedemptions = codes.reduce((acc, c) => acc + c.currentRedemptions, 0);
            if (format === 'csv') {
                const csv = buildPromoRedemptionsCsv(redemptions);
                res.setHeader('Content-Type', 'text/csv; charset=utf-8');
                res.setHeader('Content-Disposition', 'attachment; filename="nawashef-promo-redemptions.csv"');
                return res.status(200).send(csv);
            }
            return res.status(200).json({
                stats: {
                    totalCodes: codes.length,
                    activeCodes: activeCodesCount,
                    inactiveCodes: codes.length - activeCodesCount,
                    totalRedemptions,
                },
                codes,
                redemptions: redemptions.slice(0, 200),
            });
        }
        if (req.method === 'POST') {
            const body = typeof req.body === 'object' && req.body !== null ? req.body : {};
            const action = String(body.action || 'create').trim().toLowerCase();
            if (action === 'toggle') {
                const code = normalizePromoCode(body.code);
                if (!isValidPromoCodeFormat(code)) {
                    return res.status(400).json({ error: 'INVALID_CODE_FORMAT' });
                }
                const active = body.active === true;
                await db.collection('promoCodes').doc(code).update({
                    active,
                    updatedBy: caller.uid,
                    updatedAt: nowDate,
                });
                await recordSystemEvent({
                    eventType: 'ADMIN_PROMO_TOGGLED',
                    severity: 'INFO',
                    message: `Promo ${code} set active=${active}`,
                    actorId: caller.uid,
                });
                return res.status(200).json({ ok: true, code, active });
            }
            const durationDays = Math.max(1, Math.min(365, Math.round(Number(body.durationDays || DEFAULT_PROMO_DURATION_DAYS))));
            const maxRedemptions = Math.max(0, Math.min(1_000_000, Math.round(Number(body.maxRedemptions || 0))));
            const campaignName = String(body.campaignName || 'NAWASHEF Promo').trim().slice(0, 80);
            const campaignId = normalizePromoCode(body.campaignId || campaignName.replace(/\s+/g, '_')).slice(0, 40) || 'PROMO';
            const singlePerUser = body.singlePerUser !== false;
            const startsAt = parseOptionalIsoDate(body.startsAtIso);
            const expiresAt = parseOptionalIsoDate(body.expiresAtIso);
            if (action === 'batch') {
                const prefix = String(body.prefix || 'NW60');
                const count = Math.max(1, Math.min(100, Math.round(Number(body.count || 10))));
                const generated = generateBatchPromoCodes({ prefix, count });
                const batch = db.batch();
                generated.forEach((code) => {
                    batch.set(db.collection('promoCodes').doc(code), {
                        code,
                        campaignId,
                        campaignName,
                        active: true,
                        durationDays,
                        maxRedemptions: maxRedemptions > 0 ? maxRedemptions : 1,
                        currentRedemptions: 0,
                        singlePerUser,
                        startsAt,
                        expiresAt,
                        createdBy: caller.uid,
                        createdAt: nowDate,
                        updatedAt: nowDate,
                    });
                });
                await batch.commit();
                await recordSystemEvent({
                    eventType: 'ADMIN_PROMO_BATCH_CREATED',
                    severity: 'INFO',
                    message: `Created ${generated.length} promo codes for ${campaignId} (${durationDays}d)`,
                    actorId: caller.uid,
                });
                return res.status(201).json({ ok: true, createdCount: generated.length, codes: generated });
            }
            const code = normalizePromoCode(body.code);
            if (!isValidPromoCodeFormat(code)) {
                return res.status(400).json({ error: 'INVALID_CODE_FORMAT' });
            }
            const codeRef = db.collection('promoCodes').doc(code);
            const existing = await codeRef.get();
            if (existing.exists) {
                return res.status(409).json({ error: 'CODE_ALREADY_EXISTS' });
            }
            await codeRef.set({
                code,
                campaignId,
                campaignName,
                active: body.active !== false,
                durationDays,
                maxRedemptions,
                currentRedemptions: 0,
                singlePerUser,
                startsAt,
                expiresAt,
                createdBy: caller.uid,
                createdAt: nowDate,
                updatedAt: nowDate,
            });
            await recordSystemEvent({
                eventType: 'ADMIN_PROMO_CREATED',
                severity: 'INFO',
                message: `Created promo ${code} (${durationDays}d, max=${maxRedemptions || 'unlimited'})`,
                actorId: caller.uid,
            });
            return res.status(201).json({ ok: true, code, durationDays, maxRedemptions });
        }
        return res.status(405).json({ error: 'METHOD_NOT_ALLOWED' });
    }
    catch (err) {
        const safe = sanitizePublicError(err, 'ADMIN_PROMOS_ERROR');
        await recordApiError({
            endpoint: '/api/admin/promos',
            statusCode: safe.status,
            errorCode: String(err?.message || safe.code).slice(0, 140),
            userId: callerUid,
        });
        return res.status(safe.status).json({ error: safe.code });
    }
}
//# sourceMappingURL=promos.js.map