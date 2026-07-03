import type { User } from "@/lib/types";

/** Routes partners may visit outside /partner (e.g. suggest a place). */
const PARTNER_ALLOWED_OUTSIDE_PREFIXES = ["/places/submit", "/admin"];

/** Traveler app areas partners should not access. */
const PARTNER_BLOCKED_PREFIXES = [
  "/dashboard",
  "/profile",
  "/explore",
  "/feed",
  "/trips",
  "/subscription",
  "/bookings",
];

export function isPartnerUser(user: Pick<User, "roles"> | null | undefined): boolean {
  return user?.roles.includes("PARTNER") ?? false;
}

export function isAdminUser(user: Pick<User, "roles"> | null | undefined): boolean {
  return user?.roles.includes("ADMIN") ?? false;
}

/** Resolve optional ?redirect= after login (partners cannot be sent to traveler routes). */
export function resolvePostLoginRedirect(
  user: Pick<User, "roles" | "profileCompleted">,
  redirectParam: string | null
): string {
  const defaultPath = getDefaultHomePath(user);
  if (!redirectParam) return defaultPath;
  if (isPartnerUser(user)) {
    return isPathAllowedForPartner(redirectParam) ? redirectParam : defaultPath;
  }
  return redirectParam;
}

/** Default landing path after login / OAuth / root redirect. */
export function getDefaultHomePath(user: Pick<User, "roles" | "profileCompleted"> | null | undefined): string {
  if (!user) return "/login";
  if (isAdminUser(user)) return "/admin/analytics";
  if (isPartnerUser(user)) return "/partner";
  if (!user.profileCompleted) return "/profile/complete";
  return "/dashboard";
}

export function isPathAllowedForPartner(pathname: string): boolean {
  if (pathname.startsWith("/partner")) return true;
  return PARTNER_ALLOWED_OUTSIDE_PREFIXES.some(
    (p) => pathname === p || pathname.startsWith(`${p}/`)
  );
}

/** If partner is on a traveler-only route, return redirect target; otherwise null. */
export function getPartnerTravelerRedirect(
  pathname: string,
  userOrRoles: Pick<User, "roles"> | null | undefined | string[]
): string | null {
  const isPartner = Array.isArray(userOrRoles)
    ? userOrRoles.includes("PARTNER")
    : isPartnerUser(userOrRoles);
  if (!isPartner) return null;
  if (isPathAllowedForPartner(pathname)) return null;
  if (PARTNER_BLOCKED_PREFIXES.some((p) => pathname === p || pathname.startsWith(`${p}/`))) {
    return "/partner";
  }
  return null;
}

/** Decode roles from JWT access token (middleware only — not verified). */
export function getRolesFromAccessToken(token: string): string[] {
  try {
    const payload = token.split(".")[1];
    if (!payload) return [];
    const json = JSON.parse(atob(payload.replace(/-/g, "+").replace(/_/g, "/")));
    const roles = json.roles;
    return Array.isArray(roles) ? roles.map(String) : [];
  } catch {
    return [];
  }
}

/**
 * Decode partner claims from JWT access token (middleware / client-side only — not verified).
 * Returns null for non-partner tokens.
 */
export function getPartnerClaimsFromToken(token: string): {
  bookingPartnerId: string | null;
  partnerStatus: string | null;
} {
  try {
    const payload = token.split(".")[1];
    if (!payload) return { bookingPartnerId: null, partnerStatus: null };
    const json = JSON.parse(atob(payload.replace(/-/g, "+").replace(/_/g, "/")));
    return {
      bookingPartnerId: json.bookingPartnerId ?? null,
      partnerStatus: json.partnerStatus ?? null,
    };
  } catch {
    return { bookingPartnerId: null, partnerStatus: null };
  }
}

export function getDefaultHomePathFromToken(token: string): string {
  const roles = getRolesFromAccessToken(token);
  if (roles.includes("ADMIN")) return "/admin/analytics";
  if (roles.includes("PARTNER")) return "/partner";
  return "/dashboard";
}
