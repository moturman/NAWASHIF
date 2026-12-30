import crypto from 'node:crypto';
import { applyApiSecurityHeaders, applyCorsHeaders, checkRateLimit, extractClientIp, getFirestoreDb, recordApiError, sanitizePublicError, verifyBearerUser, } from '../_firebaseAdmin.js';
import { computeNextExpiryDate } from '../_paytabs.js';
import { fetchGooglePlayAccessToken, resolvePlayPlanSpec, validateGooglePlaySubscriptionV2, } from '../_googlePlay.js';
export default async function handler(req, res) {
    applyApiSecurityHeaders(res, req);
    if (applyCorsHeaders(req, res))
        return;
    if (req.method !== 'POST') {
        return res.status(405).json({ error: 'METHOD_NOT_ALLOWED' });
    }
    try {
        const ip = extractClientIp(req);
        const user = await verifyBearerUser(req);
        if (!(await checkRateLimit(`play_verify:${user.uid}:${ip}`, 20, 60_000))) {
            return res.status(429).json({ error: 'RATE_LIMITED' });
        }
        const purchaseToken = String(req.body?.purchaseToken || '').trim();
        const productId = String(req.body?.productId || '').trim();
        const requestedPlan = String(req.body?.plan || '').trim();
        const packageName = String(process.env.ANDROID_PACKAGE_NAME || 'com.aistudio.nawashef.krmxvp').trim();
        const orderId = String(req.body?.orderId || '').trim();
        if (!purchaseToken || purchaseToken.length < 16) {
            return res.status(400).json({ error: 'MISSING_PURCHASE_TOKEN' });
        }
        const spec = resolvePlayPlanSpec(productId, requestedPlan);
        if (!spec) {
            return res.status(400).json({ error: 'INVALID_PLAY_PRODUCT_OR_PLAN' });
        }
        const serviceAccountRaw = process.env.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON || process.env.FIREBASE_SERVICE_ACCOUNT_JSON || '';
        if (!serviceAccountRaw) {
            return res.status(503).json({
                error: 'GOOGLE_PLAY_API_NOT_CONFIGURED: Configure GOOGLE_PLAY_SERVICE_ACCOUNT_JSON in Google Cloud Secret Manager.',
            });
        }
        const accessToken = await fetchGooglePlayAccessToken(serviceAccountRaw);
        const apiUrl = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(packageName)}` +
            `/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`;
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), 15_000);
        let playPayload;
        let playOk = false;
        let playHttpStatus = 500;
        try {
            const resp = await fetch(apiUrl, {
                method: 'GET',
                headers: { Authorization: `Bearer ${accessToken}` },
                signal: controller.signal,
            });
            playHttpStatus = resp.status;
            playOk = resp.ok;
            playPayload = await resp.json();
        }
        finally {
            clearTimeout(timer);
        }
        if (!playOk) {
            await recordApiError({
                endpoint: '/api/play/verify',
                statusCode: 502,
                errorCode: `GOOGLE_PLAY_API_ERROR_${playHttpStatus}`,
                userId: user.uid,
            });
            return res.status(502).json({
                error: 'GOOGLE_PLAY_VERIFICATION_UNAVAILABLE',
            });
        }
        const check = validateGooglePlaySubscriptionV2({
            payload: playPayload,
            expectedPlan: spec.plan,
            expectedProductId: spec.productId,
        });
        if (!check.valid) {
            return res.status(402).json({
                error: check.reason,
                status: 'EXPIRED',
            });
        }
        const db = getFirestoreDb();
        const txHash = crypto.createHash('sha256').update(purchaseToken).digest('hex').slice(0, 24);
        const txDocId = `gplay_${txHash}`;
        const resolvedOrderRef = check.orderId || orderId || txDocId;
        const txDocRef = db.collection('paymentTransactions').doc(txDocId);
        await db.runTransaction(async (t) => {
            const now = new Date();
            const existingTx = await t.get(txDocRef);
            if (existingTx.exists) {
                const claimedOwner = existingTx.get('userId');
                if (claimedOwner && String(claimedOwner) !== user.uid) {
                    throw new Error('TOKEN_ALREADY_CLAIMED');
                }
            }
            const subRef = db.collection('subscriptions').doc(user.uid);
            const existingSub = await t.get(subRef);
            const expRaw = existingSub.exists ? existingSub.get('expiresAt') : null;
            const existingExp = expRaw && typeof expRaw.toDate === 'function' ? expRaw.toDate() : null;
            const expiresAt = check.expiresAt || computeNextExpiryDate(now, existingExp, spec.plan);
            t.set(txDocRef, {
                userId: user.uid,
                plan: spec.plan,
                amountJod: spec.amountJod,
                currency: 'JOD',
                status: 'PAID',
                provider: 'GOOGLE_PLAY',
                productId: spec.productId,
                paytabsTranRef: resolvedOrderRef,
                verifiedAt: now,
                createdAt: existingTx.exists && existingTx.get('createdAt') ? existingTx.get('createdAt') : now,
            }, { merge: true });
            t.set(subRef, {
                userId: user.uid,
                plan: spec.plan,
                status: 'ACTIVE',
                provider: 'GOOGLE_PLAY',
                productId: spec.productId,
                amountJod: spec.amountJod,
                transactionRef: resolvedOrderRef,
                autoRenewing: check.autoRenewing,
                startedAt: existingSub.exists && existingSub.get('startedAt') ? existingSub.get('startedAt') : now,
                expiresAt,
                updatedAt: now,
            });
            t.set(db.collection('users').doc(user.uid), {
                subscriptionStatus: 'ACTIVE',
                subscriptionPlan: spec.plan,
                updatedAt: now,
            }, { merge: true });
            t.set(db.collection('adminUserSummaries').doc(user.uid), {
                subscriptionStatus: 'ACTIVE',
                subscriptionPlan: spec.plan,
                updatedAt: now,
            }, { merge: true });
            t.set(db.collection('publicProfiles').doc(user.uid), {
                subscriptionTier: spec.plan,
                updatedAt: now,
            }, { merge: true });
        });
        return res.status(200).json({
            ok: true,
            status: 'ACTIVE',
            plan: spec.plan,
            orderId: resolvedOrderRef,
            expiresAt: check.expiresAt?.toISOString() || null,
        });
    }
    catch (err) {
        const msg = String(err?.message || '');
        if (msg === 'TOKEN_ALREADY_CLAIMED') {
            return res.status(409).json({ error: 'TOKEN_ALREADY_CLAIMED' });
        }
        const safe = sanitizePublicError(err, 'PLAY_VERIFICATION_FAILED');
        await recordApiError({
            endpoint: '/api/play/verify',
            statusCode: safe.status,
            errorCode: msg.slice(0, 140) || safe.code,
        });
        return res.status(safe.status).json({ error: safe.code });
    }
}
//# sourceMappingURL=verify.js.map