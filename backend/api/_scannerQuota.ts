export const SCANNER_COOLDOWN_MS = 24 * 60 * 60 * 1000;

export interface ScannerQuotaCheckInput {
  lastUsedAtMs: number | null;
  nextAllowedAtMs: number | null;
  isPremium: boolean;
  isPromoActive?: boolean;
  promoExpiresAtMs?: number | null;
  nowMs?: number;
}

export interface ScannerQuotaStatus {
  allowed: boolean;
  isPremium: boolean;
  isPromoActive?: boolean;
  entitlementSource?: 'PAID' | 'PROMO' | 'FREE' | 'NONE';
  remainingSeconds: number;
  nextAllowedAtMs: number | null;
}

export function evaluateScannerQuotaState(input: ScannerQuotaCheckInput): ScannerQuotaStatus {
  const nowMs = input.nowMs ?? Date.now();
  if (input.isPremium) {
    return {
      allowed: true,
      isPremium: true,
      isPromoActive: false,
      entitlementSource: 'PAID',
      remainingSeconds: 0,
      nextAllowedAtMs: null,
    };
  }
  if (
    input.isPromoActive &&
    input.promoExpiresAtMs != null &&
    Number.isFinite(input.promoExpiresAtMs) &&
    input.promoExpiresAtMs > nowMs
  ) {
    return {
      allowed: true,
      isPremium: true,
      isPromoActive: true,
      entitlementSource: 'PROMO',
      remainingSeconds: 0,
      nextAllowedAtMs: null,
    };
  }
  const nextAt = input.nextAllowedAtMs;
  if (nextAt != null && Number.isFinite(nextAt) && nextAt > nowMs) {
    return {
      allowed: false,
      isPremium: false,
      isPromoActive: false,
      entitlementSource: 'NONE',
      remainingSeconds: Math.ceil((nextAt - nowMs) / 1000),
      nextAllowedAtMs: nextAt,
    };
  }
  return {
    allowed: true,
    isPremium: false,
    isPromoActive: false,
    entitlementSource: 'FREE',
    remainingSeconds: 0,
    nextAllowedAtMs: null,
  };
}

export function computeNextScannerAllowedAt(nowMs: number): number {
  return nowMs + SCANNER_COOLDOWN_MS;
}

export const SCANNER_REFUND_WINDOW_MS = 3 * 60 * 1000;
export const SCANNER_REFUND_COOLDOWN_MS = 60 * 60 * 1000;

export function canRefundScannerToken(params: {
  storedToken: string | null | undefined;
  requestedToken: string | null | undefined;
  alreadyRefunded: boolean;
  reservedAtMs?: number | null;
  lastRefundAtMs?: number | null;
  nowMs?: number;
}): boolean {
  const stored = String(params.storedToken || '').trim();
  const requested = String(params.requestedToken || '').trim();
  if (stored.length === 0 || requested.length === 0 || stored !== requested || params.alreadyRefunded) {
    return false;
  }
  const nowMs = params.nowMs ?? Date.now();
  if (
    params.reservedAtMs != null &&
    Number.isFinite(params.reservedAtMs) &&
    nowMs - params.reservedAtMs > SCANNER_REFUND_WINDOW_MS
  ) {
    return false;
  }
  if (
    params.lastRefundAtMs != null &&
    Number.isFinite(params.lastRefundAtMs) &&
    nowMs - params.lastRefundAtMs < SCANNER_REFUND_COOLDOWN_MS
  ) {
    return false;
  }
  return true;
}
