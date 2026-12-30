import admin from 'firebase-admin';
import { getFirestore } from 'firebase-admin/firestore';
import type { ApiRequest, ApiResponse } from './_types.js';
import {
  type AdminRole,
  SUPER_ADMIN_EMAIL,
  hasAnyAdminCenterRole,
  isAnalystClaims,
  isModeratorClaims,
  isOperationalAdminClaims,
  isSuperAdminClaims,
  normalizeAdminRole,
} from './_adminRbac.js';

export {
  type AdminRole,
  SUPER_ADMIN_EMAIL,
  hasAnyAdminCenterRole,
  isAnalystClaims,
  isModeratorClaims,
  isOperationalAdminClaims,
  isSuperAdminClaims,
  normalizeAdminRole,
};

import { enforceDistributedRateLimit } from './_rateLimit.js';
import {
  DEFAULT_SECURITY_HEADERS,
  resolveAllowedCorsOrigin as resolveAllowedCorsOriginPure,
  sanitizePublicError,
} from './_security.js';

export { DEFAULT_SECURITY_HEADERS, sanitizePublicError };

const DEFAULT_DATABASE_ID = 'ai-studio-android-nawashef-c05866b9-8b45-42db-8c0e-4e908912b7cf';
const DEFAULT_STORAGE_BUCKET = 'gen-lang-client-0571508182.firebasestorage.app';

let initialized = false;

export function getFirebaseAdmin() {
  if (!initialized && !admin.apps.length) {
    const storageBucket = (process.env.FIREBASE_STORAGE_BUCKET || DEFAULT_STORAGE_BUCKET).trim() || undefined;
    const rawServiceAccount = (process.env.FIREBASE_SERVICE_ACCOUNT_JSON || '').trim();
    if (rawServiceAccount) {
      const serviceAccount = JSON.parse(rawServiceAccount);
      admin.initializeApp({
        credential: admin.credential.cert(serviceAccount),
        storageBucket,
      });
    } else {
      // Uses Application Default Credentials (ADC) natively inside Firebase Cloud Functions Gen 2.
      admin.initializeApp({ storageBucket });
    }
    initialized = true;
  }
  return admin;
}

export function getFirestoreDb() {
  const adm = getFirebaseAdmin();
  const app = adm.app();
  const dbId = (process.env.FIRESTORE_DATABASE_ID || DEFAULT_DATABASE_ID).trim();
  if (dbId && dbId !== '(default)') {
    return getFirestore(app, dbId);
  }
  return getFirestore(app);
}

export async function verifyBearerUser(req: ApiRequest): Promise<admin.auth.DecodedIdToken> {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    throw new Error('UNAUTHORIZED: Missing Bearer token');
  }
  const idToken = authHeader.slice(7).trim();
  if (!idToken) {
    throw new Error('UNAUTHORIZED: Empty token');
  }
  const adm = getFirebaseAdmin();
  return adm.auth().verifyIdToken(idToken, true);
}

/**
 * Verifies Firebase App Check tokens sent via `X-Firebase-AppCheck`.
 * When `ENFORCE_APP_CHECK === 'true'`, missing/invalid tokens fail closed with 401.
 * During staged rollout (default `'false'`), invalid tokens are logged while letting
 * valid existing clients continue uninterrupted.
 */
export async function verifyAppCheckIfRequired(
  req: ApiRequest
): Promise<{ ok: boolean; status?: number; code?: string; verified: boolean }> {
  const enforce = String(process.env.ENFORCE_APP_CHECK || '').trim().toLowerCase() === 'true';
  const rawHeader = req.headers['x-firebase-appcheck'];
  const token = (Array.isArray(rawHeader) ? rawHeader[0] : rawHeader || '').trim();

  if (!token) {
    if (enforce) {
      return { ok: false, status: 401, code: 'APP_CHECK_REQUIRED', verified: false };
    }
    return { ok: true, verified: false };
  }

  try {
    const adm = getFirebaseAdmin();
    await adm.appCheck().verifyToken(token);
    return { ok: true, verified: true };
  } catch {
    if (enforce) {
      return { ok: false, status: 401, code: 'APP_CHECK_INVALID', verified: false };
    }
    return { ok: true, verified: false };
  }
}

export function isTokenAdmin(decoded: admin.auth.DecodedIdToken): boolean {
  return isOperationalAdminClaims(decoded);
}

export function resolveAllowedCorsOrigin(
  requestOrigin: string | undefined,
  allowedOriginsEnv: string | undefined = process.env.ALLOWED_CORS_ORIGINS
): string | null {
  return resolveAllowedCorsOriginPure(requestOrigin, allowedOriginsEnv);
}

