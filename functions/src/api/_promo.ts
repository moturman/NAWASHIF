import crypto from 'node:crypto';

export const DEFAULT_PROMO_DURATION_DAYS = 60;
export const PROMO_DAY_MS = 24 * 60 * 60 * 1000;
export const PROMO_CODE_MIN_LEN = 4;
export const PROMO_CODE_MAX_LEN = 32;

export const PROMO_SUCCESS_MESSAGE_EN =
  'Congratulations! Your NAWASHEF Premium Scanner access has been activated for 60 days. Enjoy your experience!';
export const PROMO_SUCCESS_MESSAGE_AR =
  'تهانينا! تم تفعيل صلاحية ماسح نواشف بريميوم لمدة 60 يوماً. استمتع بتجربتك!';

export type PromoEntitlementSource = 'PAID' | 'PROMO' | 'FREE' | 'NONE';

export type PromoValidationErrorCode =
  | 'INVALID_FORMAT'
  | 'CODE_NOT_FOUND'
  | 'CODE_DISABLED'
  | 'CODE_NOT_STARTED'
  | 'CODE_EXPIRED'
  | 'CODE_MAX_REDEMPTIONS'
  | 'ALREADY_REDEEMED'
  | 'ALREADY_REDEEMED_CAMPAIGN';

export interface PromoCodeRecord {
  code: string;
  campaignId: string;
  campaignName: string;
  active: boolean;
  durationDays: number;
  maxRedemptions: number; // 0 = unlimited
  currentRedemptions: number;
  startsAtMs: number | null;
  expiresAtMs: number | null;
  singlePerUser: boolean;
}

export interface PromoValidationResult {
  valid: boolean;
  errorCode: PromoValidationErrorCode | null;
  normalizedCode: string;
}

export interface EntitlementResolutionInput {
  paidActive: boolean;
  paidExpiresAtMs?: number | null;
  promoActive: boolean;
  promoExpiresAtMs?: number | null;
  promoCode?: string | null;
  freeLastUsedAtMs: number | null;
  freeNextAllowedAtMs: number | null;
  nowMs?: number;
}

export interface EntitlementResolution {
  source: PromoEntitlementSource;
  allowed: boolean;
  isPremium: boolean;
  isPromoActive: boolean;
  remainingFreeScans: number;
  remainingSeconds: number;
  nextAllowedAtMs: number | null;
  promoExpiresAtMs: number | null;
  promoRemainingDays: number;
  promoCode: string | null;
}

export function normalizePromoCode(raw: unknown): string {
  return String(raw ?? '')
    .trim()
    .toUpperCase()
    .replace(/\s+/g, '');
}

export function isValidPromoCodeFormat(code: string): boolean {
  const normalized = normalizePromoCode(code);
  if (normalized.length < PROMO_CODE_MIN_LEN || normalized.length > PROMO_CODE_MAX_LEN) {
    return false;
  }
  return /^[A-Z0-9_-]+$/.test(normalized);
}

export function formatPromoSuccessMessage(durationDays: number, lang: 'ar' | 'en' = 'en'): string {
  const safeDays = Math.max(1, Math.min(3650, Math.round(durationDays)));
  if (safeDays === 60) {
    return lang === 'ar' ? PROMO_SUCCESS_MESSAGE_AR : PROMO_SUCCESS_MESSAGE_EN;
  }
  return lang === 'ar'
    ? `تهانينا! تم تفعيل صلاحية ماسح نواشف بريميوم لمدة ${safeDays} يوماً. استمتع بتجربتك!`
    : `Congratulations! Your NAWASHEF Premium Scanner access has been activated for ${safeDays} days. Enjoy your experience!`;
}

export function computePromoExpiryMs(params: {
  nowMs: number;
  durationDays: number;
  existingPromoExpiresAtMs?: number | null;
}): number {
  const safeDays = Math.max(1, Math.min(3650, Math.round(params.durationDays || DEFAULT_PROMO_DURATION_DAYS)));
  const existing = params.existingPromoExpiresAtMs;
  const baseMs =
    existing != null && Number.isFinite(existing) && existing > params.nowMs
      ? existing
      : params.nowMs;
  return baseMs + safeDays * PROMO_DAY_MS;
}

export function computeRemainingDays(expiresAtMs: number | null | undefined, nowMs: number): number {
  if (expiresAtMs == null || !Number.isFinite(expiresAtMs) || expiresAtMs <= nowMs) {
    return 0;
  }
  return Math.max(1, Math.ceil((expiresAtMs - nowMs) / PROMO_DAY_MS));
}

export function isPromoEntitlementActiveAt(
  status: string | null | undefined,
  expiresAtMs: number | null | undefined,
  nowMs: number
): boolean {
  const cleanStatus = String(status || '').trim().toUpperCase();
  if (cleanStatus !== 'ACTIVE') return false;
  return expiresAtMs != null && Number.isFinite(expiresAtMs) && expiresAtMs > nowMs;
}

