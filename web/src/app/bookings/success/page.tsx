"use client";

import { Suspense } from "react";
import { useSearchParams } from "next/navigation";
import { Navbar } from "@/components/layout/navbar";
import { BookingSuccessScreen } from "@/components/bookings/booking-success";
import Link from "next/link";

function SuccessInner() {
  const searchParams = useSearchParams();
  const bookingId = searchParams.get("bookingId") ?? "DEMO-BOOKING";
  const amount = parseFloat(searchParams.get("amount") ?? "0");
  const title = searchParams.get("title") ?? "Your stay";
  const tripId = searchParams.get("tripId");

  return (
    <>
      <BookingSuccessScreen
        bookingId={bookingId}
        title={decodeURIComponent(title)}
        amount={amount}
        dates="Check your email for dates"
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
