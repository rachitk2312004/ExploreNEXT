"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { adminListHouses, houseTypeLabel, type House } from "@/lib/api/houses";
import { formatInr } from "@/lib/trips/format";
import type { PropertyStatus } from "@/lib/api/hotels";
import { cn } from "@/lib/utils";
import { Search, Star } from "lucide-react";

type Tab = "PENDING" | "APPROVED" | "REJECTED" | "SUSPENDED";

const TABS: { id: Tab; label: string }[] = [
  { id: "PENDING", label: "Pending / Under review" },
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

export default function AdminHousesPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const [tab, setTab] = useState<Tab>("PENDING");
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");

  const { data, isLoading, isError } = useQuery({
    queryKey: ["admin-houses", tab, page],
    queryFn: () => adminListHouses(tab, page, 20),
    enabled: isAdmin,
  });

  const result = data?.data;
  const houses: House[] = result?.content ?? [];

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return houses;
    return houses.filter(
      (h) => h.name.toLowerCase().includes(q) || h.city.toLowerCase().includes(q) || h.partnerId.toLowerCase().includes(q)
    );
  }, [houses, search]);

  const changeTab = (t: Tab) => {
    setTab(t);
    setPage(0);
  };

  return (
    <div className="mx-auto max-w-6xl">
      <h1 className="font-display text-2xl font-bold text-white">Homestay moderation</h1>
      <p className="mt-1 text-sm text-white/50">Review, approve, and manage partner homestays.</p>

      <div className="mt-6 flex flex-wrap gap-2">
        {TABS.map((t) => (
          <button
            key={t.id}
            onClick={() => changeTab(t.id)}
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
        <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-white/30" />
        <Input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search by name, city, or partner ID"
          className="pl-10"
        />
      </div>

      <div className="mt-6 overflow-hidden rounded-2xl border border-white/8 bg-[#111827]/60">
        {isLoading ? (
          <div className="space-y-2 p-4">
            {Array.from({ length: 5 }).map((_, i) => (
              <div key={i} className="h-12 animate-pulse rounded-lg bg-white/5" />
            ))}
          </div>
        ) : isError ? (
          <p className="p-6 text-sm text-red-300">Failed to load homestays.</p>
        ) : filtered.length === 0 ? (
          <p className="p-8 text-center text-sm text-white/50">No homestays in this category.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-white/8 text-left text-xs uppercase tracking-wide text-white/40">
                  <th className="px-4 py-3">Property</th>
                  <th className="px-4 py-3">City</th>
                  <th className="px-4 py-3">Type</th>
                  <th className="px-4 py-3">Price</th>
                  <th className="px-4 py-3">Rating</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Created</th>
                  <th className="px-4 py-3" />
                </tr>
              </thead>
              <tbody>
                {filtered.map((h) => (
                  <tr key={h.id} className="border-b border-white/5 text-white/80 hover:bg-white/[0.03]">
                    <td className="px-4 py-3">
                      <div className="font-medium text-white">{h.name}</div>
                      <div className="text-[11px] text-white/35">Partner {h.partnerId.slice(0, 8)}…</div>
                    </td>
                    <td className="px-4 py-3">{h.city}</td>
                    <td className="px-4 py-3">{houseTypeLabel(h.houseType)}</td>
                    <td className="px-4 py-3">{formatInr(Number(h.basePrice))}</td>
                    <td className="px-4 py-3">
                      {typeof h.averageRating === "number" && h.reviewCount > 0 ? (
                        <span className="flex items-center gap-1">
                          <Star className="h-3.5 w-3.5 text-amber-300" /> {h.averageRating.toFixed(1)}
                        </span>
                      ) : (
                        "—"
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <span className={cn("rounded-full px-2.5 py-1 text-xs font-medium", STATUS_STYLES[h.status])}>
                        {h.status}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-white/50">
                      {h.createdAt ? new Date(h.createdAt).toLocaleDateString() : "—"}
                    </td>
                    <td className="px-4 py-3 text-right">
                      <Button asChild size="sm" variant="outline">
                        <Link href={`/admin/houses/${h.id}`}>Review</Link>
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {result && result.totalPages > 1 && (
        <div className="mt-6 flex items-center justify-center gap-3">
          <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </Button>
          <span className="text-xs text-white/50">
            Page {page + 1} of {result.totalPages}
          </span>
          <Button size="sm" variant="outline" disabled={result.last} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}
    </div>
  );
}
