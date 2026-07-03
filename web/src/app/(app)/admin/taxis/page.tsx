"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { adminListTaxis, type TaxiOperator } from "@/lib/api/taxis";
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

export default function AdminTaxisPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const [tab, setTab] = useState<Tab>("PENDING");
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");

  const { data, isLoading, isError } = useQuery({
    queryKey: ["admin-taxis", tab, page],
    queryFn: () => adminListTaxis(tab, page, 20),
    enabled: isAdmin,
  });

  const result = data?.data;
  const operators: TaxiOperator[] = result?.content ?? [];

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return operators;
    return operators.filter(
      (o) => o.name.toLowerCase().includes(q) || o.baseCity.toLowerCase().includes(q) || o.partnerId.toLowerCase().includes(q)
    );
  }, [operators, search]);

  return (
    <div className="mx-auto max-w-6xl">
      <h1 className="font-display text-2xl font-bold text-white">Taxi moderation</h1>
      <p className="mt-1 text-sm text-white/50">Review, approve, and manage taxi operators.</p>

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
        <Input
          className="border-white/10 bg-white/5 pl-9 text-white"
          placeholder="Search operators…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {isLoading ? (
        <p className="mt-8 text-white/50">Loading…</p>
      ) : isError ? (
        <p className="mt-8 text-red-300">Failed to load operators.</p>
      ) : filtered.length === 0 ? (
        <p className="mt-8 text-white/50">No operators in this tab.</p>
      ) : (
        <div className="mt-6 overflow-x-auto rounded-xl border border-white/10">
          <table className="w-full min-w-[640px] text-left text-sm">
            <thead className="border-b border-white/10 bg-white/5 text-white/50">
              <tr>
                <th className="px-4 py-3">Operator</th>
                <th className="px-4 py-3">City</th>
                <th className="px-4 py-3">Fleet</th>
                <th className="px-4 py-3">Rating</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3" />
              </tr>
            </thead>
            <tbody>
              {filtered.map((o) => (
                <tr key={o.id} className="border-b border-white/5 hover:bg-white/5">
                  <td className="px-4 py-3 font-medium text-white">{o.name}</td>
                  <td className="px-4 py-3 text-white/70">{o.baseCity}</td>
                  <td className="px-4 py-3 text-white/70">
                    {o.vehicleCount} vehicles · {o.driverCount} drivers
                  </td>
                  <td className="px-4 py-3 text-white/70">
                    {typeof o.averageRating === "number" ? (
                      <span className="flex items-center gap-1">
                        <Star className="h-3.5 w-3.5 text-amber-300" /> {o.averageRating.toFixed(1)}
                      </span>
                    ) : (
                      "—"
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <span className={`rounded-full px-2 py-0.5 text-xs ${STATUS_STYLES[o.status]}`}>{o.status}</span>
                  </td>
                  <td className="px-4 py-3 text-right">
                    <Button asChild size="sm" variant="outline">
                      <Link href={`/admin/taxis/${o.id}`}>Review</Link>
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {result && result.totalPages > 1 && (
        <div className="mt-4 flex justify-center gap-2">
          <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </Button>
          <Button variant="outline" size="sm" disabled={result.last} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}
    </div>
  );
}
