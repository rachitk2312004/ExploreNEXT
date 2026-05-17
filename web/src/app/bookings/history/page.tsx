"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Navbar } from "@/components/layout/navbar";
import { bookingHistory } from "@/lib/api/bookings";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";

export default function BookingHistoryPage() {
  const { isAuthenticated } = useAuthStore();
  const { data, isLoading } = useQuery({
    queryKey: ["booking-history"],
    queryFn: () => bookingHistory(),
    enabled: isAuthenticated,
  });

  if (!isAuthenticated) {
    return (
      <div className="min-h-screen bg-background pt-24 text-center text-primary">
        <p>Please log in to view bookings.</p>
        <Link href="/login"><Button className="mt-4">Log in</Button></Link>
      </div>
    );
  }

  const bookings = data?.data?.content ?? [];

  return (
    <div className="page-shell">
      <Navbar />
      <main className="mx-auto max-w-3xl px-4 pb-20 pt-24">
        <Link href="/bookings" className="text-sm link-accent">← Search</Link>
        <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Booking history</h1>
        {isLoading ? (
          <p className="mt-8 text-text-secondary">Loading...</p>
        ) : (
          <ul className="mt-8 space-y-4">
            {bookings.map((b) => (
              <li key={b.id} className="glass rounded-xl p-4">
                <div className="flex justify-between">
                  <span className="font-medium text-primary">{b.status}</span>
                  <span className="text-accent">₹{b.totalAmount}</span>
                </div>
                <p className="mt-2 text-sm text-text-secondary">
                  {new Date(b.checkIn).toLocaleDateString()} → {new Date(b.checkOut).toLocaleDateString()}
                </p>
              </li>
            ))}
          </ul>
        )}
        {!isLoading && bookings.length === 0 && <p className="mt-8 text-text-secondary">No bookings yet.</p>}
      </main>
    </div>
  );
}
