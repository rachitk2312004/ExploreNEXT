"use client";

import { useState } from "react";
import { ChevronDown, ChevronUp } from "lucide-react";
import type { PartnerBookingRow } from "@/lib/api/bookings";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const STATUS_STYLES: Record<string, string> = {
  PENDING: "bg-warning/15 text-warning",
  CONFIRMED: "bg-accent/15 text-accent",
  COMPLETED: "bg-success/15 text-success",
  CANCELLED: "bg-border text-text-secondary",
};

export function PartnerBookingCard({
  booking,
  onAction,
}: {
  booking: PartnerBookingRow;
  onAction?: (action: "confirm" | "cancel" | "complete", id: string) => void;
}) {
  const [open, setOpen] = useState(false);

  return (
    <article className="card-tactile overflow-hidden">
      <button
        type="button"
        className="flex w-full items-center gap-4 p-4 text-left"
        onClick={() => setOpen(!open)}
      >
        <div
          className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-primary/10 font-semibold text-primary"
        >
          {booking.guestInitials}
        </div>
        <div className="min-w-0 flex-1">
          <p className="font-semibold text-primary">{booking.guestName}</p>
          <p className="text-xs text-text-secondary">
            #{booking.id.slice(0, 8)} · {booking.checkIn} → {booking.checkOut}
          </p>
        </div>
        <p className="font-mono-data font-semibold text-primary">{formatInr(booking.totalAmount)}</p>
        <span className={cn("rounded-full px-2.5 py-0.5 text-xs font-medium", STATUS_STYLES[booking.status] ?? STATUS_STYLES.PENDING)}>
          {booking.status}
        </span>
        {open ? <ChevronUp className="h-5 w-5" /> : <ChevronDown className="h-5 w-5 text-text-secondary" />}
      </button>
      {open && (
        <div className="border-t border-border bg-background/50 px-4 py-4 text-sm">
          <p>
            <span className="text-text-secondary">Room / vehicle:</span> {booking.inventoryName}
          </p>
          <p className="mt-1">
            <span className="text-text-secondary">Payment:</span> {booking.paymentStatus}
          </p>
          <p className="mt-1">
            <span className="text-text-secondary">ID verified:</span> {booking.idVerified ? "Yes" : "Pending"}
          </p>
          {booking.specialRequests && (
            <p className="mt-2 rounded-lg bg-surface p-2 text-text-secondary">{booking.specialRequests}</p>
          )}
          <div className="mt-4 flex flex-wrap gap-2">
            {booking.status === "PENDING" && (
              <>
                <Button size="sm" onClick={() => onAction?.("confirm", booking.id)}>
                  Confirm
                </Button>
                <Button size="sm" variant="outline" onClick={() => onAction?.("cancel", booking.id)}>
                  Cancel
                </Button>
              </>
            )}
            {booking.status === "CONFIRMED" && (
              <Button size="sm" onClick={() => onAction?.("complete", booking.id)}>
                Mark complete
              </Button>
            )}
            <Button size="sm" variant="ghost" disabled title="Coming soon">
              Message guest
            </Button>
          </div>
        </div>
      )}
    </article>
  );
}
