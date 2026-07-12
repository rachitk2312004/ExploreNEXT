/** Trip creation lives at /trips (manual for Free, manual + AI for Premium). */
export const PLAN_TRIP_PATH = "/trips";

export function getPlanTripHref(_subscriptionType?: string): string {
  return PLAN_TRIP_PATH;
}
