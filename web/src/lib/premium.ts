import type { User } from "@/lib/types";

/** Premium subscribers can submit places and write verified reviews. */
export function isPremiumUser(user?: User | null): boolean {
  if (!user) return false;
  return (
    user.subscriptionType === "PREMIUM" ||
    user.roles?.includes("SUBSCRIBED_USER") === true
  );
}
