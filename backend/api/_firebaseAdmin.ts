import admin from 'firebase-admin';
import type { VercelRequest, VercelResponse } from '@vercel/node';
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

let initialized = false;

export function getFirebaseAdmin() {
  if (!initialized && !admin.apps.length) {
    const rawServiceAccount = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
    if (!rawServiceAccount) {
      throw new Error('FIREBASE_SERVICE_ACCOUNT_JSON is not configured');
    }
    const serviceAccount = JSON.parse(rawServiceAccount);
    admin.initializeApp({
      credential: admin.credential.cert(serviceAccount),
      storageBucket: process.env.FIREBASE_STORAGE_BUCKET || undefined,
    });
    initialized = true;
  }
  return admin;
}

export function getFirestoreDb() {
  const adm = getFirebaseAdmin();
  const dbId = process.env.FIRESTORE_DATABASE_ID;
  if (dbId && dbId !== '(default)') {
    // @ts-ignore firebase-admin supports databaseId parameter
    return adm.firestore(dbId);
  }
  return adm.firestore();
}

export async function verifyBearerUser(req: VercelRequest): Promise<admin.auth.DecodedIdToken> {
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

export function isTokenAdmin(decoded: admin.auth.DecodedIdToken): boolean {
  return isOperationalAdminClaims(decoded);
}

import {
  DEFAULT_SECURITY_HEADERS,
  resolveAllowedCorsOrigin as resolveAllowedCorsOriginPure,
  sanitizePublicError,
} from './_security.js';

export { DEFAULT_SECURITY_HEADERS, sanitizePublicError };

export function resolveAllowedCorsOrigin(
  requestOrigin: string | undefined,
  allowedOriginsEnv: string | undefined = process.env.ALLOWED_CORS_ORIGINS
): string | null {
  return resolveAllowedCorsOriginPure(requestOrigin, allowedOriginsEnv);
}

export function applyCorsHeaders(req: VercelRequest, res: VercelResponse): boolean {
  const originHeader = typeof req.headers.origin === 'string' ? req.headers.origin : undefined;
  const matchedOrigin = resolveAllowedCorsOrigin(originHeader);
  if (matchedOrigin) {
    res.setHeader('Access-Control-Allow-Origin', matchedOrigin);
    res.setHeader('Vary', 'Origin');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Authorization, Content-Type');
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

export function applyApiSecurityHeaders(res: VercelResponse, req?: VercelRequest): void {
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

export function extractClientIp(req: VercelRequest): string {
  const fwd = req.headers['x-forwarded-for'];
  if (typeof fwd === 'string' && fwd.length > 0) {
    return fwd.split(',')[0].trim();
  }
  return req.socket?.remoteAddress || 'unknown';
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
      source: 'BACKEND',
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
      source: 'BACKEND',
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
      createdAt: adm.firestore.FieldValue.serverTimestamp(),
    });
  } catch {
    // Non-blocking event telemetry
  }
}
