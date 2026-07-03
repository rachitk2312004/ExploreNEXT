import { useQuery, type UseQueryOptions, type QueryKey } from "@tanstack/react-query";
import { cacheGetWithTtl, cacheSet } from "../lib/mmkv";

type OfflineQueryOptions<T> = Omit<UseQueryOptions<T, Error, T, QueryKey>, "queryKey" | "queryFn"> & {
  queryKey: QueryKey;
  cacheKey: string;
  queryFn: () => Promise<T>;
  ttlMs?: number;
};

export function useOfflineQuery<T>({ queryKey, cacheKey, queryFn, ttlMs, ...options }: OfflineQueryOptions<T>) {
  const cached = cacheGetWithTtl<T>(cacheKey);
  return useQuery({
    ...options,
    queryKey,
    initialData: cached ?? undefined,
    queryFn: async () => {
      try {
        const data = await queryFn();
        cacheSet(cacheKey, data, ttlMs);
        return data;
      } catch (error) {
        const cached = cacheGetWithTtl<T>(cacheKey);
        if (cached) return cached;
        throw error;
      }
    },
  });
}
