"use client";

import { use, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import dynamic from "next/dynamic";
import { getPlace } from "@/lib/api/places";
import { PlaceGallery } from "@/components/places/place-gallery";
import { PlaceInfoPanel } from "@/components/places/place-info-panel";
import { ReviewFormModal } from "@/components/places/review-form-modal";
import { useAuthStore } from "@/store/auth-store";
import { useSavedPlacesStore } from "@/store/saved-places-store";
import { Button } from "@/components/ui/button";
import { BadgeCheck, Star, MapPin, Navigation } from "lucide-react";
import { cn } from "@/lib/utils";

const MapEmbed = dynamic(
  () => import("@/components/places/place-map-embed").then((m) => m.PlaceMapEmbed),
  { ssr: false, loading: () => <div className="h-64 animate-pulse rounded-[14px] bg-border" /> }
);

type Tab = "about" | "reviews" | "photos";

export default function PlaceDetailPage({ params }: { params: Promise<{ slug: string }> }) {
  const { slug } = use(params);
  const [tab, setTab] = useState<Tab>("about");
  const [reviewOpen, setReviewOpen] = useState(false);
  const user = useAuthStore((s) => s.user);
  const { toggle, isSaved } = useSavedPlacesStore();

  const { data, isLoading } = useQuery({
    queryKey: ["place", slug],
    queryFn: () => getPlace(slug),
  });

  const place = data?.data;
  const isPremium =
    user?.subscriptionType === "PREMIUM" ||
    user?.roles?.includes("SUBSCRIBED_USER");

  if (isLoading) {
    return (
      <div className="min-h-screen">
        
        <div className="mx-auto max-w-6xl animate-pulse space-y-4 px-4">
          <div className="aspect-[21/9] rounded-[14px] bg-border" />
          <div className="h-32 rounded-[14px] bg-border" />
        </div>
      </div>
    );
  }

  if (!place) {
    return (
      <div className="min-h-screen text-center text-primary">
        
        <p className="mt-12">Place not found</p>
        <Link href="/explore" className="mt-4 inline-block link-accent">
          Back to explore
        </Link>
      </div>
    );
  }

  const media = place.media ?? [];
  const approvedReviews = (place.reviews ?? []).filter((r) => r.status === "APPROVED");
  const photoMedia = media.filter((m) => m.type !== "VIDEO");

  const tabs: { id: Tab; label: string }[] = [
    { id: "about", label: "About" },
    { id: "reviews", label: `Reviews (${place.totalReviews})` },
    { id: "photos", label: "Photos" },
  ];

  return (
    <div className="pb-24 lg:pb-8">
      
      <main className="mx-auto max-w-6xl px-4 sm:px-6">
        <Link href="/explore" className="text-sm link-accent hover:underline">
          ← Back to explore
        </Link>

          <div className="mt-6 lg:grid lg:grid-cols-[1fr_340px] lg:gap-8">
          <div>
            <PlaceGallery media={media} />
          </div>
          <div className="mt-6 lg:mt-0">
            <PlaceInfoPanel
              place={place}
              saved={isSaved(place.slug)}
              onSave={() =>
                toggle({
                  slug: place.slug,
                  name: place.name,
                  city: place.city,
                  state: place.state,
                  image: place.media?.[0]?.url,
                  rating: Number(place.averageRating) || 0,
                  totalReviews: place.totalReviews,
                  category: place.categories?.[0]?.name,
                  verified: place.verified,
                  savedAt: Date.now(),
                })
              }
            />
          </div>
        </div>

        <div className="mt-10 border-b border-border">
          <nav className="flex gap-1 overflow-x-auto">
            {tabs.map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setTab(t.id)}
                className={cn(
                  "shrink-0 border-b-2 px-4 py-3 text-sm font-medium transition-colors",
                  tab === t.id
                    ? "border-accent text-primary"
                    : "border-transparent text-text-secondary hover:text-primary"
                )}
              >
                {t.label}
              </button>
            ))}
          </nav>
        </div>

        <div className="mt-8">
          {tab === "about" && (
            <div className="space-y-8">
              {place.fullDescription && (
                <div>
                  <h2 className="font-display text-xl font-semibold text-primary">About</h2>
                  <p className="mt-3 leading-relaxed text-text-secondary">{place.fullDescription}</p>
                </div>
              )}
              {place.address && (
                <p className="flex items-start gap-2 text-sm text-text-secondary">
                  <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-primary" />
                  {place.address}
                  {place.landmark ? ` · ${place.landmark}` : ""}
                </p>
              )}
              {place.googleMapsLink && (
                <MapEmbed mapsLink={place.googleMapsLink} lat={place.latitude} lng={place.longitude} />
              )}
            </div>
          )}

          {tab === "reviews" && (
            <div>
              <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
                <p className="flex items-center gap-2 text-lg">
                  <Star className="h-5 w-5 fill-amber-400 text-amber-400" />
                  <span className="font-semibold text-primary">{Number(place.averageRating).toFixed(1)}</span>
                  <span className="text-text-secondary">({place.totalReviews} reviews)</span>
                </p>
                <Button onClick={() => setReviewOpen(true)}>Write a review</Button>
              </div>
              <ul className="space-y-4">
                {approvedReviews.length > 0 ? (
                  approvedReviews.map((r) => (
                    <li key={r.id} className="card-tactile p-5">
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-primary/10 font-semibold text-primary">
                          T
                        </div>
                        <div className="flex-1">
                          <div className="flex items-center gap-2">
                            <span className="flex text-amber-400">
                              {Array.from({ length: r.rating }).map((_, i) => (
                                <Star key={i} className="h-3.5 w-3.5 fill-current" />
                              ))}
                            </span>
                            <span className="inline-flex items-center gap-1 text-xs text-accent">
                              <BadgeCheck className="h-3 w-3" /> Verified review
                            </span>
                          </div>
                          <p className="text-xs text-text-secondary">
                            {new Date(r.createdAt).toLocaleDateString()}
                          </p>
                        </div>
                      </div>
                      {r.title && <p className="mt-3 font-medium text-primary">{r.title}</p>}
                      <p className="mt-2 text-sm text-text-secondary">{r.content}</p>
                    </li>
                  ))
                ) : (
                  <p className="text-text-secondary">No published reviews yet. Be the first!</p>
                )}
              </ul>
            </div>
          )}

          {tab === "photos" && (
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {photoMedia.length > 0 ? (
                photoMedia.map((m, i) => (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img
                    key={i}
                    src={m.url}
                    alt=""
                    className="aspect-square rounded-[12px] object-cover"
                  />
                ))
              ) : (
                <p className="text-text-secondary">No community photos yet.</p>
              )}
            </div>
          )}
        </div>
      </main>

      <div className="fixed inset-x-0 bottom-0 z-40 flex gap-2 border-t border-border bg-surface/95 p-4 backdrop-blur-md lg:hidden">
        <Link href={`/trips?place=${place.slug}`} className="flex-1">
          <Button className="w-full">Add to Trip Plan</Button>
        </Link>
        {place.googleMapsLink && (
          <a href={place.googleMapsLink} target="_blank" rel="noopener noreferrer" className="flex-1">
            <Button variant="outline" className="w-full gap-2">
              <Navigation className="h-4 w-4" /> Directions
            </Button>
          </a>
        )}
      </div>

      <ReviewFormModal
        open={reviewOpen}
        onClose={() => setReviewOpen(false)}
        placeId={place.id}
        placeName={place.name}
        isPremium={!!isPremium}
      />
    </div>
  );
}
