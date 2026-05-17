"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { PartnerBookingCard } from "@/components/partner/partner-booking-card";
import { listPartnerBookings } from "@/lib/api/bookings";
import { cn } from "@/lib/utils";

const TABS = ["All", "PENDING", "CONFIRMED", "COMPLETED", "CANCELLED"] as const;

export default function PartnerBookingsPage() {
  const [tab, setTab] = useState<(typeof TABS)[number]>("All");
  const [local, setLocal] = useState<Record<string, string>>({});

  const { data, refetch } = useQuery({
    queryKey: ["partner-bookings"],
    queryFn: () => listPartnerBookings(),
  });

  const rows = (data?.data ?? []).map((b) => ({
    ...b,
    status: local[b.id] ?? b.status,
  }));

  const filtered =
    tab === "All" ? rows : rows.filter((b) => b.status === tab);

  const handleAction = (action: "confirm" | "cancel" | "complete", id: string) => {
    const next =
      action === "confirm" ? "CONFIRMED" : action === "cancel" ? "CANCELLED" : "COMPLETED";
    setLocal((p) => ({ ...p, [id]: next }));
    refetch();
  };

  return (
    <div className="mx-auto max-w-3xl pb-8">
        <Link href="/partner/dashboard" className="text-sm link-accent">← Dashboard</Link>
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
              {t === "All" ? t : t.charAt(0) + t.slice(1).toLowerCase()}
            </button>
          ))}
        </div>
        <ul className="mt-6 space-y-4">
          {filtered.map((b) => (
            <li key={b.id}>
              <PartnerBookingCard booking={b} onAction={handleAction} />
            </li>
          ))}
        </ul>
        {filtered.length === 0 && (
          <p className="mt-12 text-center text-text-secondary">No bookings in this category.</p>
        )}
    </div>
  );
}
