"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { motion } from "framer-motion";
import { DestinationSearch } from "@/components/places/destination-search";
import { CategoryPillScroll } from "@/components/places/category-pill-scroll";
import { PlaceCard } from "@/components/places/place-card";
import { getCategories, getTrendingPlaces, searchPlaces } from "@/lib/api/places";
import { BadgeCheck, Sparkles, TrendingUp, Gem } from "lucide-react";
import { Skeleton } from "@/components/ui/skeleton";
import { CINEMATIC_DESTINATIONS } from "@/lib/design/destinations";

export default function ExplorePage() {
  const [city] = useState("Manali");
  const hero = CINEMATIC_DESTINATIONS[4];

  const { data: categories } = useQuery({
    queryKey: ["categories", city],
    queryFn: () => getCategories(city),
  });

  const { data: trending, isLoading: trendingLoading } = useQuery({
    queryKey: ["trending", city],
    queryFn: () => getTrendingPlaces(city),
  });

  const { data: recent } = useQuery({
    queryKey: ["recent-places"],
    queryFn: () => searchPlaces({ page: 0, size: 8 }),
  });

  const { data: nearby } = useQuery({
    queryKey: ["hidden-gems", city],
    queryFn: () => searchPlaces({ city, page: 0, size: 10, minRating: 4 }),
  });

  const trendingList = trending?.data ?? [];
  const recentList = (recent?.data?.content ?? []).filter((p) => p.verified);
  const nearbyList = nearby?.data?.content ?? [];

  return (
    <div className="pb-12">
      <section className="relative mb-12 overflow-hidden rounded-3xl border border-white/8">
        <div
          className="absolute inset-0 bg-cover bg-center"
          style={{ backgroundImage: `url(${hero.image})` }}
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#070b14] via-[#070b14]/70 to-[#0f2847]/40" />
        <div className="relative px-6 py-16 text-center sm:px-12 sm:py-20">
          <motion.p
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            className="font-mono-data text-xs uppercase tracking-[0.3em] text-cyan-400"
          >
            Discover
          </motion.p>
          <motion.h1
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.1 }}
            className="mt-3 font-display text-4xl font-bold text-white sm:text-5xl"
          >
            Find your next adventure
          </motion.h1>
          <motion.p
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.2 }}
            className="mx-auto mt-3 max-w-lg text-slate-300"
          >
            Curated destinations, hidden gems, and mood-based exploration powered by AI
          </motion.p>
          <motion.div
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.3 }}
            className="mx-auto mt-8 max-w-2xl"
          >
            <DestinationSearch large />
          </motion.div>
        </div>
      </section>

      {categories?.data && categories.data.length > 0 && (
        <section className="mb-12">
          <h2 className="mb-4 font-display text-xl font-semibold text-white">Browse by mood</h2>
          <CategoryPillScroll categories={categories.data} city={city} linkMode />
        </section>
      )}

      <section className="mb-16">
        <div className="mb-6 flex items-end justify-between gap-4">
          <div className="flex items-center gap-2">
            <TrendingUp className="h-5 w-5 text-orange-400" />
            <h2 className="font-display text-2xl font-semibold text-white">Trending now</h2>
          </div>
          <Link href={`/places?city=${encodeURIComponent(city)}`} className="text-sm link-accent hover:underline">
            View all →
          </Link>
        </div>
        {trendingLoading ? (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {[1, 2, 3].map((i) => (
              <Skeleton key={i} className="aspect-[4/5] w-full rounded-2xl" />
            ))}
          </div>
        ) : (
          <div className="masonry-grid stagger-group">
            {trendingList.map((place) => (
              <div key={place.id} className="masonry-item">
                <PlaceCard place={place} />
              </div>
            ))}
          </div>
        )}
      </section>

      <section className="mb-16">
        <div className="mb-6 flex items-center gap-2">
          <Gem className="h-5 w-5 text-cyan-400" />
          <h2 className="font-display text-2xl font-semibold text-white">Hidden gems</h2>
        </div>
        <p className="mb-6 text-sm text-slate-400">Curated spots around {city}</p>
        <div className="flex gap-5 overflow-x-auto pb-2 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          {nearbyList.map((place) => (
            <div key={place.id} className="w-[300px] shrink-0">
              <PlaceCard place={place} variant="reel" />
            </div>
          ))}
        </div>
      </section>

      <section>
        <div className="mb-6 flex items-center gap-2">
          <Sparkles className="h-5 w-5 text-orange-400" />
          <h2 className="font-display text-2xl font-semibold text-white">Recently added</h2>
        </div>
        <div className="flex gap-4 overflow-x-auto pb-2">
          {recentList.length > 0 ? (
            recentList.map((place) => (
              <Link
                key={place.id}
                href={`/places/${place.slug}`}
                className="group w-[200px] shrink-0 overflow-hidden rounded-2xl border border-white/8 bg-slate-900/60 backdrop-blur-sm transition hover:border-cyan-500/30 hover:shadow-[0_0_24px_rgba(34,211,238,0.15)]"
              >
                <div
                  className="aspect-square bg-cover bg-center transition duration-500 group-hover:scale-110"
                  style={{
                    backgroundImage: place.coverImageUrl ? `url(${place.coverImageUrl})` : undefined,
                  }}
                />
                <div className="p-3">
                  <p className="flex items-center gap-1 font-medium text-white line-clamp-1">
                    {place.name}
                    {place.verified && <BadgeCheck className="h-4 w-4 shrink-0 text-cyan-400" />}
                  </p>
                  <p className="text-xs text-slate-500">{place.city}</p>
                </div>
              </Link>
            ))
          ) : (
            <p className="text-sm text-slate-500">No verified submissions yet.</p>
          )}
        </div>
      </section>
    </div>
  );
}
