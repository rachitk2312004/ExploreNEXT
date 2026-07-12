"use client";

import { use, useRef, useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { useAuthStore } from "@/store/auth-store";
import { ImageGallery } from "@/components/hotel/image-gallery";
import { createHouseBooking, getHouseDetail, quoteHouse, houseTypeLabel, type House } from "@/lib/api/houses";
import { newBookingIdempotencyKey } from "@/lib/booking-idempotency";
import { completeProviderCheckout, type PaymentCheckoutDetails } from "@/lib/checkout";
import type { PriceBreakdown } from "@/lib/api/hotels";
import { Bath, BedDouble, Home, MapPin, Star, Users } from "lucide-react";

function isoDate(offsetDays: number) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  return d.toISOString().slice(0, 10);
}

function Row({ label, value, bold }: { label: string; value: number | string; bold?: boolean }) {
  return (
    <div className={`flex items-center justify-between ${bold ? "font-semibold text-text-primary" : "text-text-secondary"}`}>
      <dt>{label}</dt>
      <dd>{formatInr(Number(value))}</dd>
    </div>
  );
}

function QuoteBreakdown({ quote }: { quote: PriceBreakdown }) {
  return (
    <div className="mt-4 rounded-xl border border-white/10 bg-background/40 p-4">
      <h5 className="text-sm font-semibold text-text-primary">Price breakdown</h5>
      <dl className="mt-2 space-y-1 text-sm">
        <Row label={`Subtotal (${quote.nights} night)`} value={quote.roomSubtotal} />
        {Number(quote.discountAmount) > 0 && <Row label="Discount" value={-Number(quote.discountAmount)} />}
        {Number(quote.couponAmount) > 0 && <Row label={`Coupon ${quote.couponCode ?? ""}`} value={-Number(quote.couponAmount)} />}
        {Number(quote.extraGuestAmount) > 0 && <Row label="Extra guest fee" value={quote.extraGuestAmount} />}
        {Number(quote.cleaningFee) > 0 && <Row label="Cleaning fee" value={quote.cleaningFee} />}
        {Number(quote.serviceFee) > 0 && <Row label="Service fee" value={quote.serviceFee} />}
        {Number(quote.platformFee) > 0 && <Row label="Platform fee" value={quote.platformFee} />}
        {Number(quote.taxAmount) > 0 && <Row label={`Taxes / GST (${Number(quote.taxPercent)}%)`} value={quote.taxAmount} />}
        <div className="my-2 border-t border-white/10" />
        <Row label="Total payable" value={quote.total} bold />
        {Number(quote.securityDeposit) > 0 && (
          <p className="pt-1 text-[11px] text-text-muted">+ {formatInr(Number(quote.securityDeposit))} refundable security deposit</p>
        )}
      </dl>
    </div>
  );
}

