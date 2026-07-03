"use client";

import { useQuery } from "@tanstack/react-query";
import { getAdminAiAnalytics } from "@/lib/api/planner";
import { Sparkles, MapPin, MessageSquare, TrendingUp } from "lucide-react";

function Stat({ label, value, icon: Icon }: { label: string; value: string | number; icon: React.ElementType }) {
  return (
    <div className="rounded-2xl border border-white/10 bg-white/5 p-4">
      <div className="flex items-center justify-between">
        <p className="text-xs text-white/50">{label}</p>
        <Icon className="h-4 w-4 text-white/30" />
      </div>
      <p className="mt-2 text-2xl font-semibold text-white">{value}</p>
    </div>
  );
}

export default function AdminAiPage() {
  const { data, isLoading } = useQuery({
    queryKey: ["admin-ai-analytics"],
    queryFn: () => getAdminAiAnalytics(),
  });

  const a = data?.data;

  return (
    <div>
      <p className="font-mono-data text-xs font-semibold uppercase tracking-[0.2em] text-red-400">AI</p>
      <h1 className="mt-1 font-display text-3xl font-bold text-white">Travel Planner Analytics</h1>

      {isLoading && <p className="mt-8 text-white/50">Loading…</p>}

      {a && (
        <>
          <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Stat label="Total sessions" value={a.totalSessions} icon={Sparkles} />
            <Stat label="Successful plans" value={a.successfulPlans} icon={TrendingUp} />
            <Stat label="Impressions" value={a.recommendationImpressions} icon={MapPin} />
            <Stat label="Conversions" value={a.bookingConversions} icon={MessageSquare} />
          </div>

          <div className="mt-10 grid gap-8 lg:grid-cols-2">
            <section>
              <h2 className="mb-4 font-display text-lg font-semibold text-white">Popular destinations</h2>
              <ul className="space-y-2">
                {(a.popularDestinations ?? []).map((d) => (
                  <li key={d.destination} className="flex justify-between rounded-lg border border-white/10 px-4 py-2 text-sm">
                    <span className="text-white">{d.destination}</span>
                    <span className="text-white/40">{d.count}</span>
                  </li>
                ))}
                {!a.popularDestinations?.length && <li className="text-white/40 text-sm">No data yet</li>}
              </ul>
            </section>
            <section>
              <h2 className="mb-4 font-display text-lg font-semibold text-white">Popular prompts</h2>
              <ul className="space-y-2">
                {(a.popularPrompts ?? []).map((p, i) => (
                  <li key={i} className="rounded-lg border border-white/10 px-4 py-2 text-sm text-white/70 line-clamp-2">
                    {p.prompt}
                    <span className="ml-2 text-white/30">({p.count})</span>
                  </li>
                ))}
                {!a.popularPrompts?.length && <li className="text-white/40 text-sm">No data yet</li>}
              </ul>
            </section>
          </div>
        </>
      )}
    </div>
  );
}
