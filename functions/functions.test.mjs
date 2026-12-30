import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import {
  computePayTabsHmac,
  readRawRequestBody,
  verifyPayTabsRawSignature,
  validatePayTabsQueryResult,
} from './src/api/_paytabs.ts';
import {
  SUPER_ADMIN_EMAIL,
  buildCustomClaimsForRole,
  canCallerAssignRole,
  isAllowedBootstrapOwner,
  normalizeAdminRole,
} from './src/api/_adminRbac.ts';
import { resolveShifoDialect } from './src/api/_security.ts';
import { validateAndSanitizeImage } from './src/api/_imageSanitizer.ts';
import { resolvePlayPlanSpec, validateGooglePlaySubscriptionV2 } from './src/api/_googlePlay.ts';
import { evaluateRateLimitWindow } from './src/api/_rateLimit.ts';

const SRC_DIR = new URL('./src/', import.meta.url);

function walkTsFiles(dirUrl) {
  const results = [];
  for (const entry of fs.readdirSync(dirUrl, { withFileTypes: true })) {
    const child = new URL(`${entry.name}${entry.isDirectory() ? '/' : ''}`, dirUrl);
    if (entry.isDirectory()) {
      results.push(...walkTsFiles(child));
    } else if (entry.name.endsWith('.ts')) {
      results.push(child);
    }
  }
  return results;
}

test('Firebase Cloud Functions Gen 2 has zero @vercel/node imports and binds all Secret Manager secrets', () => {
  const pkg = JSON.parse(fs.readFileSync(new URL('./package.json', import.meta.url), 'utf8'));
  assert.equal(Boolean(pkg.dependencies?.['@vercel/node'] || pkg.devDependencies?.['@vercel/node']), false);
  assert.ok(pkg.dependencies?.['firebase-functions']);
  assert.ok(pkg.dependencies?.['firebase-admin']);

  const files = walkTsFiles(SRC_DIR);
  assert.ok(files.length >= 25, `Expected >=25 migrated TS files, found ${files.length}`);
  for (const fileUrl of files) {
    const src = fs.readFileSync(fileUrl, 'utf8');
    assert.equal(src.includes('@vercel/node'), false, `Unexpected @vercel/node import in ${fileUrl.pathname}`);
    assert.equal(src.includes('VercelRequest'), false, `Unexpected VercelRequest in ${fileUrl.pathname}`);
    assert.equal(src.includes('VercelResponse'), false, `Unexpected VercelResponse in ${fileUrl.pathname}`);
  }

  const indexSrc = fs.readFileSync(new URL('./src/index.ts', import.meta.url), 'utf8');
  const requiredSecrets = [
    'ADMIN_BOOTSTRAP_SECRET',
    'PAYTABS_PROFILE_ID',
    'PAYTABS_SERVER_KEY',
    'GOOGLE_PLAY_SERVICE_ACCOUNT_JSON',
    'AI_GATEWAY_API_KEY',
    'UPSTASH_REDIS_REST_TOKEN',
  ];
  for (const s of requiredSecrets) {
    assert.ok(indexSrc.includes(`defineSecret('${s}')`), `Missing Secret Manager declaration for ${s}`);
  }

  const requiredRoutes = [
    '/api/health',
    '/api/paytabs/create',
    '/api/paytabs/callback',
    '/api/paytabs/verify',
    '/api/play/verify',
    '/api/upload',
    '/api/shifo',
    '/api/scanner/quota',
    '/api/admin/set-claim',
    '/api/admin/overview',
    '/api/admin/actions',
    '/api/admin/promos',
    '/api/promo/redeem',
    '/api/account/delete',
  ];
  for (const route of requiredRoutes) {
    assert.ok(indexSrc.includes(`'${route}':`), `Missing route mapping for ${route}`);
  }
});

test('firebase.json configures Cloud Functions Gen 2, Hosting /api/** rewrite, named Firestore DB, and Storage rules', () => {
  const fb = JSON.parse(fs.readFileSync(new URL('../firebase.json', import.meta.url), 'utf8'));
  assert.equal(fb.firestore?.[0]?.database, 'ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf');
  assert.equal(fb.storage?.rules, 'storage.rules');
  assert.equal(fb.functions?.[0]?.source, 'functions');
  assert.equal(fb.functions?.[0]?.runtime, 'nodejs22');
  const apiRewrite = fb.hosting?.rewrites?.find((r) => r.source === '/api/**');
  assert.ok(apiRewrite, 'Hosting /api/** rewrite missing');
  assert.equal(apiRewrite.function?.functionId, 'api');
});

