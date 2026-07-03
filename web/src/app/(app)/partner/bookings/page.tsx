"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { PartnerBookingCard } from "@/components/partner/partner-booking-card";
import { listPartnerBookings } from "@/lib/api/bookings";
import { cn } from "@/lib/utils";

const TABS = ["All", "PENDING", "CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED"] as const;

export default function PartnerBookingsPage() {
  const [tab, setTab] = useState<(typeof TABS)[number]>("All");

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ["partner-bookings", tab],
    queryFn: () => listPartnerBookings(tab),
  });

  const rows = data?.data ?? [];

  return (
    <div className="mx-auto max-w-3xl pb-8">
      <Link href="/partner/dashboard" className="text-sm link-accent">
        ← Dashboard
      </Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Bookings</h1>
      <div className="mt-6 flex gap-2 overflow-x-auto pb-1">
        {TABS.map((t) => (
          <button
            key={t}
            type="button"
            onClick={() => setTab(t)}
            className={cn(
              "shrink-0 rounded-full px-4 py-1.5 text-sm font-medium",
              tab === t ? "bg-primary text-white" : "bg-background text-text-secondary"
            )}
          >
            {t === "All" ? t : t.replace(/_/g, " ").toLowerCase().replace(/^\w/, (c) => c.toUpperCase())}
          </button>
        ))}
      </div>
      {isLoading && <p className="mt-8 text-center text-text-secondary">Loading bookings…</p>}
      {isError && (
        <p className="mt-8 text-center text-danger">Failed to load bookings. Check that booking-service is running.</p>
      )}
      <ul className="mt-6 space-y-4">
        {rows.map((b) => (
          <li key={b.id}>
            <PartnerBookingCard booking={b} onUpdated={() => void refetch()} />
          </li>
        ))}
      </ul>
      {!isLoading && rows.length === 0 && (
        <p className="mt-12 text-center text-text-secondary">No bookings in this category.</p>
      )}
    </div>
  );
}
