"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import {
  cancelPartnerHouseBooking,
  checkInHouseBooking,
  checkOutHouseBooking,
  confirmHouseBooking,
  partnerHouseBookings,
  type HouseBooking,
} from "@/lib/api/houses";
import type { HotelBookingStatus } from "@/lib/api/hotels";

const STATUS_STYLES: Record<HotelBookingStatus, string> = {
  PENDING: "bg-amber-500/15 text-amber-300",
  CONFIRMED: "bg-emerald-500/15 text-emerald-300",
  CHECKED_IN: "bg-cyan-500/15 text-cyan-300",
  CHECKED_OUT: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
  EXPIRED: "bg-white/10 text-text-muted",
};

export function HouseBookingsManager() {
  const [page, setPage] = useState(0);
  const { data, isLoading, refetch } = useQuery({
    queryKey: ["partner-house-bookings", page],
    queryFn: () => partnerHouseBookings(page, 20),
  });

  const result = data?.data;
  const bookings: HouseBooking[] = result?.content ?? [];

  const act = async (fn: () => Promise<unknown>, msg: string) => {
    try {
      await fn();
      toast.success(msg);
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Action failed"));
    }
  };

  if (isLoading) return <p className="text-sm text-text-secondary">Loading bookings…</p>;
  if (bookings.length === 0) return <p className="text-sm text-text-secondary">No bookings yet.</p>;

  return (
    <div className="space-y-3">
      {bookings.map((b) => (
        <div key={b.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <div className="flex items-center gap-2">
                <h4 className="font-semibold text-text-primary">{b.houseName ?? "Property"}</h4>
                <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-medium ${STATUS_STYLES[b.status]}`}>
                  {b.status.replace("_", " ")}
                </span>
              </div>
              <p className="mt-1 text-xs text-text-secondary">
                {b.guestName ? `${b.guestName} · ` : ""}
                {b.checkIn} → {b.checkOut} · {b.nights} night(s) · {b.guestCount} guest(s)
              </p>
              <p className="mt-1 text-sm font-semibold text-text-primary">{formatInr(Number(b.pricing?.total))}</p>
            </div>
            <div className="flex flex-wrap gap-2">
              {b.status === "PENDING" && (
                <Button size="sm" onClick={() => act(() => confirmHouseBooking(b.id), "Booking confirmed")}>
                  Confirm
                </Button>
              )}
              {b.status === "CONFIRMED" && (
                <Button size="sm" onClick={() => act(() => checkInHouseBooking(b.id), "Checked in")}>
                  Check in
                </Button>
              )}
              {b.status === "CHECKED_IN" && (
                <Button size="sm" onClick={() => act(() => checkOutHouseBooking(b.id), "Checked out")}>
                  Check out
                </Button>
              )}
              {(b.status === "PENDING" || b.status === "CONFIRMED") && (
                <Button
                  size="sm"
                  variant="ghost"
                  onClick={() => {
                    const reason = prompt("Cancellation reason (optional)") ?? undefined;
                    act(() => cancelPartnerHouseBooking(b.id, reason), "Booking cancelled");
                  }}
                >
                  Cancel
                </Button>
              )}
            </div>
          </div>
        </div>
      ))}

      {result && result.totalPages > 1 && (
        <div className="flex items-center justify-center gap-3 pt-2">
          <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </Button>
          <span className="text-xs text-text-secondary">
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