test('Cloud Functions Gen 2 prioritizes req.rawBody for exact PayTabs HMAC-SHA256 verification', async () => {
  const exactRaw = Buffer.from('{"tran_ref":"TST123","cart_id":"nw_1","cart_amount":1.50}', 'utf8');
  const serverKey = 'unit-test-paytabs-server-key-not-real';
  const validSig = computePayTabsHmac(exactRaw, serverKey);

  // Express/Functions Gen 2 pre-parses req.body (different whitespace), while req.rawBody keeps exact bytes.
  const req = {
    headers: { signature: validSig },
    query: {},
    body: { cart_amount: 1.5, tran_ref: 'TST123', cart_id: 'nw_1' },
    rawBody: exactRaw,
  };
  const bytes = await readRawRequestBody(req);
  assert.ok(bytes.equals(exactRaw));
  assert.equal(verifyPayTabsRawSignature(bytes, validSig, serverKey), true);
  assert.equal(verifyPayTabsRawSignature(JSON.stringify(req.body), validSig, serverKey), false);

  const check = validatePayTabsQueryResult({
    expectedTranRef: 'TST123',
    expectedCartId: 'nw_1',
    expectedAmountJod: 1.5,
    verifiedPayload: {
      tran_ref: 'TST123',
      cart_id: 'nw_1',
      cart_currency: 'JOD',
      cart_amount: 1.5,
      payment_result: { response_status: 'A' },
    },
  });
  assert.equal(check.valid, true);
});

test('Migrated callback handler keeps PayTabs Hold (H) / Pending (P) payments unsettled', () => {
  const cbSrc = fs.readFileSync(new URL('./src/api/paytabs/callback.ts', import.meta.url), 'utf8');
  assert.ok(cbSrc.includes("responseCode === 'H' || responseCode === 'P'"));
  assert.ok(cbSrc.includes("status: 'PENDING'"));
  const verifySrc = fs.readFileSync(new URL('./src/api/paytabs/verify.ts', import.meta.url), 'utf8');
  assert.ok(verifySrc.includes('SUBSCRIPTION_ACTIVATED'));
});

test('Migrated Firebase Functions preserve SUPER_ADMIN ownership, RBAC hierarchy, and named Firestore DB', () => {
  assert.equal(SUPER_ADMIN_EMAIL, 'mohammad1212445@gmail.com');
  assert.equal(isAllowedBootstrapOwner('mohammad1212445@gmail.com', true, ''), true);
  assert.equal(isAllowedBootstrapOwner('mohammad1212445@gmail.com', false, ''), false);
  assert.equal(isAllowedBootstrapOwner('attacker@gmail.com', true, ''), false);

  const adminClaims = buildCustomClaimsForRole({}, 'ADMIN');
  assert.equal(normalizeAdminRole(adminClaims), 'ADMIN');
  assert.equal(
    canCallerAssignRole({
      callerRole: 'ADMIN',
      callerIsVerifiedSuperAdmin: false,
      targetEmail: 'mohammad1212445@gmail.com',
      desiredRole: 'MEMBER',
      targetCurrentRole: 'SUPER_ADMIN',
    }).allowed,
    false
  );

  const fbAdminSrc = fs.readFileSync(new URL('./src/api/_firebaseAdmin.ts', import.meta.url), 'utf8');
  assert.ok(fbAdminSrc.includes('getFirestore(app, dbId)'));
  assert.ok(fbAdminSrc.includes('ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf'));
  assert.ok(fbAdminSrc.includes('verifyAppCheckIfRequired'));
  assert.ok(fbAdminSrc.includes('adm.appCheck().verifyToken(token)'));
});

test('Migrated Play Billing, Shifo dialects, rate limiter, and image sanitizer function identically', () => {
  const spec = resolvePlayPlanSpec('nawashef_pro_monthly', 'MONTHLY');
  assert.ok(spec);
  assert.equal(spec.plan, 'MONTHLY');

  const futureExpiry = new Date(Date.now() + 86_400_000).toISOString();
  const playCheck = validateGooglePlaySubscriptionV2({
    payload: {
      subscriptionState: 'SUBSCRIPTION_STATE_ACTIVE',
      latestOrderId: 'GPA.1234-5678',
      lineItems: [
        {
          productId: spec.productId,
          expiryTime: futureExpiry,
          autoRenewingPlan: { autoRenewEnabled: true },
        },
      ],
    },
    expectedPlan: spec.plan,
    expectedProductId: spec.productId,
  });
  assert.equal(playCheck.valid, true);

  assert.equal(resolveShifoDialect('JO', 'ar').family, 'LEVANTINE');
  assert.equal(resolveShifoDialect('SA', 'ar').family, 'GULF');
  assert.equal(resolveShifoDialect('EG', 'ar').family, 'EGYPTIAN');
  assert.equal(resolveShifoDialect('MA', 'ar').family, 'MAGHREBI');
  assert.equal(resolveShifoDialect('US', 'en').family, 'ENGLISH');

  const rl = evaluateRateLimitWindow({
    currentCount: 2,
    resetAtMs: 1_000_000 + 60_000,
    nowMs: 1_000_000,
    maxRequests: 2,
    windowMs: 60_000,
  });
  assert.equal(rl.allowed, false);

  assert.throws(() => validateAndSanitizeImage(Buffer.from('not-an-image'), 'image/png'));
});
