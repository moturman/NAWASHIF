import { onRequest } from 'firebase-functions/v2/https';
import { defineSecret } from 'firebase-functions/params';
import type { ApiHandler, ApiRequest, ApiResponse } from './api/_types.js';
import { applyApiSecurityHeaders, verifyAppCheckIfRequired } from './api/_firebaseAdmin.js';

import healthHandler from './api/health.js';
import paytabsCreateHandler from './api/paytabs/create.js';
import paytabsCallbackHandler from './api/paytabs/callback.js';
import paytabsVerifyHandler from './api/paytabs/verify.js';
import playVerifyHandler from './api/play/verify.js';
import uploadHandler from './api/upload.js';
import shifoHandler from './api/shifo.js';
import scannerQuotaHandler from './api/scanner/quota.js';
import adminSetClaimHandler from './api/admin/set-claim.js';
import adminOverviewHandler from './api/admin/overview.js';
import adminActionsHandler from './api/admin/actions.js';
import adminPromosHandler from './api/admin/promos.js';
import promoRedeemHandler from './api/promo/redeem.js';
import accountDeleteHandler from './api/account/delete.js';

// Google Cloud Secret Manager bindings (never stored in code or client APKs).
const ADMIN_BOOTSTRAP_SECRET = defineSecret('ADMIN_BOOTSTRAP_SECRET');
const PAYTABS_PROFILE_ID = defineSecret('PAYTABS_PROFILE_ID');
const PAYTABS_SERVER_KEY = defineSecret('PAYTABS_SERVER_KEY');
const GOOGLE_PLAY_SERVICE_ACCOUNT_JSON = defineSecret('GOOGLE_PLAY_SERVICE_ACCOUNT_JSON');
const AI_GATEWAY_API_KEY = defineSecret('AI_GATEWAY_API_KEY');
const UPSTASH_REDIS_REST_TOKEN = defineSecret('UPSTASH_REDIS_REST_TOKEN');

export const ROUTE_TABLE: Readonly<Record<string, ApiHandler>> = {
  '/api/health': healthHandler,
  '/api/paytabs/create': paytabsCreateHandler,
  '/api/paytabs/callback': paytabsCallbackHandler,
  '/api/paytabs/verify': paytabsVerifyHandler,
  '/api/play/verify': playVerifyHandler,
  '/api/upload': uploadHandler,
  '/api/shifo': shifoHandler,
  '/api/scanner/quota': scannerQuotaHandler,
  '/api/admin/set-claim': adminSetClaimHandler,
  '/api/admin/overview': adminOverviewHandler,
  '/api/admin/actions': adminActionsHandler,
  '/api/admin/promos': adminPromosHandler,
  '/api/promo/redeem': promoRedeemHandler,
  '/api/account/delete': accountDeleteHandler,
};

// Server-to-server webhooks and public health probe do not carry client App Check tokens.
const APP_CHECK_EXEMPT_ROUTES: ReadonlySet<string> = new Set([
  '/api/health',
  '/api/paytabs/callback',
]);

export function normalizeApiPath(rawUrlOrPath: string | undefined): string {
  const withoutQuery = String(rawUrlOrPath || '/').split('?')[0] || '/';
  const collapsed = withoutQuery.replace(/\/+/g, '/');
  const trimmed = collapsed.length > 1 ? collapsed.replace(/\/$/, '') : collapsed;
  return trimmed.startsWith('/api/') || trimmed === '/api' ? trimmed : `/api${trimmed.startsWith('/') ? '' : '/'}${trimmed}`;
}

export async function dispatchApiRequest(req: ApiRequest, res: ApiResponse): Promise<void> {
  const routePath = normalizeApiPath(req.path || req.originalUrl || req.url);
  const handler = ROUTE_TABLE[routePath];
  if (!handler) {
    applyApiSecurityHeaders(res, req);
    res.status(404).json({ error: 'ENDPOINT_NOT_FOUND', path: routePath });
    return;
  }

  if (req.method !== 'OPTIONS' && !APP_CHECK_EXEMPT_ROUTES.has(routePath)) {
    const appCheck = await verifyAppCheckIfRequired(req);
    if (!appCheck.ok) {
      applyApiSecurityHeaders(res, req);
      res.status(appCheck.status || 401).json({ error: appCheck.code || 'APP_CHECK_REQUIRED' });
      return;
    }
  }

  await handler(req, res);
}

export const api = onRequest(
  {
    region: 'us-central1',
    memory: '512MiB',
    timeoutSeconds: 60,
    maxInstances: 20,
    invoker: 'public',
    cors: false, // Strict origin allowlist enforced in _firebaseAdmin.ts
    secrets: [
      ADMIN_BOOTSTRAP_SECRET,
      PAYTABS_PROFILE_ID,
      PAYTABS_SERVER_KEY,
      GOOGLE_PLAY_SERVICE_ACCOUNT_JSON,
      AI_GATEWAY_API_KEY,
      UPSTASH_REDIS_REST_TOKEN,
    ],
  },
  async (req, res) => {
    await dispatchApiRequest(req as unknown as ApiRequest, res as unknown as ApiResponse);
  }
);
