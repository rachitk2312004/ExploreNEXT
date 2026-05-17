"use client";

export function AvailabilityBadge({
  unitsLeft,
  fullyBooked,
}: {
  unitsLeft?: number;
  fullyBooked?: boolean;
}) {
  if (fullyBooked) {
    return (
      <span className="rounded-full bg-border px-2.5 py-0.5 text-xs font-medium text-text-secondary">
        Fully booked
      </span>
    );
  }
  if (unitsLeft != null && unitsLeft <= 3 && unitsLeft > 0) {
    return (
      <span className="rounded-full bg-warning/15 px-2.5 py-0.5 text-xs font-medium text-warning">
        Only {unitsLeft} room{unitsLeft !== 1 ? "s" : ""} left!
      </span>
    );
  }
  return (
    <span className="rounded-full bg-success/15 px-2.5 py-0.5 text-xs font-medium text-success">
      Available now
    </span>
  );
}
