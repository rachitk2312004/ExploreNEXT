"use client";

import { Suspense, useMemo } from "react";
import { useSearchParams, useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { motion, AnimatePresence } from "framer-motion";
import { DestinationSearch } from "@/components/places/destination-search";
import { PlacesFilterSidebar, type PlaceFilters } from "@/components/places/places-filter-sidebar";
import { PlaceCard } from "@/components/places/place-card";
import { PlacesEmptyState } from "@/components/places/places-empty-state";
import { ActiveFilterChips } from "@/components/places/active-filter-chips";
import { getCategories, searchPlaces } from "@/lib/api/places";
import { Skeleton } from "@/components/ui/skeleton";

const DEFAULT_FILTERS: PlaceFilters = {
  categories: [],
  minRating: 0,
  freeOnly: null,
  bestVisitTime: null,
  radiusKm: 25,
};

function PlacesListingInner() {
  const router = useRouter();
  const params = useSearchParams();
  const city = params.get("city") ?? "Manali";
  const categoryParam = params.get("categories");
  const categoriesFromUrl = categoryParam ? categoryParam.split(",").filter(Boolean) : [];

  const filters: PlaceFilters = {
    ...DEFAULT_FILTERS,
    categories: categoriesFromUrl,
    minRating: parseFloat(params.get("minRating") ?? "0") || 0,
    freeOnly: params.get("freeOnly") === "true" ? true : params.get("freeOnly") === "false" ? false : null,
    radiusKm: parseInt(params.get("radiusKm") ?? "25", 10) || 25,
    bestVisitTime: params.get("visit") || null,
  };

  const { data: categories } = useQuery({
    queryKey: ["categories", city],
    queryFn: () => getCategories(city),
  });

  const { data, isLoading } = useQuery({
    queryKey: ["places-search", city, filters.categories.join(","), filters.minRating, filters.freeOnly, filters.radiusKm],
    queryFn: () =>
      searchPlaces({
        city,
        categories: filters.categories.length ? filters.categories : undefined,
        minRating: filters.minRating || undefined,
        freeOnly: filters.freeOnly ?? undefined,
        radiusKm: filters.radiusKm,
        page: 0,
        size: 24,
      }),
  });

  const places = useMemo(() => data?.data?.content ?? [], [data?.data?.content]);
  const total = data?.data?.totalElements ?? 0;

  const updateUrl = (next: Partial<PlaceFilters> & { city?: string }) => {
    const f = { ...filters, ...next };
    const q = new URLSearchParams();
    q.set("city", next.city ?? city);
    if (f.categories.length) q.set("categories", f.categories.join(","));
    if (f.minRating) q.set("minRating", String(f.minRating));
    if (f.freeOnly != null) q.set("freeOnly", String(f.freeOnly));
    if (f.radiusKm !== 25) q.set("radiusKm", String(f.radiusKm));
    if (f.bestVisitTime) q.set("visit", f.bestVisitTime);
    router.push(`/places?${q.toString()}`);
  };

  const clientFiltered = useMemo(() => {
    if (!filters.bestVisitTime) return places;
    return places.filter((p) =>
      p.shortDescription?.toLowerCase().includes(filters.bestVisitTime!.toLowerCase())
    );
  }, [places, filters.bestVisitTime]);

  return (
    <div className="page-shell">
      
      <main className="mx-auto flex max-w-7xl gap-8 px-4 pb-20 sm:px-6">
        {categories?.data && (
          <PlacesFilterSidebar
            categories={categories.data}
            filters={filters}
            onChange={(f) => updateUrl(f)}
          />
        )}

        <div className="min-w-0 flex-1">
          <div className="max-w-xl">
            <DestinationSearch defaultCity={city} onSelect={(c) => updateUrl({ city: c })} />
          </div>

          <ActiveFilterChips
            city={city}
            categories={filters.categories}
            count={total}
            onRemoveCategory={(slug) =>
              updateUrl({ categories: filters.categories.filter((s) => s !== slug) })
            }
          />

          {isLoading ? (
            <div className="grid gap-6 sm:grid-cols-2">
              {[1, 2, 3, 4].map((i) => (
                <Skeleton key={i} className="aspect-video w-full" />
              ))}
            </div>
          ) : (
            <AnimatePresence mode="wait">
              <motion.div
                key={`${city}-${filters.categories.join("-")}`}
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                transition={{ duration: 0.35 }}
                className="grid gap-6 sm:grid-cols-2"
              >
                {clientFiltered.length > 0 ? (
                  clientFiltered.map((place) => <PlaceCard key={place.id} place={place} />)
                ) : (
                  <div className="sm:col-span-2">
                    <PlacesEmptyState />
                  </div>
                )}
              </motion.div>
            </AnimatePresence>
          )}
        </div>
      </main>
    </div>
  );
}

export default function PlacesPage() {
  return (
    <Suspense fallback={<motion.div className="min-h-screen text-center">Loading…</motion.div>}>
      <PlacesListingInner />
    </Suspense>
  );
}
