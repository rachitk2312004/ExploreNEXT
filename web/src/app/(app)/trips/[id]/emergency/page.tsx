"use client";

import { use, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { getEmergency, type EmergencyType } from "@/lib/api/trips";
import { useAuthStore } from "@/store/auth-store";
import { ArrowLeft, Lock, Phone, Navigation } from "lucide-react";
import { cn } from "@/lib/utils";

const CATEGORIES: { type: EmergencyType; label: string; emoji: string }[] = [
  { type: "HOSPITAL", label: "Hospitals", emoji: "🏥" },
  { type: "POLICE", label: "Police", emoji: "👮" },
  { type: "GARAGE", label: "Garages", emoji: "🔧" },
];

export default function EmergencyPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const user = useAuthStore((s) => s.user);
  const isPremium =
    user?.subscriptionType === "PREMIUM" || user?.roles?.includes("SUBSCRIBED_USER");

  const [category, setCategory] = useState<EmergencyType | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["emergency", id, category],
    queryFn: () => getEmergency(id, category!),
    enabled: isPremium && !!category,
  });

  const results = data?.data ?? [];

  return (
    <div className="relative flex min-h-[70vh] flex-col rounded-2xl bg-primary-dark">
      {!isPremium && (
        <div className="absolute inset-0 z-20 flex flex-col items-center justify-center bg-primary-dark/90 px-6 text-center backdrop-blur-md">
          <Lock className="h-12 w-12 text-accent" />
          <h2 className="mt-4 font-display text-2xl font-semibold text-white">Premium emergency support</h2>
          <p className="mt-2 max-w-sm text-white/80">
            Find nearby hospitals, police, and garages when you need help on the road.
          </p>
          <Link href="/subscription" className="mt-6">
            <Button>Upgrade to Premium</Button>
          </Link>
        </div>
      )}

      <main className={cn("flex flex-1 flex-col", !isPremium && "blur-md")}>
        <div className="px-4 pt-2">
          <Link
            href={`/trips/${id}`}
            className="inline-flex items-center gap-1 text-sm text-white/80 hover:text-white"
          >
            <ArrowLeft className="h-4 w-4" /> Back to trip
          </Link>
          <h1 className="mt-4 font-display text-2xl font-semibold text-white">Emergency support</h1>
          <p className="text-sm text-white/70">Near your trip destination</p>
        </div>

        <div className="mt-4 flex-1 bg-border/30">
          <iframe
            title="Emergency map"
            className="h-full min-h-[40vh] w-full border-0 opacity-80"
            loading="lazy"
            src="https://maps.google.com/maps?q=Manali,Himachal+Pradesh&z=12&output=embed"
          />
        </div>

        <div className="border-t border-white/10 bg-primary-dark/95 p-4 backdrop-blur-md">
          <div className="mx-auto flex max-w-lg gap-2">
            {CATEGORIES.map((c) => (
              <button
                key={c.type}
                type="button"
                onClick={() => setCategory(c.type)}
                className={cn(
                  "flex flex-1 flex-col items-center gap-1 rounded-[14px] border py-4 text-sm font-medium transition-all",
                  category === c.type
                    ? "border-accent bg-accent/20 text-white"
                    : "border-white/20 text-white/80"
                )}
              >
                <span className="text-2xl">{c.emoji}</span>
                {c.label}
              </button>
            ))}
          </div>

          {category && isPremium && (
            <ul className="mx-auto mt-4 max-h-48 max-w-lg space-y-2 overflow-y-auto">
              {isLoading && <p className="text-center text-sm text-white/70">Searching nearby…</p>}
              {!isLoading &&
                results.slice(0, 5).map((r, i) => (
                  <li key={i} className="flex items-center justify-between gap-3 rounded-[12px] bg-white/10 p-3 text-white">
                    <div>
                      <p className="font-medium">{r.name}</p>
                      <p className="text-xs text-white/70">{r.distanceKm.toFixed(1)} km away</p>
                      {r.phone && (
                        <p className="mt-1 flex items-center gap-1 text-xs text-accent">
                          <Phone className="h-3 w-3" /> {r.phone}
                        </p>
                      )}
                    </div>
                    <Button size="sm" variant="outline" className="shrink-0 gap-1 border-white/30 text-white">
                      <Navigation className="h-3 w-3" /> Directions
                    </Button>
                  </li>
                ))}
            </ul>
          )}
        </div>
      </main>
    </div>
  );
}
