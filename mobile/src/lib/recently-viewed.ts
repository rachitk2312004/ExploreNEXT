import { CacheKeys, cacheGetWithTtl, cacheSet } from "./mmkv";

export interface RecentItem {
  id: string;
  type: "place" | "hotel" | "vertical";
  title: string;
  subtitle?: string;
  imageUrl?: string;
  route: string;
  viewedAt: number;
}

const MAX = 12;

export function getRecentlyViewed(): RecentItem[] {
  return cacheGetWithTtl<RecentItem[]>(CacheKeys.recentlyViewed) ?? [];
}

export function trackRecentlyViewed(item: Omit<RecentItem, "viewedAt">) {
  const existing = getRecentlyViewed().filter((r) => r.id !== item.id || r.route !== item.route);
  const next: RecentItem[] = [{ ...item, viewedAt: Date.now() }, ...existing].slice(0, MAX);
  cacheSet(CacheKeys.recentlyViewed, next, 1000 * 60 * 60 * 24 * 14);
}
