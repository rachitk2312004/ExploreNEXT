import type { User } from "../store/auth";
import type { SubscriptionDetail } from "./api/users";

/**
 * Premium UI entitlement. Never treat subscriptionType === "PREMIUM" alone as active.
 * Prefer backend subscription detail `entitled`; otherwise session `subscriptionActive`.
 */
export function isPremiumUser(
  user?: User | null,
  detail?: SubscriptionDetail | null
): boolean {
  if (detail != null && typeof detail.entitled === "boolean") {
    return detail.entitled === true;
  }
  if (!user) return false;
  return user.subscriptionActive === true;
}
