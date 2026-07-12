"use client";

import { use, useRef, useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { useAuthStore } from "@/store/auth-store";
import { SeatMap, type SelectedSeat } from "@/components/bus/seat-map";
import {
  createBusBooking,
  getBusTripDetail,
  quoteBusFare,
  labelize,
  type BusFareQuote,
} from "@/lib/api/buses";
import { newBookingIdempotencyKey } from "@/lib/booking-idempotency";
import { completeProviderCheckout, type PaymentCheckoutDetails } from "@/lib/checkout";
import { formatInr } from "@/lib/trips/format";
import { ArrowLeft, Bus, Clock, MapPin } from "lucide-react";

export default function BusTripDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [selected, setSelected] = useState<SelectedSeat[]>([]);
  const [quote, setQuote] = useState<BusFareQuote | null>(null);
  const [quoting, setQuoting] = useState(false);
  const [booking, setBooking] = useState(false);
  const [guestName, setGuestName] = useState("");
  const [guestPhone, setGuestPhone] = useState("");
  const [boardingPoint, setBoardingPoint] = useState("");
  const [droppingPoint, setDroppingPoint] = useState("");
  const [couponCode, setCouponCode] = useState("");
  const [bookedId, setBookedId] = useState<string | null>(null);
  const attemptKeyRef = useRef<string | null>(null);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ["bus-trip", id],
    queryFn: () => getBusTripDetail(id),
    retry: false,
  });

  const detail = data?.data;
  const trip = detail?.trip;
  const seats = (detail?.seats ?? []).map((s) => ({
    ...s,
    booked: s.booked || (detail?.bookedSeatNumbers ?? []).includes(s.number),
  }));

  const onQuote = async () => {
    if (selected.length === 0) {
      toast.error("Select at least one seat");
      return;
    }
    setQuoting(true);
    try {
      const res = await quoteBusFare({
        tripId: id,
        seats: selected.map((s) => ({ seatNumber: s.seatNumber, seatClass: s.seatClass })),
        couponCode: couponCode.trim() || undefined,
      });
      setQuote(res.data ?? null);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not get fare quote"));
    } finally {
      setQuoting(false);
    }
  };

  const onBook = async () => {
    if (!isAuthenticated) {
      toast.error("Please sign in to book");
      return;
    }
    if (selected.length === 0) {
      toast.error("Select at least one seat");
      return;
    }
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`web-bus-${id}`);
      }
      const res = await createBusBooking({
        tripId: id,
        seats: selected.map((s) => ({ seatNumber: s.seatNumber, seatClass: s.seatClass, passengerName: guestName.trim() || undefined })),
        boardingPoint: boardingPoint.trim() || undefined,
        droppingPoint: droppingPoint.trim() || undefined,
        couponCode: couponCode.trim() || undefined,
        guestName: guestName.trim() || undefined,
        guestPhone: guestPhone.trim() || undefined,
        idempotencyKey: attemptKeyRef.current,
      });
      const checkout = (res.data as { checkout?: PaymentCheckoutDetails } | undefined)?.checkout;
      if (checkout) {
        await completeProviderCheckout(checkout, { description: "Bus tickets" });
      }
      attemptKeyRef.current = null;
      setBookedId(res.data?.id ?? null);
      toast.success("Booking confirmed!");
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not complete booking"));
    } finally {
      setBooking(false);
    }
  };

  if (isLoading) return <p className="p-6 text-text-secondary">Loading trip…</p>;
  if (isError || !trip)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Trip not found")}</p>
        <Link href="/buses" className="mt-3 inline-block link-accent">← Search buses</Link>
      </div>
    );

  if (bookedId) {
    return (
      <div className="mx-auto max-w-lg pb-12 pt-6 text-center">
        <Bus className="mx-auto h-12 w-12 text-emerald-400" />
        <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Booking confirmed!</h1>
        <p className="mt-2 text-text-secondary">Your seats are reserved for {trip.origin} → {trip.destination}.</p>
        <div className="mt-6 flex justify-center gap-3">
          <Button asChild><Link href="/my-bookings/buses">My bus bookings</Link></Button>
          <Button asChild variant="outline"><Link href="/buses">Book another</Link></Button>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl pb-12">
      <Link href="/buses" className="flex items-center gap-1 text-sm link-accent">
        <ArrowLeft className="h-4 w-4" /> Search results
      </Link>

      <div className="mt-4 rounded-2xl border border-white/10 bg-white/5 p-5">
        <h1 className="font-display text-2xl font-semibold text-primary">{trip.origin} → {trip.destination}</h1>
        <p className="mt-1 text-sm text-text-secondary">{trip.operatorName}{trip.busName && ` · ${trip.busName}`}</p>
        <div className="mt-3 flex flex-wrap gap-4 text-sm text-text-secondary">
          <span className="flex items-center gap-1"><MapPin className="h-4 w-4" /> {new Date(trip.departureAt).toLocaleDateString()}</span>
          <span className="flex items-center gap-1"><Clock className="h-4 w-4" /> {new Date(trip.departureAt).toLocaleTimeString()} – {new Date(trip.arrivalAt).toLocaleTimeString()}</span>
          {trip.busType && <span>{labelize(trip.busType)}</span>}
          <span>{trip.availableSeats}/{trip.totalSeats} seats available</span>
        </div>
        {trip.amenities && trip.amenities.length > 0 && (
          <div className="mt-3 flex flex-wrap gap-1">
            {trip.amenities.map((a) => (
              <span key={a} className="rounded bg-white/10 px-2 py-0.5 text-[10px] text-text-secondary">{a}</span>
            ))}
          </div>
        )}
      </div>

      <div className="mt-8 grid gap-8 lg:grid-cols-2">
        <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Select seats</h2>
          <div className="mt-4">
            <SeatMap seats={seats} selected={selected} onChange={setSelected} maxSeats={6} />
          </div>
        </div>

        <div className="space-y-4">
          <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
            <h2 className="font-semibold text-text-primary">Passenger details</h2>
            <div className="mt-4 grid gap-3">
              <div>
                <label className="mb-1 block text-xs text-text-secondary">Guest name</label>
                <Input value={guestName} onChange={(e) => setGuestName(e.target.value)} />
              </div>
              <div>
                <label className="mb-1 block text-xs text-text-secondary">Phone</label>
                <Input value={guestPhone} onChange={(e) => setGuestPhone(e.target.value)} />
              </div>
              <div>
                <label className="mb-1 block text-xs text-text-secondary">Boarding point</label>
                <Input value={boardingPoint} onChange={(e) => setBoardingPoint(e.target.value)} placeholder={trip.origin} />
              </div>
              <div>
                <label className="mb-1 block text-xs text-text-secondary">Dropping point</label>
                <Input value={droppingPoint} onChange={(e) => setDroppingPoint(e.target.value)} placeholder={trip.destination} />
              </div>
              <div>
                <label className="mb-1 block text-xs text-text-secondary">Coupon code</label>
                <Input value={couponCode} onChange={(e) => setCouponCode(e.target.value)} />
              </div>
            </div>
          </div>

          {quote && (
            <div className="rounded-2xl border border-white/10 bg-white/5 p-5 text-sm">
              <h2 className="font-semibold text-text-primary">Fare breakdown</h2>
              <dl className="mt-3 space-y-1 text-text-secondary">
                <div className="flex justify-between"><dt>Subtotal</dt><dd>{formatInr(quote.fareSubtotal)}</dd></div>
                {quote.platformFee > 0 && <div className="flex justify-between"><dt>Platform fee</dt><dd>{formatInr(quote.platformFee)}</dd></div>}
                {quote.taxAmount > 0 && <div className="flex justify-between"><dt>Tax</dt><dd>{formatInr(quote.taxAmount)}</dd></div>}
                {quote.couponAmount > 0 && <div className="flex justify-between text-emerald-300"><dt>Coupon</dt><dd>-{formatInr(quote.couponAmount)}</dd></div>}
                <div className="flex justify-between border-t border-white/10 pt-2 font-semibold text-text-primary">
                  <dt>Total</dt><dd>{formatInr(quote.total)}</dd>
                </div>
              </dl>
            </div>
          )}

          <div className="flex flex-wrap gap-2">
            <Button variant="outline" onClick={onQuote} disabled={quoting || selected.length === 0}>
              {quoting ? "Quoting…" : "Get fare quote"}
            </Button>
            <Button onClick={onBook} disabled={booking || selected.length === 0}>
              {booking ? "Booking…" : `Book ${selected.length} seat${selected.length !== 1 ? "s" : ""}`}
            </Button>
          </div>
        </div>
      </div>
    </div>
  );
}