function BookingPanel({ house }: { house: House }) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [checkIn, setCheckIn] = useState(isoDate(1));
  const [checkOut, setCheckOut] = useState(isoDate(3));
  const [guests, setGuests] = useState(Math.min(2, house.maxGuests));
  const [coupon, setCoupon] = useState("");
  const [quote, setQuote] = useState<PriceBreakdown | null>(null);
  const [quoting, setQuoting] = useState(false);
  const [booking, setBooking] = useState(false);
  const attemptKeyRef = useRef<string | null>(null);

  const getQuote = async () => {
    if (checkOut <= checkIn) {
      toast.error("Check-out must be after check-in");
      return;
    }
    if (guests > house.maxGuests) {
      toast.error(`This property sleeps up to ${house.maxGuests} guests`);
      return;
    }
    setQuoting(true);
    try {
      const res = await quoteHouse({
        houseId: house.id,
        checkIn,
        checkOut,
        guests,
        couponCode: coupon.trim() || undefined,
      });
      setQuote(res.data);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not fetch price"));
    } finally {
      setQuoting(false);
    }
  };

  const book = async () => {
    if (!isAuthenticated) {
      toast.error("Please log in to book");
      return;
    }
    if (guests > house.maxGuests) {
      toast.error(`This property sleeps up to ${house.maxGuests} guests`);
      return;
    }
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`web-house-${house.id}`);
      }
      const res = await createHouseBooking({
        houseId: house.id,
        checkIn,
        checkOut,
        guests,
        couponCode: coupon.trim() || undefined,
        idempotencyKey: attemptKeyRef.current,
      });
      const checkout = (res.data as { checkout?: PaymentCheckoutDetails } | undefined)?.checkout;
      if (checkout) {
        await completeProviderCheckout(checkout, { description: house.name });
        toast.success("Payment successful — booking confirmed!");
      } else {
        toast.success("Booking created! Check your bookings for status.");
      }
      attemptKeyRef.current = null;
      setQuote(null);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not complete booking"));
    } finally {
      setBooking(false);
    }
  };

  return (
    <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
      <div className="flex items-baseline justify-between">
        <div>
          <span className="text-2xl font-semibold text-text-primary">{formatInr(Number(house.basePrice))}</span>
          <span className="text-sm text-text-secondary"> / night</span>
        </div>
        {house.instantBook && (
          <span className="rounded-full bg-emerald-500/15 px-2.5 py-1 text-xs text-emerald-300">Instant book</span>
        )}
      </div>

      <div className="mt-4 grid gap-3 sm:grid-cols-2">
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Check-in</label>
          <Input type="date" value={checkIn} onChange={(e) => setCheckIn(e.target.value)} />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Check-out</label>
          <Input type="date" value={checkOut} onChange={(e) => setCheckOut(e.target.value)} />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Guests (max {house.maxGuests})</label>
          <Input
            type="number"
            min={1}
            max={house.maxGuests}
            value={guests}
            onChange={(e) => setGuests(Math.max(1, Math.min(house.maxGuests, Number(e.target.value))))}
          />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Coupon (optional)</label>
          <Input value={coupon} onChange={(e) => setCoupon(e.target.value)} placeholder="WELCOME10" />
        </div>
      </div>

      <Button variant="outline" className="mt-4 w-full" onClick={getQuote} disabled={quoting}>
        {quoting ? "Checking…" : "Check price"}
      </Button>

      {quote && (
        <div>
          <QuoteBreakdown quote={quote} />
          <Button className="mt-4 w-full" onClick={book} disabled={booking}>
            {booking ? "Booking…" : isAuthenticated ? (house.instantBook ? "Book now" : "Request to book") : "Log in to book"}
          </Button>
        </div>
      )}

      <p className="mt-3 text-center text-[11px] text-text-muted">
        Min stay {house.minStayNights} night(s){house.maxStayNights ? ` · Max ${house.maxStayNights} night(s)` : ""}
      </p>
    </div>
  );
}

