"use client";

import { PartnerScheduleCalendar } from "@/components/partner/availability-calendar";

export default function PartnerCalendarPage() {
  return (
    <div className="mx-auto max-w-3xl space-y-4">
      <div>
        <h1 className="font-display text-2xl font-semibold text-text-primary">Schedule</h1>
        <p className="mt-1 text-sm text-text-secondary">
          Live bookings and trips across your properties and fleets. End dates for stays are exclusive
          (checkout morning).
        </p>
      </div>
      <PartnerScheduleCalendar />
    </div>
  );
}
