export const SUPER_ADMIN_EMAIL = 'mohammad1212445@gmail.com';
export const VALID_ADMIN_ROLES = [
    'SUPER_ADMIN',
    'ADMIN',
    'MODERATOR',
    'ANALYST',
    'MEMBER',
];
export function normalizeAdminRole(claims) {
    if (!claims)
        return 'MEMBER';
    const rawAdminRole = typeof claims.adminRole === 'string' ? claims.adminRole.trim().toUpperCase() : '';
    if (rawAdminRole && VALID_ADMIN_ROLES.includes(rawAdminRole)) {
        return rawAdminRole;
    }
    if (claims.admin === true || claims.role === 'admin') {
        return 'ADMIN';
    }
    const rawRole = typeof claims.role === 'string' ? claims.role.trim().toLowerCase() : '';
    if (rawRole === 'super_admin')
        return 'SUPER_ADMIN';
    if (rawRole === 'moderator')
        return 'MODERATOR';
    if (rawRole === 'analyst')
        return 'ANALYST';
    return 'MEMBER';
}
export function isSuperAdminClaims(claims, fallbackEmail) {
    if (!claims)
        return false;
    if (normalizeAdminRole(claims) !== 'SUPER_ADMIN')
        return false;
    if (claims.email_verified !== true)
        return false;
    const email = String(claims.email || fallbackEmail || '').trim().toLowerCase();
    return email === SUPER_ADMIN_EMAIL;
}
export function isOperationalAdminClaims(claims) {
    const role = normalizeAdminRole(claims);
    if (role === 'SUPER_ADMIN') {
        return isSuperAdminClaims(claims);
    }
    return role === 'ADMIN';
}
export function isModeratorClaims(claims) {
    return isOperationalAdminClaims(claims) || normalizeAdminRole(claims) === 'MODERATOR';
}
export function isAnalystClaims(claims) {
    return isOperationalAdminClaims(claims) || normalizeAdminRole(claims) === 'ANALYST';
}
export function hasAnyAdminCenterRole(claims) {
    const role = normalizeAdminRole(claims);
    if (role === 'SUPER_ADMIN')
        return isSuperAdminClaims(claims);
    return role === 'ADMIN' || role === 'MODERATOR' || role === 'ANALYST';
}
export function isAllowedBootstrapOwner(email, emailVerified, envAllowedList) {
    if (!email || emailVerified !== true)
        return false;
    const normalized = email.trim().toLowerCase();
    if (normalized !== SUPER_ADMIN_EMAIL)
        return false;
    if (envAllowedList && envAllowedList.trim().length > 0) {
        const allowed = envAllowedList
            .split(',')
            .map((s) => s.trim().toLowerCase())
            .filter(Boolean);
        return allowed.includes(normalized);
    }
    return true;
}
export function canCallerAssignRole(params) {
    const { callerRole, callerIsVerifiedSuperAdmin, targetEmail, desiredRole, targetCurrentRole } = params;
    const targetNormalizedEmail = String(targetEmail || '').trim().toLowerCase();
    if (callerRole !== 'SUPER_ADMIN' && callerRole !== 'ADMIN') {
        return { allowed: false, reason: 'FORBIDDEN_INSUFFICIENT_ROLE' };
    }
    if (callerRole === 'SUPER_ADMIN' && !callerIsVerifiedSuperAdmin) {
        return { allowed: false, reason: 'FORBIDDEN_OWNER_VERIFICATION_FAILED' };
    }
    if (targetNormalizedEmail === SUPER_ADMIN_EMAIL) {
        if (!callerIsVerifiedSuperAdmin || desiredRole !== 'SUPER_ADMIN') {
            return { allowed: false, reason: 'CANNOT_DEMOTE_OR_MODIFY_PRIMARY_OWNER' };
        }
        return { allowed: true, reason: 'OK' };
    }
    if (desiredRole === 'SUPER_ADMIN') {
        return { allowed: false, reason: 'ONLY_PRIMARY_OWNER_MAY_HOLD_SUPER_ADMIN' };
    }
    if (callerRole === 'ADMIN') {
        if (targetCurrentRole === 'SUPER_ADMIN' || targetCurrentRole === 'ADMIN') {
            return { allowed: false, reason: 'ADMIN_CANNOT_MODIFY_SUPER_OR_PEER_ADMIN' };
        }
        if (desiredRole !== 'MODERATOR' && desiredRole !== 'ANALYST' && desiredRole !== 'MEMBER') {
            return { allowed: false, reason: 'ADMIN_CAN_ONLY_ASSIGN_MODERATOR_ANALYST_OR_MEMBER' };
        }
        return { allowed: true, reason: 'OK' };
    }
    return { allowed: true, reason: 'OK' };
}
export function buildCustomClaimsForRole(existingClaims, role) {
    const base = existingClaims ? { ...existingClaims } : {};
    return {
        ...base,
        admin: role === 'SUPER_ADMIN' || role === 'ADMIN',
        adminRole: role,
        role: role === 'SUPER_ADMIN' ? 'super_admin' : role.toLowerCase(),
    };
}
//# sourceMappingURL=_adminRbac.js.map