export default function HouseDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ["house-detail", id],
    queryFn: () => getHouseDetail(id),
    retry: false,
  });

  if (isLoading) return <p className="p-6 text-text-secondary">Loading homestay…</p>;
  if (isError || !data?.data)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Property not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/houses">Back to search</Link>
        </Button>
      </div>
    );

  const detail = data.data;
  const house = detail.house;
  const images = detail.images ?? [];

  return (
    <div className="mx-auto max-w-5xl pb-12">
      <Link href="/houses" className="text-sm link-accent">
        ← Search
      </Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl font-semibold text-primary">{house.name}</h1>
          <p className="mt-1 flex items-center gap-2 text-sm text-text-secondary">
            <MapPin className="h-4 w-4" /> {house.addressLine1 ? `${house.addressLine1}, ` : ""}
            {house.city}, {house.country}
            <span className="ml-2 rounded-full bg-white/10 px-2 py-0.5 text-xs">{houseTypeLabel(house.houseType)}</span>
          </p>
        </div>
        {typeof detail.averageRating === "number" && detail.reviewCount > 0 && (
          <span className="flex items-center gap-1 rounded-full bg-white/5 px-3 py-1.5 text-sm text-text-primary">
            <Star className="h-4 w-4 text-amber-300" /> {detail.averageRating.toFixed(1)} ({detail.reviewCount})
          </span>
        )}
      </div>

      {images.length > 0 && (
        <div className="mt-5">
          <ImageGallery images={images} alt={house.name} />
        </div>
      )}

      <div className="mt-6 grid gap-8 lg:grid-cols-3">
        <div className="lg:col-span-2">
          <div className="flex flex-wrap gap-4 text-sm text-text-secondary">
            <span className="flex items-center gap-1"><Home className="h-4 w-4" /> {houseTypeLabel(house.houseType)}</span>
            <span className="flex items-center gap-1"><BedDouble className="h-4 w-4" /> {house.bedrooms} bedroom(s) · {house.beds} bed(s)</span>
            <span className="flex items-center gap-1"><Bath className="h-4 w-4" /> {house.bathrooms} bathroom(s)</span>
            <span className="flex items-center gap-1"><Users className="h-4 w-4" /> Sleeps {house.maxGuests}</span>
          </div>

          {house.description && <p className="mt-5 text-text-secondary">{house.description}</p>}

          {detail.amenities?.length > 0 && (
            <section className="mt-6">
              <h2 className="text-sm font-semibold text-text-primary">Amenities</h2>
              <div className="mt-2 flex flex-wrap gap-2">
                {detail.amenities.map((a) => (
                  <span key={a.key} className="rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs text-text-secondary">
                    {a.label}
                  </span>
                ))}
              </div>
            </section>
          )}

          {(house.checkInTime || house.checkOutTime || house.cancellationPolicy || house.houseRules) && (
            <section className="mt-8 rounded-2xl border border-white/10 bg-white/5 p-5">
              <h2 className="text-sm font-semibold text-text-primary">Policies</h2>
              <div className="mt-2 space-y-2 text-sm text-text-secondary">
                {(house.checkInTime || house.checkOutTime) && (
                  <p>
                    Check-in {house.checkInTime ?? "—"} · Check-out {house.checkOutTime ?? "—"}
                  </p>
                )}
                {Number(house.cleaningFee) > 0 && <p>Cleaning fee: {formatInr(Number(house.cleaningFee))}</p>}
                {Number(house.securityDeposit) > 0 && <p>Security deposit: {formatInr(Number(house.securityDeposit))} (refundable)</p>}
                {house.cancellationPolicy && <p>Cancellation: {house.cancellationPolicy}</p>}
                {house.houseRules && <p>House rules: {house.houseRules}</p>}
              </div>
            </section>
          )}

          {detail.recentReviews?.length > 0 && (
            <section className="mt-8">
              <h2 className="text-lg font-semibold text-text-primary">Guest reviews</h2>
              <div className="mt-4 space-y-3">
                {detail.recentReviews.map((rev) => (
                  <div key={rev.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
                    <div className="flex items-center gap-2">
                      <span className="flex items-center gap-1 text-sm font-medium text-text-primary">
                        <Star className="h-4 w-4 text-amber-300" /> {rev.rating}
                      </span>
                      {rev.guestName && <span className="text-xs text-text-secondary">{rev.guestName}</span>}
                    </div>
                    {rev.comment && <p className="mt-2 text-sm text-text-secondary">{rev.comment}</p>}
                    {rev.partnerReply && (
                      <p className="mt-2 rounded-lg bg-white/5 px-3 py-2 text-xs text-text-secondary">
                        <span className="font-medium text-text-primary">Host: </span>
                        {rev.partnerReply}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </section>
          )}
        </div>

        <div className="lg:sticky lg:top-6 lg:self-start">
          <BookingPanel house={house} />
        </div>
      </div>
    </div>
  );
}
