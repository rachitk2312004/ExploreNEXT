import { createMMKV } from "react-native-mmkv";

export const storage = createMMKV({ id: "explorenext" });

export function cacheGet<T>(key: string): T | null {
  const raw = storage.getString(key);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as T;
  } catch {
    return null;
  }
}

export function cacheSet(key: string, value: unknown, ttlMs = 1000 * 60 * 30) {
  storage.set(key, JSON.stringify({ value, expiresAt: Date.now() + ttlMs }));
}

export function cacheGetWithTtl<T>(key: string): T | null {
  const raw = storage.getString(key);
  if (!raw) return null;
  try {
    const parsed = JSON.parse(raw) as { value: T; expiresAt: number };
    if (parsed.expiresAt < Date.now()) {
      storage.remove(key);
      return null;
    }
    return parsed.value;
  } catch {
    return null;
  }
}

export const CacheKeys = {
  profile: "cache:profile",
  bookings: "cache:bookings",
  savedTrips: "cache:saved-trips",
  coupons: "cache:coupons",
  search: (vertical: string, city: string) => `cache:search:${vertical}:${city}`,
  recentlyViewed: "cache:recently-viewed",
} as const;
