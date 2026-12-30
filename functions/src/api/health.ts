import type { ApiRequest, ApiResponse } from './_types.js';
import { applyApiSecurityHeaders, applyCorsHeaders } from './_firebaseAdmin.js';

/**
 * Non-sensitive readiness endpoint confirming Firebase Cloud Functions Gen 2 health
 * and whether required Secret Manager bindings are present (never exposes secret values).
 */
export default async function handler(req: ApiRequest, res: ApiResponse) {
  applyApiSecurityHeaders(res, req);
  if (applyCorsHeaders(req, res)) return;

  if (req.method !== 'GET') {
    return res.status(405).json({ error: 'METHOD_NOT_ALLOWED' });
  }

  const configured = {
    adminBootstrapSecret: Boolean((process.env.ADMIN_BOOTSTRAP_SECRET || '').trim().length >= 16),
    paytabsProfileId: Boolean((process.env.PAYTABS_PROFILE_ID || '').trim()),
    paytabsServerKey: Boolean((process.env.PAYTABS_SERVER_KEY || '').trim()),
    googlePlayServiceAccount: Boolean(
      (process.env.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON || process.env.FIREBASE_SERVICE_ACCOUNT_JSON || '').trim()
    ),
    aiGatewayApiKey: Boolean((process.env.AI_GATEWAY_API_KEY || '').trim()),
    upstashRedis: Boolean(
      (process.env.UPSTASH_REDIS_REST_URL || '').trim() && (process.env.UPSTASH_REDIS_REST_TOKEN || '').trim()
    ),
    appCheckEnforced: String(process.env.ENFORCE_APP_CHECK || '').trim().toLowerCase() === 'true',
  };

  return res.status(200).json({
    ok: true,
    platform: 'firebase-cloud-functions-gen2',
    databaseId: (process.env.FIRESTORE_DATABASE_ID || 'ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf').trim(),
    timestamp: new Date().toISOString(),
    configured,
  });
}
