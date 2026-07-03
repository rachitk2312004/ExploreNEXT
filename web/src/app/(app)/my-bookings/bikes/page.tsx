"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { useAuthStore } from "@/store/auth-store";
import {
  cancelMyBikeBooking,
  myBikeBookings,
  BIKE_BOOKING_STATUS_LABEL,
  type BikeBooking,
  type BikeBookingStatus,
} from "@/lib/api/bikes";
import { cn } from "@/lib/utils";
import { Bike, Search } from "lucide-react";

type Tab = "upcoming" | "past" | "cancelled";

const STATUS_STYLES: Record<BikeBookingStatus, string> = {
  REQUESTED: "bg-amber-500/15 text-amber-300",
  CONFIRMED: "bg-blue-500/15 text-blue-300",
  PICKED_UP: "bg-purple-500/15 text-purple-300",
  RETURNED: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
};

const CANCELLED = new Set<BikeBookingStatus>(["CANCELLED", "REFUNDED"]);

function classify(b: BikeBooking): Tab {
  if (CANCELLED.has(b.status)) return "cancelled";
  if (b.status === "RETURNED") return "past";
  if (new Date(b.returnAt).getTime() < Date.now() && b.status !== "PICKED_UP") return "past";
  return "upcoming";
}

export default function MyBikeBookingsPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [tab, setTab] = useState<Tab>("upcoming");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["my-bike-bookings", page],
    queryFn: () => myBikeBookings(page, 20),
    enabled: isAuthenticated,
  });

  const bookings: BikeBooking[] = data?.data?.content ?? [];

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return bookings
      .filter((b) => classify(b) === tab)
      .filter((b) => !q || b.bikeName.toLowerCase().includes(q) || b.operatorName.toLowerCase().includes(q));
  }, [bookings, tab, search]);

  const onCancel = async (id: string) => {
    const reason = prompt("Cancellation reason (optional)") ?? undefined;
    try {
      await cancelMyBikeBooking(id, reason);
      toast.success("Booking cancelled");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not cancel"));
    }
  };

  return (
    <div className="mx-auto max-w-4xl pb-12">
      <h1 className="font-display text-2xl font-semibold text-primary">My bike bookings</h1>

      <div className="mt-4 flex flex-wrap gap-2">
        {(["upcoming", "past", "cancelled"] as Tab[]).map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={cn(
              "rounded-full px-4 py-2 text-sm capitalize",
              tab === t ? "bg-primary/20 text-primary" : "bg-white/5 text-text-secondary"
            )}
          >
            {t}
          </button>
        ))}
      </div>

      <div className="relative mt-4 max-w-md">
        <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-text-muted" />
        <Input className="pl-9" placeholder="Search…" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {isLoading ? (
        <p className="mt-6 text-text-secondary">Loading…</p>
      ) : filtered.length === 0 ? (
        <div className="mt-10 text-center">
          <Bike className="mx-auto h-10 w-10 text-text-muted" />
          <p className="mt-3 text-text-secondary">No {tab} bookings.</p>
          <Button asChild className="mt-4"><Link href="/bikes">Find a bike</Link></Button>
        </div>
      ) : (
        <div className="mt-6 space-y-4">
          {filtered.map((b) => (
            <div key={b.id} className="rounded-2xl border border-white/10 bg-white/5 p-4">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <p className="font-medium text-text-primary">{b.bikeName}</p>
                  <p className="text-sm text-text-secondary">{b.operatorName}</p>
                  <p className="mt-1 text-xs text-text-muted">
                    {new Date(b.pickupAt).toLocaleString()} → {new Date(b.returnAt).toLocaleString()}
                  </p>
                  <p className="mt-1 text-sm font-medium text-text-primary">{formatInr(b.totalAmount)}</p>
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[b.status]}`}>
                  {BIKE_BOOKING_STATUS_LABEL[b.status]}
                </span>
              </div>
              {(b.status === "CONFIRMED" || b.status === "REQUESTED") && tab === "upcoming" && (
                <Button size="sm" variant="outline" className="mt-3" onClick={() => onCancel(b.id)}>Cancel</Button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
