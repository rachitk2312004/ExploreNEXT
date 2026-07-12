"use client";

import { use, useRef, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { useAuthStore } from "@/store/auth-store";
import {
  createCarBooking,
  getCarDetail,
  quoteCarFare,
  CAR_RENTAL_TYPES,
  labelize,
  type CarFareQuote,
  type RentalType,
} from "@/lib/api/cars";
import { newBookingIdempotencyKey } from "@/lib/booking-idempotency";
import { completeProviderCheckout, type PaymentCheckoutDetails } from "@/lib/checkout";
import { formatInr } from "@/lib/trips/format";
import { ArrowLeft, Car } from "lucide-react";

export default function CarDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const searchParams = useSearchParams();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);

  const [rentalType, setRentalType] = useState<RentalType>("FULL_DAY");
  const [pickupAt, setPickupAt] = useState(searchParams.get("pickup") ?? "");
  const [returnAt, setReturnAt] = useState(searchParams.get("return") ?? "");
  const [pickupLocation, setPickupLocation] = useState("");
  const [dropoffLocation, setDropoffLocation] = useState("");
  const [airportPickup, setAirportPickup] = useState(false);
  const [airportReturn, setAirportReturn] = useState(false);
  const [includeInsurance, setIncludeInsurance] = useState(false);
  const [guestName, setGuestName] = useState("");
  const [guestPhone, setGuestPhone] = useState("");
  const [couponCode, setCouponCode] = useState("");
  const [quote, setQuote] = useState<CarFareQuote | null>(null);
  const [quoting, setQuoting] = useState(false);
  const [booking, setBooking] = useState(false);
  const [bookedId, setBookedId] = useState<string | null>(null);
  const attemptKeyRef = useRef<string | null>(null);

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ["car", id],
    queryFn: () => getCarDetail(id),
    retry: false,
  });

  const car = data?.data;
  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";
  const toIso = (dt: string) => (dt ? new Date(dt).toISOString() : "");

  const farePayload = () => ({
    carId: id,
    rentalType,
    pickupAt: toIso(pickupAt),
    returnAt: toIso(returnAt),
    airportPickup,
    airportReturn,
    includeInsurance,
    couponCode: couponCode.trim() || undefined,
  });

  const onQuote = async () => {
    if (!pickupAt || !returnAt) {
      toast.error("Pickup and return times are required");
      return;
    }
    setQuoting(true);
    try {
      const res = await quoteCarFare(farePayload());
      setQuote(res.data ?? null);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not get estimate"));
    } finally {
      setQuoting(false);
    }
  };

  const onBook = async () => {
    if (!isAuthenticated) {
      toast.error("Please sign in to book");
      return;
    }
    if (!pickupAt || !returnAt) {
      toast.error("Pickup and return times are required");
      return;
    }
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`web-car-${id}`);
      }
      const res = await createCarBooking({
        ...farePayload(),
        pickupLocation: pickupLocation.trim() || undefined,
        dropoffLocation: dropoffLocation.trim() || undefined,
        guestName: guestName.trim() || undefined,
        guestPhone: guestPhone.trim() || undefined,
        idempotencyKey: attemptKeyRef.current,
      });
      const checkout = (res.data as { checkout?: PaymentCheckoutDetails } | undefined)?.checkout;
      if (checkout) {
        await completeProviderCheckout(checkout, { description: "Car rental" });
      }
      attemptKeyRef.current = null;
      setBookedId(res.data?.id ?? null);
      toast.success("Reservation confirmed!");
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not complete booking"));
    } finally {
      setBooking(false);
    }
  };

  if (isLoading) return <p className="p-6 text-text-secondary">Loading car…</p>;
  if (isError || !car)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Car not found")}</p>
        <Link href="/cars" className="mt-3 inline-block link-accent">← Search cars</Link>
      </div>
    );

  if (bookedId) {
    return (
      <div className="mx-auto max-w-lg pb-12 pt-6 text-center">
        <Car className="mx-auto h-12 w-12 text-emerald-400" />
        <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Reservation confirmed!</h1>
        <div className="mt-6 flex justify-center gap-3">
          <Button asChild><Link href="/my-bookings/cars">My car bookings</Link></Button>
          <Button asChild variant="outline"><Link href="/cars">Rent another</Link></Button>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-4xl pb-12">
      <Link href="/cars" className="flex items-center gap-1 text-sm link-accent"><ArrowLeft className="h-4 w-4" /> Back</Link>

      <div className="mt-4 flex flex-wrap gap-6">
        <div className="flex-1 min-w-[280px]">
          <h1 className="font-display text-2xl font-semibold text-primary">{car.name}</h1>
          <p className="mt-1 text-text-secondary">
            {labelize(car.category)}
            {car.brand && ` · ${car.brand}`}
            {car.model && ` ${car.model}`}
            {car.year && ` (${car.year})`}
          </p>
          <ul className="mt-4 space-y-1 text-sm text-text-secondary">
            <li>{car.seats} seats · {car.doors} doors</li>
            {car.luggageCapacity != null && <li>Luggage: {car.luggageCapacity} bags</li>}
            {car.airConditioning && <li>Air conditioning</li>}
            {car.gps && <li>GPS</li>}
            {car.bluetooth && <li>Bluetooth</li>}
            {car.childSeat && <li>Child seat available</li>}
            {car.fuelType && <li>Fuel: {labelize(car.fuelType)}</li>}
            {car.transmission && <li>Transmission: {labelize(car.transmission)}</li>}
          </ul>
        </div>

        <div className="w-full max-w-md rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Book this car</h2>
          <div className="mt-4 space-y-3">
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Rental type</label>
              <select className={selectCls} value={rentalType} onChange={(e) => setRentalType(e.target.value as RentalType)}>
                {CAR_RENTAL_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
              </select>
            </div>
            <Input placeholder="Pickup location" value={pickupLocation} onChange={(e) => setPickupLocation(e.target.value)} />
            <Input placeholder="Drop-off location" value={dropoffLocation} onChange={(e) => setDropoffLocation(e.target.value)} />
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Pickup</label>
              <Input type="datetime-local" value={pickupAt} onChange={(e) => setPickupAt(e.target.value)} />
            </div>
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Return</label>
              <Input type="datetime-local" value={returnAt} onChange={(e) => setReturnAt(e.target.value)} />
            </div>
            <label className="flex items-center gap-2 text-sm text-text-secondary">
              <input type="checkbox" checked={airportPickup} onChange={(e) => setAirportPickup(e.target.checked)} />
              Airport pickup
            </label>
            <label className="flex items-center gap-2 text-sm text-text-secondary">
              <input type="checkbox" checked={airportReturn} onChange={(e) => setAirportReturn(e.target.checked)} />
              Airport return
            </label>
            <label className="flex items-center gap-2 text-sm text-text-secondary">
              <input type="checkbox" checked={includeInsurance} onChange={(e) => setIncludeInsurance(e.target.checked)} />
              Include insurance
            </label>
            <Input placeholder="Guest name" value={guestName} onChange={(e) => setGuestName(e.target.value)} />
            <Input placeholder="Phone" value={guestPhone} onChange={(e) => setGuestPhone(e.target.value)} />
            <Input placeholder="Coupon code" value={couponCode} onChange={(e) => setCouponCode(e.target.value)} />
          </div>

          <div className="mt-4 flex gap-2">
            <Button variant="outline" onClick={onQuote} disabled={quoting}>{quoting ? "Estimating…" : "Fare estimate"}</Button>
            <Button onClick={onBook} disabled={booking}>{booking ? "Booking…" : "Reserve"}</Button>
          </div>

          {quote && (
            <div className="mt-4 rounded-xl bg-white/5 p-3 text-sm">
              <p className="text-text-secondary">Rental: {formatInr(quote.baseRental)}</p>
              {quote.weekendSurcharge > 0 && <p className="text-text-secondary">Weekend: {formatInr(quote.weekendSurcharge)}</p>}
              {quote.airportSurcharge > 0 && <p className="text-text-secondary">Airport: {formatInr(quote.airportSurcharge)}</p>}
              {quote.insuranceAmount > 0 && <p className="text-text-secondary">Insurance: {formatInr(quote.insuranceAmount)}</p>}
              <p className="text-text-secondary">Deposit: {formatInr(quote.depositAmount)}</p>
              <p className="mt-2 font-semibold text-text-primary">Total: {formatInr(quote.total)}</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
