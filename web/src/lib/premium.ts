import type { User } from "@/lib/types";

type EntitlementDetail = { entitled?: boolean } | null | undefined;

/**
 * Premium UI entitlement. Never treat subscriptionType === "PREMIUM" alone as active —
 * PAST_DUE / expired / cancelled keep the type but lose access. Prefer subscription detail
 * `entitled` when present; otherwise session `subscriptionActive` from auth-service.
 */
export function isPremiumUser(
  user?: User | null,
  detail?: EntitlementDetail
): boolean {
  if (detail != null && typeof detail.entitled === "boolean") {
    return detail.entitled === true;
  }
  if (!user) return false;
  return user.subscriptionActive === true;
}