export function applyCorsHeaders(req: ApiRequest, res: ApiResponse): boolean {
  const originHeader = typeof req.headers.origin === 'string' ? req.headers.origin : undefined;
  const matchedOrigin = resolveAllowedCorsOrigin(originHeader);
  if (matchedOrigin) {
    res.setHeader('Access-Control-Allow-Origin', matchedOrigin);
    res.setHeader('Vary', 'Origin');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Authorization, Content-Type, X-Firebase-AppCheck, X-Admin-Bootstrap-Secret');
    res.setHeader('Access-Control-Max-Age', '600');
  }
  if (req.method === 'OPTIONS') {
    if (originHeader && !matchedOrigin) {
      res.status(403).json({ error: 'CORS_ORIGIN_FORBIDDEN' });
    } else {
      res.status(204).end();
    }
    return true;
  }
  return false;
}

export function applyApiSecurityHeaders(res: ApiResponse, req?: ApiRequest): void {
  for (const [header, value] of DEFAULT_SECURITY_HEADERS) {
    res.setHeader(header, value);
  }
  if (req) {
    const originHeader = typeof req.headers.origin === 'string' ? req.headers.origin : undefined;
    const matchedOrigin = resolveAllowedCorsOrigin(originHeader);
    if (matchedOrigin) {
      res.setHeader('Access-Control-Allow-Origin', matchedOrigin);
      res.setHeader('Vary', 'Origin');
    }
  }
}

export async function checkRateLimit(
  key: string,
  maxRequests: number,
  windowMs: number
): Promise<boolean> {
  const db = getFirestoreDb();
  const res = await enforceDistributedRateLimit({ db, key, maxRequests, windowMs });
  return res.allowed;
}

export function extractClientIp(req: ApiRequest): string {
  const fwd = req.headers['x-forwarded-for'];
  if (typeof fwd === 'string' && fwd.length > 0) {
    return fwd.split(',')[0].trim();
  }
  return req.ip || req.socket?.remoteAddress || 'unknown';
}

export async function recordAiUsageTelemetry(params: {
  userId: string;
  feature: string;
  model: string;
  estimatedTokens: number;
  latencyMs: number;
  success: boolean;
  isPremium: boolean;
  errorMessage?: string;
}): Promise<void> {
  try {
    const adm = getFirebaseAdmin();
    const db = getFirestoreDb();
    await db.collection('aiUsageLogs').add({
      userId: params.userId,
      feature: params.feature.slice(0, 48),
      model: params.model.slice(0, 80),
      estimatedTokens: Math.max(0, Math.round(params.estimatedTokens)),
      estimatedCostUsd: Number(((Math.max(0, params.estimatedTokens) / 1000) * 0.0004).toFixed(6)),
      latencyMs: Math.max(0, Math.round(params.latencyMs)),
      success: Boolean(params.success),
      isPremium: Boolean(params.isPremium),
      errorCode: params.errorMessage ? String(params.errorMessage).slice(0, 140) : '',
      source: 'FIREBASE_FUNCTIONS',
      createdAt: adm.firestore.FieldValue.serverTimestamp(),
    });
  } catch {
    // Telemetry failures must never fail user-facing requests
  }
}

export async function recordApiError(params: {
  endpoint: string;
  statusCode: number;
  errorCode: string;
  userId?: string;
}): Promise<void> {
  try {
    const adm = getFirebaseAdmin();
    const db = getFirestoreDb();
    await db.collection('apiErrorLogs').add({
      endpoint: params.endpoint.slice(0, 120),
      statusCode: params.statusCode,
      errorCode: String(params.errorCode || 'UNKNOWN_ERROR').slice(0, 160),
      userId: params.userId || 'anonymous',
      source: 'FIREBASE_FUNCTIONS',
      createdAt: adm.firestore.FieldValue.serverTimestamp(),
    });
  } catch {
    // Non-blocking error telemetry
  }
}

export async function recordSystemEvent(params: {
  eventType: string;
  severity: 'INFO' | 'WARN' | 'ERROR';
  message: string;
  actorId?: string;
}): Promise<void> {
  try {
    const adm = getFirebaseAdmin();
    const db = getFirestoreDb();
    await db.collection('systemEvents').add({
      eventType: params.eventType.slice(0, 64),
      severity: params.severity,
      message: params.message.slice(0, 400),
      actorId: params.actorId || 'system',
      source: 'FIREBASE_FUNCTIONS',
      createdAt: adm.firestore.FieldValue.serverTimestamp(),
    });
  } catch {
    // Non-blocking event telemetry
  }
}
