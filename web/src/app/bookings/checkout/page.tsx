"use client";

import { Suspense, useState } from "react";
import { useSearchParams, useRouter } from "next/navigation";
import Link from "next/link";
import { Navbar } from "@/components/layout/navbar";
import { PaymentCheckout } from "@/components/bookings/payment-checkout";
import { getBooking } from "@/lib/api/bookings";
import { payBookingWithRazorpay } from "@/lib/pay-with-razorpay";
import type { PlatformEntityType } from "@/lib/api/finance";
import { formatInr } from "@/lib/trips/format";
import { useQuery } from "@tanstack/react-query";

const ENTITY_TYPES: PlatformEntityType[] = [
  "HOTEL", "HOSTEL", "HOUSE", "TAXI", "BUS", "BIKE", "CAR",
];

function CheckoutInner() {
  const searchParams = useSearchParams();
  const router = useRouter();
  const bookingId = searchParams.get("bookingId");
  const amountParam = searchParams.get("amount");
  const tripId = searchParams.get("tripId");
  const title = searchParams.get("title") ?? "Your booking";
  const entityTypeParam = (searchParams.get("entityType") ?? "HOTEL").toUpperCase();
  const entityType = (ENTITY_TYPES.includes(entityTypeParam as PlatformEntityType)
    ? entityTypeParam
    : "HOTEL") as PlatformEntityType;
  const [paying, setPaying] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { data } = useQuery({
    queryKey: ["booking", bookingId],
    queryFn: () => getBooking(bookingId!),
    enabled: !!bookingId,
  });

  const booking = data?.data;
  const amount = booking?.totalAmount ?? parseFloat(amountParam ?? "0");

  const breakdown = [
    { label: title, amount: amount * 0.85 },
    { label: "Taxes & fees", amount: amount * 0.1 },
    { label: "Platform fee", amount: amount * 0.05 },
  ];

  const onPay = async (method: string) => {
    if (!bookingId) {
      setError("Missing booking. Start from a hotel, hostel, house, taxi, bus, bike, or car listing.");
      return;
    }
    setPaying(true);
    setError(null);
    try {
      const payment = await payBookingWithRazorpay({
        entityType,
        bookingId,
        paymentMethod: method.toUpperCase(),
        description: decodeURIComponent(title),
      });
      if (payment.status !== "CAPTURED") {
        throw new Error("Payment was not captured");
      }
      router.push(
        `/bookings/success?bookingId=${bookingId}&amount=${amount}&title=${encodeURIComponent(title)}&tripId=${tripId ?? ""}&paymentId=${payment.id}`
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : "Payment failed");
      setPaying(false);
    }
  };

  return (
    <main className="mx-auto max-w-2xl px-4 pb-20 pt-24">
      {tripId && <Link href={`/trips/${tripId}`} className="text-sm link-accent">← Trip itinerary</Link>}
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Booking summary</h1>
      <p className="mt-1 text-text-secondary">Review and pay securely with Razorpay</p>

      <div className="card-tactile mt-6 p-6">
        <h2 className="font-semibold text-primary">{decodeURIComponent(title)}</h2>
        {booking && (
          <p className="mt-2 text-sm text-text-secondary">
            {new Date(booking.checkIn).toLocaleDateString()} → {new Date(booking.checkOut).toLocaleDateString()} · {booking.guestCount} guests
          </p>
        )}
        <p className="mt-4 font-mono-data text-xl font-semibold text-primary">{formatInr(amount)}</p>
      </div>

      {error && (
        <p className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</p>
      )}

      <div className="mt-6">
        <PaymentCheckout amount={amount} breakdown={breakdown} onPay={onPay} loading={paying} />
      </div>
    </main>
  );
}

export default function CheckoutPage() {
  return (
    <div className="page-shell min-h-screen">
      <Navbar />
      <Suspense fallback={<p className="pt-24 text-center">Loading checkout…</p>}>
        <CheckoutInner />
      </Suspense>
    </div>
  );
}
