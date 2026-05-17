"use client";

import { SeatMapMini } from "@/components/partner/seat-map-mini";

const DEMO_ROUTES = [
  { id: "1", origin: "Delhi", dest: "Manali", seats: 40, departures: ["6:00 AM", "8:30 PM"], price: 850, booked: 32 },
  { id: "2", origin: "Chandigarh", dest: "Manali", seats: 35, departures: ["7:15 AM"], price: 620, booked: 12 },
];

export function BusRoutesPanel() {
  return (
    <div className="space-y-4">
      <h2 className="font-display text-lg font-semibold text-primary">Routes</h2>
      {DEMO_ROUTES.map((r) => (
        <article key={r.id} className="card-tactile p-5">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div>
              <p className="font-semibold text-primary">
                {r.origin} → {r.dest}
              </p>
              <p className="text-sm text-text-secondary">
                {r.seats} seats · {r.departures.join(", ")}
              </p>
              <p className="mt-1 font-mono-data text-primary">₹{r.price}</p>
            </div>
            <SeatMapMini total={r.seats} booked={r.booked} />
          </div>
        </article>
      ))}
    </div>
  );
}
