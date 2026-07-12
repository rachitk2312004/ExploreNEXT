"use client";

import { Suspense, useRef, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { useAuthStore } from "@/store/auth-store";
import { formatInr } from "@/lib/trips/format";
import { newBookingIdempotencyKey } from "@/lib/booking-idempotency";
import { completeProviderCheckout, type PaymentCheckoutDetails } from "@/lib/checkout";
import {
  createTaxiBooking,
  estimateFare,
  getTaxiDetail,
  RIDE_SERVICE_TYPES,
  VEHICLE_CATEGORIES,
  labelize,
  type FareEstimate,
  type RideServiceType,
  type VehicleCategory,
} from "@/lib/api/taxis";

function FareBreakdown({ fare }: { fare: FareEstimate["fare"] }) {
  const rows: [string, number][] = [
    ["Base fare", fare.baseFare],
    ["Distance", fare.distanceFare],
    ["Time", fare.timeFare],
    ["Surge", fare.surgeAmount],
    ["Night charge", fare.nightCharge],
    ["Airport charge", fare.airportCharge],
    ["Waiting", fare.waitingCharge],
    ["Toll", fare.tollAmount],
    ["Platform fee", fare.platformFee],
    ["Tax", fare.taxAmount],
    ["Coupon", -(fare.couponAmount ?? 0)],
  ].filter(([, v]) => v && v !== 0) as [string, number][];

  return (
    <div className="mt-3 space-y-1 text-sm">
      {rows.map(([label, amount]) => (
        <div key={label} className="flex justify-between text-text-secondary">
          <span>{label}</span>
          <span>{formatInr(amount)}</span>
        </div>
      ))}
      <div className="flex justify-between border-t border-white/10 pt-2 font-semibold text-text-primary">
        <span>Total</span>
        <span>{formatInr(fare.total)}</span>
      </div>
    </div>
  );
}

function BookForm() {
  const searchParams = useSearchParams();
  const operatorId = searchParams.get("operator") ?? "";
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);

  const [serviceType, setServiceType] = useState<RideServiceType>("CITY_RIDE");
  const [category, setCategory] = useState<VehicleCategory>("SEDAN");
  const [pickup, setPickup] = useState("");
  const [destination, setDestination] = useState("");
  const [pickupLat, setPickupLat] = useState("");
  const [pickupLng, setPickupLng] = useState("");
  const [destLat, setDestLat] = useState("");
  const [destLng, setDestLng] = useState("");
  const [passengers, setPassengers] = useState("1");
  const [scheduleNow, setScheduleNow] = useState(true);
  const [scheduledAt, setScheduledAt] = useState("");
  const [guestName, setGuestName] = useState("");
  const [guestPhone, setGuestPhone] = useState("");
  const [couponCode, setCouponCode] = useState("");
  const [estimate, setEstimate] = useState<FareEstimate | null>(null);
  const [estimating, setEstimating] = useState(false);
  const [booking, setBooking] = useState(false);
  const attemptKeyRef = useRef<string | null>(null);

  const { data: detailRes, isLoading } = useQuery({
    queryKey: ["taxi-detail", operatorId],
    queryFn: () => getTaxiDetail(operatorId),
    enabled: !!operatorId,
  });
  const detail = detailRes?.data;

  const onEstimate = async () => {
    if (!operatorId || !pickup.trim()) {
      toast.error("Pickup address is required");
      return;
    }
    setEstimating(true);
    try {
      const res = await estimateFare({
        operatorId,
        requestedCategory: category,
        serviceType,
        pickupLat: pickupLat ? Number(pickupLat) : undefined,
        pickupLng: pickupLng ? Number(pickupLng) : undefined,
        destinationLat: destLat ? Number(destLat) : undefined,
        destinationLng: destLng ? Number(destLng) : undefined,
        scheduledAt: scheduleNow ? undefined : scheduledAt || undefined,
        couponCode: couponCode.trim() || undefined,
      });
      setEstimate(res.data);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not estimate fare"));
    } finally {
      setEstimating(false);
    }
  };

  const onBook = async () => {
    if (!isAuthenticated) {
      toast.error("Please sign in to book a ride");
      return;
    }
    if (!pickup.trim()) {
      toast.error("Pickup address is required");
      return;
    }
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`web-taxi-${operatorId}`);
      }
      const res = await createTaxiBooking({
        operatorId,
        requestedCategory: category,
        serviceType,
        pickupAddress: pickup.trim(),
        pickupLat: pickupLat ? Number(pickupLat) : undefined,
        pickupLng: pickupLng ? Number(pickupLng) : undefined,
        destinationAddress: destination.trim() || undefined,
        destinationLat: destLat ? Number(destLat) : undefined,
        destinationLng: destLng ? Number(destLng) : undefined,
        scheduleNow,
        scheduledAt: scheduleNow ? undefined : scheduledAt || undefined,
        passengers: Number(passengers) || 1,
        couponCode: couponCode.trim() || undefined,
        guestName: guestName.trim() || undefined,
        guestPhone: guestPhone.trim() || undefined,
        idempotencyKey: attemptKeyRef.current,
      });
      const checkout = (res.data as { checkout?: PaymentCheckoutDetails } | undefined)?.checkout;
      if (checkout) {
        await completeProviderCheckout(checkout, { description: "Taxi ride" });
      }
      attemptKeyRef.current = null;
      toast.success("Ride booked!");
      window.location.href = `/my-bookings/taxis`;
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Booking failed"));
    } finally {
      setBooking(false);
    }
  };

  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";
  const label = "mb-1 block text-xs text-text-secondary";

  if (!operatorId) {
    return (
      <div className="p-6">
        <p className="text-text-secondary">Select an operator from search to book a ride.</p>
        <Link href="/taxis" className="mt-3 inline-block link-accent">
          ← Find taxis
        </Link>
      </div>
    );
  }

  if (isLoading) return <p className="p-6 text-text-secondary">Loading operator…</p>;

  return (
    <div className="mx-auto max-w-3xl pb-12">
      <Link href="/taxis" className="text-sm link-accent">
        ← Find taxis
      </Link>
      <h1 className="mt-3 font-display text-2xl font-semibold text-primary">
        Book ride{detail ? ` · ${detail.operator.name}` : ""}
      </h1>

      <div className="mt-6 space-y-4 rounded-2xl border border-white/10 bg-white/5 p-5">
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className={label}>Service type</label>
            <select className={selectCls} value={serviceType} onChange={(e) => setServiceType(e.target.value as RideServiceType)}>
              {RIDE_SERVICE_TYPES.map((t) => (
                <option key={t.value} value={t.value}>
                  {t.label}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className={label}>Vehicle category</label>
            <select className={selectCls} value={category} onChange={(e) => setCategory(e.target.value as VehicleCategory)}>
              {VEHICLE_CATEGORIES.map((c) => (
                <option key={c.value} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
          </div>
          <div className="sm:col-span-2">
            <label className={label}>Pickup address *</label>
            <Input value={pickup} onChange={(e) => setPickup(e.target.value)} placeholder="IGI Airport Terminal 3" />
          </div>
          <div className="sm:col-span-2">
            <label className={label}>Destination</label>
            <Input value={destination} onChange={(e) => setDestination(e.target.value)} placeholder="Connaught Place, New Delhi" />
          </div>
          <div>
            <label className={label}>Pickup lat (optional)</label>
            <Input value={pickupLat} onChange={(e) => setPickupLat(e.target.value)} placeholder="28.5562" />
          </div>
          <div>
            <label className={label}>Pickup lng (optional)</label>
            <Input value={pickupLng} onChange={(e) => setPickupLng(e.target.value)} placeholder="77.1000" />
          </div>
          <div>
            <label className={label}>Destination lat</label>
            <Input value={destLat} onChange={(e) => setDestLat(e.target.value)} />
          </div>
          <div>
            <label className={label}>Destination lng</label>
            <Input value={destLng} onChange={(e) => setDestLng(e.target.value)} />
          </div>
          <div>
            <label className={label}>Passengers</label>
            <Input type="number" value={passengers} onChange={(e) => setPassengers(e.target.value)} min={1} />
          </div>
          <div>
            <label className={label}>Coupon code</label>
            <Input value={couponCode} onChange={(e) => setCouponCode(e.target.value)} />
          </div>
        </div>

        <div className="flex flex-wrap gap-4 text-sm text-text-secondary">
          <label className="flex items-center gap-2">
            <input type="radio" checked={scheduleNow} onChange={() => setScheduleNow(true)} />
            Ride now
          </label>
          <label className="flex items-center gap-2">
            <input type="radio" checked={!scheduleNow} onChange={() => setScheduleNow(false)} />
            Schedule later
          </label>
        </div>
        {!scheduleNow && (
          <div>
            <label className={label}>Scheduled pickup</label>
            <Input type="datetime-local" value={scheduledAt} onChange={(e) => setScheduledAt(e.target.value)} />
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className={label}>Guest name</label>
            <Input value={guestName} onChange={(e) => setGuestName(e.target.value)} />
          </div>
          <div>
            <label className={label}>Guest phone</label>
            <Input value={guestPhone} onChange={(e) => setGuestPhone(e.target.value)} />
          </div>
        </div>

        <div className="flex flex-wrap gap-3">
          <Button variant="outline" onClick={onEstimate} disabled={estimating}>
            {estimating ? "Estimating…" : "Get fare estimate"}
          </Button>
          <Button onClick={onBook} disabled={booking}>
            {booking ? "Booking…" : "Confirm booking"}
          </Button>
        </div>

        {estimate && (
          <div className="rounded-xl border border-white/10 bg-black/20 p-4">
            <p className="text-sm font-medium text-text-primary">
              Estimate · {estimate.vehicleName} ({labelize(estimate.serviceType)})
              {estimate.nightRide && " · Night ride"}
            </p>
            {estimate.route && (
              <p className="mt-1 text-xs text-text-muted">
                ~{estimate.route.distanceKm} km · {estimate.route.durationMinutes} min via {estimate.route.provider}
              </p>
            )}
            <FareBreakdown fare={estimate.fare} />
          </div>
        )}
      </div>
    </div>
  );
}

export default function TaxiBookPage() {
  return (
    <Suspense fallback={<p className="p-6 text-text-secondary">Loading…</p>}>
      <BookForm />
    </Suspense>
  );
}
