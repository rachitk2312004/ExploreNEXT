"use client";

import Link from "next/link";
import { Bookmark, MapPin, Star, Trash2, Compass } from "lucide-react";
import { useSavedPlacesStore, type SavedPlace } from "@/store/saved-places-store";
import { Button } from "@/components/ui/button";
import { motion, AnimatePresence } from "framer-motion";

function SavedPlaceCard({ place }: { place: SavedPlace }) {
  const unsave = useSavedPlacesStore((s) => s.unsave);

  return (
    <motion.article
      layout
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, scale: 0.96 }}
      transition={{ duration: 0.25 }}
      className="group relative overflow-hidden rounded-2xl border border-white/8 bg-[#111827]/60"
    >
      {/* Image */}
      <Link href={`/places/${place.slug}`}>
        <div className="relative aspect-[4/3] overflow-hidden bg-white/5">
          {place.image ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img
              src={place.image}
              alt={place.name}
              className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
            />
          ) : (
            <div className="flex h-full w-full items-center justify-center">
              <Compass className="h-10 w-10 text-white/15" />
            </div>
          )}
          <div className="absolute inset-0 bg-gradient-to-t from-[#0A0E1A]/80 via-transparent to-transparent" />

          {/* Rating badge */}
          {place.rating > 0 && (
            <div className="absolute right-3 top-3 flex items-center gap-1 rounded-full bg-[#0A0E1A]/70 px-2.5 py-1 backdrop-blur-sm">
              <Star className="h-3 w-3 fill-[#D4A853] text-[#D4A853]" />
              <span className="font-mono-data text-xs font-semibold text-white">
                {place.rating.toFixed(1)}
              </span>
            </div>
          )}

          {/* Category */}
          {place.category && (
            <div className="absolute left-3 top-3">
              <span className="rounded-full bg-[#0A0E1A]/70 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wide text-[#D4A853] backdrop-blur-sm">
                {place.category}
              </span>
            </div>
          )}
        </div>
      </Link>

      {/* Info */}
      <div className="p-4">
        <Link href={`/places/${place.slug}`} className="block">
          <h3 className="font-display text-base font-bold text-white transition-colors group-hover:text-[#D4A853]">
            {place.name}
          </h3>
          <p className="mt-1 flex items-center gap-1 text-xs text-white/45">
            <MapPin className="h-3 w-3" />
            {place.city}
            {place.state ? `, ${place.state}` : ""}
          </p>
          {place.totalReviews > 0 && (
            <p className="mt-1 text-xs text-white/30">
              {place.totalReviews} review{place.totalReviews !== 1 ? "s" : ""}
            </p>
          )}
        </Link>

        {/* Actions */}
        <div className="mt-4 flex gap-2">
          <Link href={`/trips?place=${place.slug}`} className="flex-1">
            <Button
              size="sm"
              className="w-full bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold text-xs hover:from-[#e0b85e] hover:to-[#D4A853]"
            >
              Plan This Trip
            </Button>
          </Link>
          <button
            type="button"
            onClick={() => unsave(place.slug)}
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-white/8 text-white/30 transition hover:border-red-500/30 hover:bg-red-500/10 hover:text-red-400"
            title="Remove from saved"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        </div>
      </div>
    </motion.article>
  );
}

export default function ProfileSavedPage() {
  const places = useSavedPlacesStore((s) => s.places);

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="font-display text-2xl font-bold text-white">Saved Places</h1>
          <p className="mt-1 text-sm text-white/40">
            {places.length > 0
              ? `${places.length} place${places.length !== 1 ? "s" : ""} on your wishlist`
              : "Places you bookmark will appear here"}
          </p>
        </div>
        {places.length > 0 && (
          <span className="gold-badge">{places.length} saved</span>
        )}
      </div>

      {/* Grid */}
      {places.length > 0 ? (
        <motion.div
          layout
          className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3"
        >
          <AnimatePresence mode="popLayout">
            {places.map((place) => (
              <SavedPlaceCard key={place.slug} place={place} />
            ))}
          </AnimatePresence>
        </motion.div>
      ) : (
        /* Empty state */
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          className="flex flex-col items-center rounded-2xl border border-dashed border-[#D4A853]/20 bg-[#D4A853]/4 px-8 py-16 text-center"
        >
          <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-[#D4A853]/10">
            <Bookmark className="h-8 w-8 text-[#D4A853]/50" />
          </div>
          <h2 className="mt-5 font-display text-xl font-bold text-white">
            Your wishlist is empty
          </h2>
          <p className="mx-auto mt-2 max-w-xs text-sm text-white/45">
            Hit the <span className="font-semibold text-[#D4A853]">Save</span> button on any destination
            to build your travel wishlist.
          </p>
          <div className="mt-7 flex flex-col gap-3 sm:flex-row">
            <Link href="/explore">
              <Button className="bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold hover:from-[#e0b85e] hover:to-[#D4A853]">
                Discover Destinations →
              </Button>
            </Link>
            <Link href="/feed">
              <Button variant="outline" className="border-white/15 text-white hover:bg-white/8">
                Browse the Feed
              </Button>
            </Link>
          </div>
        </motion.div>
      )}
    </div>
  );
}
