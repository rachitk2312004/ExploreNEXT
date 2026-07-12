"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  BUS_BOOKING_STATUS_LABEL,
  boardBusBooking,
  completeBusBooking,
  partnerBusBookings,
  type BusBooking,
  type BusBookingStatus,
} from "@/lib/api/buses";
import { formatInr } from "@/lib/trips/format";

const STATUS_STYLES: Record<BusBookingStatus, string> = {
  REQUESTED: "bg-amber-500/15 text-amber-300",
  CONFIRMED: "bg-blue-500/15 text-blue-300",
  BOARDED: "bg-purple-500/15 text-purple-300",
  COMPLETED: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
};

interface Props {
  operatorId: string;
}

export function BookingsManager({ operatorId }: Props) {
  const [busy, setBusy] = useState(false);
  const [page, setPage] = useState(0);

  const { data, refetch, isLoading } = useQuery({
    queryKey: ["partner-bus-bookings", page],
    queryFn: () => partnerBusBookings(page, 50),
  });

  const result = data?.data;
  const allBookings: BusBooking[] = result?.content ?? [];
  const bookings = allBookings.filter((b) => b.operatorId === operatorId);

  const act = async (fn: () => Promise<unknown>, msg: string) => {
    setBusy(true);
    try {
      await fn();
      toast.success(msg);
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Action failed"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      <h3 className="font-semibold text-text-primary">Bookings ({bookings.length})</h3>
      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading bookings…</p>
      ) : bookings.length === 0 ? (
        <p className="mt-4 text-sm text-text-secondary">No bookings yet.</p>
      ) : (
        <div className="mt-4 space-y-4">
          {bookings.map((b) => (
            <div key={b.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <p className="font-medium text-text-primary">{b.origin} → {b.destination}</p>
                  <p className="mt-1 text-sm text-text-secondary">
                    {new Date(b.departureAt).toLocaleString()} · {b.passengerCount} passenger(s) · {formatInr(b.totalAmount)}
                  </p>
                  <p className="mt-1 text-xs text-text-muted">
                    Seats: {(b.seats ?? []).map((s) => s.seatNumber).join(", ")}
                    {b.guestName && ` · ${b.guestName}`}
                    {b.guestPhone ? (
                      <>
                        {" · "}
                        <a href={`tel:${b.guestPhone}`} className="text-accent underline-offset-2 hover:underline">
                          {b.guestPhone}
                        </a>
                      </>
                    ) : null}
                  </p>
                  {b.boardingPoint && (
                    <p className="mt-1 text-xs text-text-secondary">Board: {b.boardingPoint}{b.droppingPoint && ` · Drop: ${b.droppingPoint}`}</p>
                  )}
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[b.status]}`}>
                  {BUS_BOOKING_STATUS_LABEL[b.status]}
                </span>
              </div>
              <div className="mt-3 flex flex-wrap gap-2">
                {(b.status === "CONFIRMED" || b.status === "REQUESTED") && (
                  <Button size="sm" disabled={busy} onClick={() => act(() => boardBusBooking(b.id), "Marked boarded")}>
                    Mark boarded
                  </Button>
                )}
                {b.status === "BOARDED" && (
                  <Button size="sm" disabled={busy} onClick={() => act(() => completeBusBooking(b.id), "Trip completed")}>
                    Complete
                  </Button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {result && result.totalPages > 1 && (
        <div className="mt-4 flex justify-center gap-2">
          <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Previous</Button>
          <Button size="sm" variant="outline" disabled={result.last} onClick={() => setPage((p) => p + 1)}>Next</Button>
        </div>
      )}
    </div>
  );
}
