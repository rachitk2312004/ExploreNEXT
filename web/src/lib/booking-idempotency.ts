/** Generates a client idempotency key for one booking attempt (max 100 chars). */
export function newBookingIdempotencyKey(prefix: string): string {
  const rand =
    typeof crypto !== "undefined" && "randomUUID" in crypto
      ? crypto.randomUUID()
      : `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  const key = `${prefix}-${rand}`;
  return key.length <= 100 ? key : key.slice(0, 100);
}