export function validatePromoRedemption(params: {
  rawCode: string;
  record: PromoCodeRecord | null;
  alreadyRedeemedByUser: boolean;
  alreadyRedeemedCampaignByUser?: boolean;
  nowMs?: number;
}): PromoValidationResult {
  const nowMs = params.nowMs ?? Date.now();
  const normalizedCode = normalizePromoCode(params.rawCode);

  if (!isValidPromoCodeFormat(normalizedCode)) {
    return { valid: false, errorCode: 'INVALID_FORMAT', normalizedCode };
  }
  const record = params.record;
  if (!record) {
    return { valid: false, errorCode: 'CODE_NOT_FOUND', normalizedCode };
  }
  if (!record.active) {
    return { valid: false, errorCode: 'CODE_DISABLED', normalizedCode };
  }
  if (record.startsAtMs != null && Number.isFinite(record.startsAtMs) && nowMs < record.startsAtMs) {
    return { valid: false, errorCode: 'CODE_NOT_STARTED', normalizedCode };
  }
  if (record.expiresAtMs != null && Number.isFinite(record.expiresAtMs) && nowMs >= record.expiresAtMs) {
    return { valid: false, errorCode: 'CODE_EXPIRED', normalizedCode };
  }
  if (record.maxRedemptions > 0 && record.currentRedemptions >= record.maxRedemptions) {
    return { valid: false, errorCode: 'CODE_MAX_REDEMPTIONS', normalizedCode };
  }
  if (params.alreadyRedeemedByUser) {
    return { valid: false, errorCode: 'ALREADY_REDEEMED', normalizedCode };
  }
  if (record.singlePerUser && params.alreadyRedeemedCampaignByUser) {
    return { valid: false, errorCode: 'ALREADY_REDEEMED_CAMPAIGN', normalizedCode };
  }
  return { valid: true, errorCode: null, normalizedCode };
}

/**
 * Strict entitlement priority order:
 * 1. Active paid subscription
 * 2. Active promotional entitlement
 * 3. Daily free scanner allowance (1 per 24h)
 * 4. Otherwise blocked (subscription required)
 */
export function resolveScannerEntitlement(input: EntitlementResolutionInput): EntitlementResolution {
  const nowMs = input.nowMs ?? Date.now();
  const paidStillActive =
    input.paidActive &&
    (input.paidExpiresAtMs == null || !Number.isFinite(input.paidExpiresAtMs) || input.paidExpiresAtMs > nowMs);

  if (paidStillActive) {
    return {
      source: 'PAID',
      allowed: true,
      isPremium: true,
      isPromoActive: false,
      remainingFreeScans: 999999,
      remainingSeconds: 0,
      nextAllowedAtMs: null,
      promoExpiresAtMs: input.promoExpiresAtMs ?? null,
      promoRemainingDays: input.promoActive ? computeRemainingDays(input.promoExpiresAtMs, nowMs) : 0,
      promoCode: input.promoCode ?? null,
    };
  }

  const promoStillActive =
    input.promoActive &&
    input.promoExpiresAtMs != null &&
    Number.isFinite(input.promoExpiresAtMs) &&
    input.promoExpiresAtMs > nowMs;

  if (promoStillActive) {
    return {
      source: 'PROMO',
      allowed: true,
      isPremium: true,
      isPromoActive: true,
      remainingFreeScans: 999999,
      remainingSeconds: 0,
      nextAllowedAtMs: null,
      promoExpiresAtMs: input.promoExpiresAtMs!,
      promoRemainingDays: computeRemainingDays(input.promoExpiresAtMs, nowMs),
      promoCode: input.promoCode ?? null,
    };
  }

  const nextAt = input.freeNextAllowedAtMs;
  if (nextAt != null && Number.isFinite(nextAt) && nextAt > nowMs) {
    return {
      source: 'NONE',
      allowed: false,
      isPremium: false,
      isPromoActive: false,
      remainingFreeScans: 0,
      remainingSeconds: Math.ceil((nextAt - nowMs) / 1000),
      nextAllowedAtMs: nextAt,
      promoExpiresAtMs: null,
      promoRemainingDays: 0,
      promoCode: null,
    };
  }

  return {
    source: 'FREE',
    allowed: true,
    isPremium: false,
    isPromoActive: false,
    remainingFreeScans: 1,
    remainingSeconds: 0,
    nextAllowedAtMs: null,
    promoExpiresAtMs: null,
    promoRemainingDays: 0,
    promoCode: null,
  };
}

export function generateBatchPromoCodes(params: {
  prefix: string;
  count: number;
  existingCodes?: Set<string>;
}): string[] {
  const cleanPrefix = normalizePromoCode(params.prefix).replace(/[^A-Z0-9]/g, '').slice(0, 12) || 'NW';
  const count = Math.max(1, Math.min(200, Math.round(params.count)));
  const existing = params.existingCodes ?? new Set<string>();
  const out: string[] = [];
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

  let attempts = 0;
  while (out.length < count && attempts < count * 20) {
    attempts++;
    const bytes = crypto.randomBytes(6);
    let suffix = '';
    for (let i = 0; i < 6; i++) {
      suffix += alphabet[bytes[i] % alphabet.length];
    }
    const candidate = `${cleanPrefix}-${suffix}`;
    if (!existing.has(candidate) && !out.includes(candidate)) {
      out.push(candidate);
    }
  }
  return out;
}

export function escapeCsvCell(value: unknown): string {
  let str = String(value ?? '');
  // Neutralize spreadsheet formula injection
  if (/^[=+\-@\t\r]/.test(str)) {
    str = `'${str}`;
  }
  if (/[",\n\r]/.test(str)) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

export function buildPromoRedemptionsCsv(
  rows: Array<{
    code: string;
    campaignId: string;
    userId: string;
    userEmail: string;
    redeemedAtIso: string;
    expiresAtIso: string;
    durationDays: number;
    status: string;
  }>
): string {
  const header = [
    'code',
    'campaignId',
    'userId',
    'userEmail',
    'redeemedAtIso',
    'expiresAtIso',
    'durationDays',
    'status',
  ].join(',');
  const lines = rows.map((r) =>
    [
      escapeCsvCell(r.code),
      escapeCsvCell(r.campaignId),
      escapeCsvCell(r.userId),
      escapeCsvCell(r.userEmail),
      escapeCsvCell(r.redeemedAtIso),
      escapeCsvCell(r.expiresAtIso),
      escapeCsvCell(r.durationDays),
      escapeCsvCell(r.status),
    ].join(',')
  );
  return [header, ...lines].join('\n');
}
