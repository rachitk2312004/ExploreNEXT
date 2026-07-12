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
  cancelMyBusBooking,
  myBusBookings,
  BUS_BOOKING_STATUS_LABEL,
  type BusBooking,
  type BusBookingStatus,
} from "@/lib/api/buses";
import { getRefundQuote } from "@/lib/api/finance";
import { cancelToastMessage, formatRefundStatus, isConfirmedRefund } from "@/lib/refund-status";
import { cn } from "@/lib/utils";
import { Bus, Search } from "lucide-react";

type Tab = "upcoming" | "past" | "cancelled";

const STATUS_STYLES: Record<BusBookingStatus, string> = {
  REQUESTED: "bg-amber-500/15 text-amber-300",
  CONFIRMED: "bg-blue-500/15 text-blue-300",
  BOARDED: "bg-purple-500/15 text-purple-300",
  COMPLETED: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
};

const CANCELLED = new Set<BusBookingStatus>(["CANCELLED", "REFUNDED"]);

function classify(b: BusBooking): Tab {
  if (CANCELLED.has(b.status)) return "cancelled";
  if (b.status === "COMPLETED") return "past";
  const now = Date.now();
  if (new Date(b.departureAt).getTime() < now && b.status !== "BOARDED") return "past";
  return "upcoming";
}

export default function MyBusBookingsPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [tab, setTab] = useState<Tab>("upcoming");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [cancellingIds, setCancellingIds] = useState<Set<string>>(new Set());

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["my-bus-bookings", page],
    queryFn: () => myBusBookings(page, 20),
    enabled: isAuthenticated,
  });

  const bookings: BusBooking[] = data?.data?.content ?? [];

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return bookings
      .filter((b) => classify(b) === tab)
      .filter(
        (b) =>
          !q ||
          b.origin.toLowerCase().includes(q) ||
          b.destination.toLowerCase().includes(q) ||
          (b.operatorName?.toLowerCase().includes(q) ?? false)
      );
  }, [bookings, tab, search]);

  const onCancel = async (b: BusBooking) => {
    if (cancellingIds.has(b.id)) return;
    try {
      let confirmMsg = "Cancel this booking?";
      try {
        const quote = await getRefundQuote("BUS", b.id);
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
        confirmMsg = "Cancel this booking? Refund follows the bus policy and is confirmed by the payment provider.";
      }
      const reason = prompt("Cancellation reason (optional)") ?? undefined;
      if (!confirm(confirmMsg)) return;
      setCancellingIds((prev) => new Set(prev).add(b.id));
      try {
        const res = await cancelMyBusBooking(b.id, reason);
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
      <h1 className="font-display text-2xl font-semibold text-primary">My bus bookings</h1>
      <p className="text-text-secondary">Track upcoming trips, past journeys, and cancellations.</p>

      <div className="mt-6 flex flex-wrap gap-2">
        {(["upcoming", "past", "cancelled"] as Tab[]).map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={cn(
              "rounded-full px-4 py-2 text-sm font-medium capitalize transition",
              tab === t ? "bg-primary/20 text-primary" : "bg-white/5 text-text-secondary hover:text-text-primary"
            )}
          >
            {t}
          </button>
        ))}
      </div>

      <div className="relative mt-4 max-w-md">
        <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-text-muted" />
        <Input className="pl-9" placeholder="Search by route or operator…" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {isLoading ? (
        <p className="mt-8 text-text-secondary">Loading bookings…</p>
      ) : filtered.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-dashed border-white/15 p-10 text-center">
          <Bus className="mx-auto h-10 w-10 text-text-muted" />
          <p className="mt-3 text-text-secondary">No {tab} bookings.</p>
          <Button asChild className="mt-4"><Link href="/buses">Book a bus</Link></Button>
        </div>
      ) : (
        <div className="mt-6 space-y-4">
          {filtered.map((b) => (
            <div key={b.id} className="rounded-2xl border border-white/10 bg-white/5 p-5">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <p className="font-medium text-text-primary">{b.origin} → {b.destination}</p>
                  <p className="mt-1 text-sm text-text-secondary">
                    {b.operatorName} · {new Date(b.departureAt).toLocaleString()} · {formatInr(b.totalAmount)}
                  </p>
                  <p className="mt-1 text-xs text-text-muted">
                    Seats: {(b.seats ?? []).map((s) => s.seatNumber).join(", ")}
                    {b.boardingPoint && ` · Board: ${b.boardingPoint}`}
                  </p>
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
                  {BUS_BOOKING_STATUS_LABEL[b.status]}
                </span>
              </div>
              {["REQUESTED", "CONFIRMED"].includes(b.status) && (
                <Button
                  size="sm"
                  className="mt-3 bg-danger hover:bg-danger/90"
                  disabled={cancellingIds.has(b.id)}
                  onClick={() => onCancel(b)}
                >
                  {cancellingIds.has(b.id) ? "Cancelling…" : "Cancel booking"}
                </Button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
