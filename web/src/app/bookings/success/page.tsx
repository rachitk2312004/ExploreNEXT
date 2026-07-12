"use client";

import { Suspense } from "react";
import { useSearchParams } from "next/navigation";
import { Navbar } from "@/components/layout/navbar";
import { BookingSuccessScreen } from "@/components/bookings/booking-success";
import Link from "next/link";
import { Button } from "@/components/ui/button";

function SuccessInner() {
  const searchParams = useSearchParams();
  const bookingId = searchParams.get("bookingId");
  const amount = parseFloat(searchParams.get("amount") ?? "0");
  const title = searchParams.get("title") ?? "Your stay";
  const tripId = searchParams.get("tripId");

  if (!bookingId || bookingId === "DEMO-BOOKING" || bookingId === "demo") {
    return (
      <main className="mx-auto max-w-lg px-4 py-16 text-center">
        <h1 className="font-display text-2xl font-semibold text-primary">Booking not found</h1>
        <p className="mt-2 text-text-secondary">
          No confirmed booking id was provided. Complete checkout before viewing this page.
        </p>
        <Link href="/bookings/history" className="mt-8 inline-block">
          <Button>My bookings</Button>
        </Link>
      </main>
    );
  }

  return (
    <>
      <BookingSuccessScreen
        bookingId={bookingId}
        title={decodeURIComponent(title)}
        amount={amount}
        dates="See booking details for dates"
      />
      {tripId && (
        <p className="pb-12 text-center">
          <Link href={`/trips/${tripId}`} className="link-accent text-sm">
            Return to trip itinerary
          </Link>
        </p>
      )}
    </>
  );
}

export default function BookingSuccessPage() {
  return (
    <div className="page-shell min-h-screen">
      <Navbar />
      <Suspense>
        <SuccessInner />
      </Suspense>
    </div>
  );
}
