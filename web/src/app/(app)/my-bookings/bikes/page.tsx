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
import { getRefundQuote } from "@/lib/api/finance";
import { cancelToastMessage, formatRefundStatus, isConfirmedRefund } from "@/lib/refund-status";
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
  const [cancellingIds, setCancellingIds] = useState<Set<string>>(new Set());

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

  const onCancel = async (b: BikeBooking) => {
    if (cancellingIds.has(b.id)) return;
    try {
      let confirmMsg = "Cancel this booking?";
      try {
        const quote = await getRefundQuote("BIKE", b.id);
        const q = quote.data;
        if (q) {
          const refundable = Number(q.refundableAmount ?? 0);
          if (refundable <= 0) {
            confirmMsg = `Cancel this booking?\n\nEstimated refund: none.\n${q.policyNote ?? ""}`;
          } else {
            confirmMsg = `Cancel this booking?\n\nEstimated refund: ${q.currency} ${q.refundableAmount}\n${q.policyNote ?? ""}`;
          }
        }
      } catch {
        confirmMsg = "Cancel this booking? Refund follows the rental policy and is confirmed by the payment provider.";
      }
      const reason = prompt("Cancellation reason (optional)") ?? undefined;
      if (!confirm(confirmMsg)) return;
      setCancellingIds((prev) => new Set(prev).add(b.id));
      try {
        const res = await cancelMyBikeBooking(b.id, reason);
        toast.success(cancelToastMessage(res.data ?? {}));
        await refetch();
      } finally {
        setCancellingIds((prev) => {
          const next = new Set(prev);
          next.delete(b.id);
          return next;
        });
      }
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
                  {b.refundStatus && (
                    <p className="mt-2 text-xs text-text-secondary">
                      Refund: {formatRefundStatus(b.refundStatus)}
                      {b.refundAmount != null && Number(b.refundAmount) > 0
                        ? ` · ${b.currency} ${b.refundAmount}`
                        : ""}
                      {isConfirmedRefund(b.refundStatus) ? " (confirmed)" : ""}
                      {b.refundPolicyNote ? ` — ${b.refundPolicyNote}` : ""}
                    </p>
                  )}
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[b.status]}`}>
                  {BIKE_BOOKING_STATUS_LABEL[b.status]}
                </span>
              </div>
              {(b.status === "CONFIRMED" || b.status === "REQUESTED") && tab === "upcoming" && (
                <Button
                  size="sm"
                  variant="outline"
                  className="mt-3"
                  disabled={cancellingIds.has(b.id)}
                  onClick={() => onCancel(b)}
                >
                  {cancellingIds.has(b.id) ? "Cancelling…" : "Cancel"}
                </Button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
