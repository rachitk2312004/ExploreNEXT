"use client";

import { Suspense, useState } from "react";
import { useSearchParams, useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { motion, AnimatePresence } from "framer-motion";
import Link from "next/link";
import { CategoryPickerCards } from "@/components/places/category-picker-cards";
import { ActiveFilterChips } from "@/components/places/active-filter-chips";
import { PlaceCard } from "@/components/places/place-card";
import { PlacesEmptyState } from "@/components/places/places-empty-state";
import { getCategories, searchPlaces } from "@/lib/api/places";
import { Button } from "@/components/ui/button";
import { ArrowLeft } from "lucide-react";

function DiscoverInner() {
  const params = useSearchParams();
  const router = useRouter();
  const city = params.get("city") ?? "";
  const step: 1 | 2 = city ? 2 : 1;
  const [selected, setSelected] = useState<string[]>([]);

  const { data: categories } = useQuery({
    queryKey: ["categories", city],
    queryFn: () => getCategories(city),
    enabled: !!city,
  });

  const { data, isLoading } = useQuery({
    queryKey: ["discover-places", city, selected.join(",")],
    queryFn: () =>
      searchPlaces({
        city,
        categories: selected.length ? selected : undefined,
        page: 0,
        size: 24,
      }),
    enabled: step === 2 && !!city && selected.length > 0,
  });

  const toggle = (slug: string) => {
    setSelected((prev) =>
      prev.includes(slug) ? prev.filter((s) => s !== slug) : [...prev, slug]
    );
  };

  if (!city && step === 1) {
    return (
      <div className="page-shell">
        
        <main className="mx-auto max-w-2xl px-4 pb-20 text-center">
          <p className="text-text-secondary">Pick a destination from Explore first.</p>
          <Link href="/explore">
            <Button className="mt-4">Go to Explore</Button>
          </Link>
        </main>
      </div>
    );
  }

  return (
    <div className="page-shell">
      
      <main className="mx-auto max-w-7xl px-4 pb-20 sm:px-6">
        <Link
          href="/explore"
          className="inline-flex items-center gap-1 text-sm link-accent hover:underline"
        >
          <ArrowLeft className="h-4 w-4" /> Explore
        </Link>

        {step === 1 && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }}>
            <h1 className="mt-4 font-display text-3xl font-semibold text-primary">
              Where are you headed?
            </h1>
            <p className="mt-2 text-text-secondary">Enter a destination to see what you can explore there.</p>
          </motion.div>
        )}

        {step === 2 && (
          <>
            <h1 className="mt-4 font-display text-3xl font-semibold text-primary">
              What interests you in {city}?
            </h1>
            <p className="mt-2 text-text-secondary">Select one or more — we&apos;ll tailor results for you.</p>

            {categories?.data && (
              <div className="mt-10">
                <CategoryPickerCards
                  categories={categories.data}
                  selected={selected}
                  onToggle={toggle}
                />
              </div>
            )}

            {selected.length > 0 && (
              <>
                <div className="mt-10 flex gap-3">
                  <Button
                    variant="outline"
                    onClick={() => router.push(`/places?city=${encodeURIComponent(city)}&categories=${selected.join(",")}`)}
                  >
                    View on map list
                  </Button>
                </div>

                <ActiveFilterChips
                  city={city}
                  categories={selected}
                  count={data?.data?.totalElements}
                  onRemoveCategory={toggle}
                />

                <AnimatePresence mode="wait">
                  {isLoading ? (
                    <p className="mt-8 text-text-secondary">Finding places…</p>
                  ) : (
                    <motion.div
                      key={selected.join("-")}
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                      className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-3"
                    >
                      {(data?.data?.content ?? []).length > 0 ? (
                        data!.data!.content.map((place) => (
                          <PlaceCard key={place.id} place={place} />
                        ))
                      ) : (
                        <div className="lg:col-span-3">
                          <PlacesEmptyState />
                        </div>
                      )}
                    </motion.div>
                  )}
                </AnimatePresence>
              </>
            )}
          </>
        )}
      </main>
    </div>
  );
}

export default function DiscoverPage() {
  return (
    <Suspense fallback={<div className="min-h-screen text-center">Loading…</div>}>
      <DiscoverInner />
    </Suspense>
  );
}
