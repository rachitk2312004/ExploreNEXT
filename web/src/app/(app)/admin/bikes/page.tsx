"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { adminListBikes, type BikeOperator } from "@/lib/api/bikes";
import type { PropertyStatus } from "@/lib/api/hotels";
import { cn } from "@/lib/utils";
import { Search, Star } from "lucide-react";

type Tab = "PENDING" | "APPROVED" | "REJECTED" | "SUSPENDED";

const TABS: { id: Tab; label: string }[] = [
  { id: "PENDING", label: "Pending" },
  { id: "APPROVED", label: "Approved" },
  { id: "REJECTED", label: "Rejected" },
  { id: "SUSPENDED", label: "Suspended" },
];

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-white/60",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function AdminBikesPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const [tab, setTab] = useState<Tab>("PENDING");
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");

  const { data, isLoading, isError } = useQuery({
    queryKey: ["admin-bikes", tab, page],
    queryFn: () => adminListBikes(tab, page, 20),
    enabled: isAdmin,
  });

  const operators: BikeOperator[] = data?.data?.content ?? [];

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return operators;
    return operators.filter(
      (o) => o.name.toLowerCase().includes(q) || o.baseCity.toLowerCase().includes(q) || o.partnerId.toLowerCase().includes(q)
    );
  }, [operators, search]);

  return (
    <div className="mx-auto max-w-6xl">
      <h1 className="font-display text-2xl font-bold text-white">Bike rental moderation</h1>
      <p className="mt-1 text-sm text-white/50">Review, approve, and manage bike rental businesses.</p>

      <div className="mt-6 flex flex-wrap gap-2">
        {TABS.map((t) => (
          <button
            key={t.id}
            onClick={() => { setTab(t.id); setPage(0); }}
            className={cn(
              "rounded-full px-4 py-2 text-sm font-medium transition",
              tab === t.id ? "bg-red-500/15 text-red-300" : "bg-white/5 text-white/50 hover:text-white"
            )}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="relative mt-5 max-w-md">
        <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-white/30" />
        <Input className="border-white/10 bg-white/5 pl-9 text-white" placeholder="Search…" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {isLoading ? (
        <p className="mt-8 text-white/50">Loading…</p>
      ) : isError ? (
        <p className="mt-8 text-red-300">Could not load operators.</p>
      ) : filtered.length === 0 ? (
        <p className="mt-8 text-white/50">No operators in this tab.</p>
      ) : (
        <div className="mt-6 space-y-3">
          {filtered.map((o) => (
            <div key={o.id} className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-white/10 bg-white/5 p-4">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="font-semibold text-white">{o.name}</h3>
                  <span className={`rounded-full px-2 py-0.5 text-xs ${STATUS_STYLES[o.status]}`}>{o.status}</span>
                </div>
                <p className="mt-1 text-sm text-white/50">{o.baseCity} · {o.bikeCount} bikes</p>
                {typeof o.averageRating === "number" && o.reviewCount > 0 && (
                  <p className="mt-1 flex items-center gap-1 text-xs text-white/40">
                    <Star className="h-3.5 w-3.5 text-amber-300" /> {o.averageRating.toFixed(1)}
                  </p>
                )}
              </div>
              <Button asChild size="sm" variant="outline">
                <Link href={`/admin/bikes/${o.id}`}>Review</Link>
              </Button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
