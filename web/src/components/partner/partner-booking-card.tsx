"use client";

import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ChevronDown, ChevronUp } from "lucide-react";
import type { PartnerBookingRow } from "@/lib/api/bookings";
import { updatePartnerBookingStatus } from "@/lib/api/partner";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const STATUS_STYLES: Record<string, string> = {
  PENDING: "bg-warning/15 text-warning",
  CONFIRMED: "bg-accent/15 text-accent",
  CHECKED_IN: "bg-blue-500/15 text-blue-400",
  CHECKED_OUT: "bg-success/15 text-success",
  COMPLETED: "bg-success/15 text-success",
  CANCELLED: "bg-border text-text-secondary",
};

export function PartnerBookingCard({
  booking,
  onUpdated,
}: {
  booking: PartnerBookingRow;
  onUpdated?: () => void;
}) {
  const [open, setOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ status, reason }: { status: string; reason?: string }) =>
      updatePartnerBookingStatus(booking.id, status, reason),
    onSuccess: () => {
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ["partner-bookings"] });
      void queryClient.invalidateQueries({ queryKey: ["partner-dashboard"] });
      onUpdated?.();
    },
    onError: (e: unknown) => setError(getApiErrorMessage(e, "Action failed")),
  });

  const act = (status: string) => mutation.mutate({ status });

  return (
    <article className="card-tactile overflow-hidden">
      <button
        type="button"
        className="flex w-full items-center gap-4 p-4 text-left"
        onClick={() => setOpen(!open)}
      >
        <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-primary/10 font-semibold text-primary">
          {booking.guestInitials}
        </div>
        <div className="min-w-0 flex-1">
          <p className="font-semibold text-primary">{booking.guestName}</p>
          <p className="text-xs text-text-secondary">
            #{booking.id.slice(0, 8)} · {booking.checkIn} → {booking.checkOut}
          </p>
        </div>
        <p className="font-mono-data font-semibold text-primary">{formatInr(booking.totalAmount)}</p>
        <span
          className={cn(
            "rounded-full px-2.5 py-0.5 text-xs font-medium",
            STATUS_STYLES[booking.status] ?? STATUS_STYLES.PENDING
          )}
        >
          {booking.status.replace(/_/g, " ")}
        </span>
        {open ? <ChevronUp className="h-5 w-5" /> : <ChevronDown className="h-5 w-5 text-text-secondary" />}
      </button>
      {open && (
        <div className="border-t border-border bg-background/50 px-4 py-4 text-sm">
          <p>
            <span className="text-text-secondary">Listing:</span> {booking.inventoryName}
          </p>
          <p className="mt-1">
            <span className="text-text-secondary">Payment:</span> {booking.paymentStatus}
          </p>
          {booking.specialRequests && (
            <p className="mt-2 rounded-lg bg-surface p-2 text-text-secondary">{booking.specialRequests}</p>
          )}
          {error && <p className="mt-2 text-xs text-danger">{error}</p>}
          <div className="mt-4 flex flex-wrap gap-2">
            {booking.status === "PENDING" && (
              <>
                <Button size="sm" disabled={mutation.isPending} onClick={() => act("CONFIRMED")}>
                  Confirm
                </Button>
                <Button size="sm" variant="outline" disabled={mutation.isPending} onClick={() => act("CANCELLED")}>
                  Cancel
                </Button>
              </>
            )}
            {booking.status === "CONFIRMED" && (
              <Button size="sm" disabled={mutation.isPending} onClick={() => act("CHECKED_IN")}>
                Check in
              </Button>
            )}
            {booking.status === "CHECKED_IN" && (
              <Button size="sm" disabled={mutation.isPending} onClick={() => act("CHECKED_OUT")}>
                Check out
              </Button>
            )}
          </div>
        </div>
      )}
    </article>
  );
}
