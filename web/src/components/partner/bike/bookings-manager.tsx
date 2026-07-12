"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  BIKE_BOOKING_STATUS_LABEL,
  partnerBikeBookings,
  pickupBikeBooking,
  returnBikeBooking,
  type BikeBooking,
  type BikeBookingStatus,
} from "@/lib/api/bikes";
import { formatInr } from "@/lib/trips/format";

const STATUS_STYLES: Record<BikeBookingStatus, string> = {
  REQUESTED: "bg-amber-500/15 text-amber-300",
  CONFIRMED: "bg-blue-500/15 text-blue-300",
  PICKED_UP: "bg-purple-500/15 text-purple-300",
  RETURNED: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
};

interface Props {
  operatorId: string;
}

export function BookingsManager({ operatorId }: Props) {
  const [busy, setBusy] = useState(false);
  const [page, setPage] = useState(0);
  const [odometer, setOdometer] = useState("");
  const [fuelLevel, setFuelLevel] = useState("FULL");

  const { data, refetch, isLoading } = useQuery({
    queryKey: ["partner-bike-bookings", page],
    queryFn: () => partnerBikeBookings(page, 50),
  });

  const result = data?.data;
  const bookings = (result?.content ?? []).filter((b) => b.operatorId === operatorId);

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
            <BookingCard
              key={b.id}
              booking={b}
              busy={busy}
              odometer={odometer}
              fuelLevel={fuelLevel}
              onOdometer={setOdometer}
              onFuel={setFuelLevel}
              onPickup={() =>
                act(
                  () =>
                    pickupBikeBooking(b.id, {
                      odometer: odometer ? Number(odometer) : undefined,
                      fuelLevel,
                    }),
                  "Pickup recorded"
                )
              }
              onReturn={() =>
                act(
                  () =>
                    returnBikeBooking(b.id, {
                      inspection: {
                        odometer: odometer ? Number(odometer) : undefined,
                        fuelLevel,
                      },
                    }),
                  "Return completed"
                )
              }
            />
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

function BookingCard({
  booking: b,
  busy,
  odometer,
  fuelLevel,
  onOdometer,
  onFuel,
  onPickup,
  onReturn,
}: {
  booking: BikeBooking;
  busy: boolean;
  odometer: string;
  fuelLevel: string;
  onOdometer: (v: string) => void;
  onFuel: (v: string) => void;
  onPickup: () => void;
  onReturn: () => void;
}) {
  const showInspection = b.status === "CONFIRMED" || b.status === "PICKED_UP";

  return (
    <div className="rounded-xl border border-white/10 bg-white/5 p-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <p className="font-medium text-text-primary">{b.bikeName}</p>
          <p className="mt-1 text-sm text-text-secondary">
            {new Date(b.pickupAt).toLocaleString()} → {new Date(b.returnAt).toLocaleString()}
          </p>
          <p className="mt-1 text-xs text-text-muted">
            {b.guestName && `${b.guestName} · `}
            {b.guestPhone ? (
              <a href={`tel:${b.guestPhone}`} className="text-accent underline-offset-2 hover:underline">
                {b.guestPhone}
              </a>
            ) : null}
            {b.guestPhone ? " · " : null}
            {formatInr(b.totalAmount)}
          </p>
        </div>
        <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[b.status]}`}>
          {BIKE_BOOKING_STATUS_LABEL[b.status]}
        </span>
      </div>

      {showInspection && (
        <div className="mt-3 grid gap-2 sm:grid-cols-2">
          <Input placeholder="Odometer" value={odometer} onChange={(e) => onOdometer(e.target.value)} />
          <Input placeholder="Fuel level" value={fuelLevel} onChange={(e) => onFuel(e.target.value)} />
        </div>
      )}

      <div className="mt-3 flex flex-wrap gap-2">
        {b.status === "CONFIRMED" && (
          <Button size="sm" disabled={busy} onClick={onPickup}>Record pickup</Button>
        )}
        {b.status === "PICKED_UP" && (
          <Button size="sm" disabled={busy} onClick={onReturn}>Complete return</Button>
        )}
      </div>
    </div>
  );
}
