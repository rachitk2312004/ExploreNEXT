import type { SubscriptionType } from "@/lib/types";

/** Trip planner lives at /trips inside the logged-in app shell. */
export const PLAN_TRIP_PATH = "/trips";

export function getPlanTripHref(subscriptionType?: SubscriptionType | string): string {
  return subscriptionType === "PREMIUM" ? PLAN_TRIP_PATH : "/subscription";
}
