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
  cancelMyTaxiBooking,
  myTaxiBookings,
  RIDE_STATUS_LABEL,
  labelize,
  type RideStatus,
  type TaxiBooking,
} from "@/lib/api/taxis";
import { getRefundQuote } from "@/lib/api/finance";
import { cancelToastMessage, formatRefundStatus, isConfirmedRefund } from "@/lib/refund-status";
import { cn } from "@/lib/utils";
import { Car, Search } from "lucide-react";

type Tab = "upcoming" | "past" | "cancelled";

const STATUS_STYLES: Record<RideStatus, string> = {
  REQUESTED: "bg-amber-500/15 text-amber-300",
  ACCEPTED: "bg-blue-500/15 text-blue-300",
  DRIVER_ASSIGNED: "bg-indigo-500/15 text-indigo-300",
  DRIVER_ARRIVING: "bg-purple-500/15 text-purple-300",
  RIDE_STARTED: "bg-emerald-500/15 text-emerald-300",
  RIDE_COMPLETED: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
};

const CANCELLED = new Set<RideStatus>(["CANCELLED", "REFUNDED"]);

function classify(b: TaxiBooking): Tab {
  if (CANCELLED.has(b.status)) return "cancelled";
  if (b.status === "RIDE_COMPLETED") return "past";
  const now = Date.now();
  if (new Date(b.scheduledAt).getTime() < now && b.status !== "RIDE_STARTED") return "past";
  return "upcoming";
}

export default function MyTaxiBookingsPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [tab, setTab] = useState<Tab>("upcoming");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [cancellingIds, setCancellingIds] = useState<Set<string>>(new Set());

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["my-taxi-bookings", page],
    queryFn: () => myTaxiBookings(page, 20),
    enabled: isAuthenticated,
  });

  const rides: TaxiBooking[] = data?.data?.content ?? [];

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return rides
      .filter((r) => classify(r) === tab)
      .filter(
        (r) =>
          !q ||
          r.pickupAddress.toLowerCase().includes(q) ||
          (r.destinationAddress?.toLowerCase().includes(q) ?? false) ||
          (r.operatorName?.toLowerCase().includes(q) ?? false)
      );
  }, [rides, tab, search]);

  const onCancel = async (r: TaxiBooking) => {
    if (cancellingIds.has(r.id)) return;
    try {
      let confirmMsg = "Cancel this ride?";
      try {
        const quote = await getRefundQuote("TAXI", r.id);
        const q = quote.data;
        if (q) {
          const refundable = Number(q.refundableAmount ?? 0);
          if (refundable <= 0) {
            confirmMsg = `Cancel this ride?\n\nEstimated refund: none.\n${q.policyNote ?? ""}`;
          } else {
            confirmMsg = `Cancel this ride?\n\nEstimated refund: ${q.currency} ${q.refundableAmount}\n${q.policyNote ?? ""}`;
          }
        }
      } catch {
        confirmMsg = "Cancel this ride? Refund follows the taxi policy and is confirmed by the payment provider.";
      }
      const reason = prompt("Cancellation reason (optional)") ?? undefined;
      if (!confirm(confirmMsg)) return;
      setCancellingIds((prev) => new Set(prev).add(r.id));
      try {
        const res = await cancelMyTaxiBooking(r.id, reason);
        toast.success(cancelToastMessage(res.data ?? {}));
        await refetch();
      } finally {
        setCancellingIds((prev) => {
          const next = new Set(prev);
          next.delete(r.id);
          return next;
        });
      }
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not cancel"));
    }
  };

  return (
    <div className="mx-auto max-w-4xl pb-12">
      <h1 className="font-display text-2xl font-semibold text-primary">My taxi rides</h1>
      <p className="text-text-secondary">Track upcoming trips, past rides, and cancellations.</p>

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
        <Input className="pl-9" placeholder="Search by address or operator…" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {isLoading ? (
        <p className="mt-8 text-text-secondary">Loading rides…</p>
      ) : filtered.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-dashed border-white/15 p-10 text-center">
          <Car className="mx-auto h-10 w-10 text-text-muted" />
          <p className="mt-3 text-text-secondary">No {tab} rides.</p>
          <Button asChild className="mt-4">
            <Link href="/taxis">Book a taxi</Link>
          </Button>
        </div>
      ) : (
        <div className="mt-6 space-y-4">
          {filtered.map((r) => (
            <div key={r.id} className="rounded-2xl border border-white/10 bg-white/5 p-5">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <p className="font-medium text-text-primary">{labelize(r.serviceType)}</p>
                  <p className="mt-1 text-sm text-text-secondary">
                    {r.pickupAddress}
                    {r.destinationAddress && ` → ${r.destinationAddress}`}
                  </p>
                  <p className="mt-1 text-xs text-text-muted">
                    {r.operatorName} · {new Date(r.scheduledAt).toLocaleString()} · {formatInr(r.totalAmount)}
                  </p>
                  {r.driverName && (
                    <p className="mt-1 text-xs text-text-secondary">
                      Driver: {r.driverName}
                      {r.driverPhone && ` · ${r.driverPhone}`}
                      {r.vehicleName && ` · ${r.vehicleName}`}
                    </p>
                  )}
                  {r.refundStatus && (
                    <p className="mt-2 text-xs text-text-secondary">
                      Refund: {formatRefundStatus(r.refundStatus)}
                      {r.refundAmount != null && Number(r.refundAmount) > 0
                        ? ` · ${r.currency} ${r.refundAmount}`
                        : ""}
                      {isConfirmedRefund(r.refundStatus) ? " (confirmed)" : ""}
                      {r.refundPolicyNote ? ` — ${r.refundPolicyNote}` : ""}
                    </p>
                  )}
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[r.status]}`}>
                  {RIDE_STATUS_LABEL[r.status]}
                </span>
              </div>
              {["REQUESTED", "ACCEPTED", "DRIVER_ASSIGNED", "DRIVER_ARRIVING"].includes(r.status) && (
                <Button
                  size="sm"
                  variant="outline"
                  className="mt-3"
                  disabled={cancellingIds.has(r.id)}
                  onClick={() => onCancel(r)}
                >
                  {cancellingIds.has(r.id) ? "Cancelling…" : "Cancel ride"}
                </Button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
