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
import {
  createHotelBooking,
  getHotelDetail,
  quoteRoom,
  type HotelRoom,
  type PriceBreakdown,
} from "@/lib/api/hotels";
import { newBookingIdempotencyKey } from "@/lib/booking-idempotency";
import { completeProviderCheckout } from "@/lib/checkout";
import { MapPin, Star, Users } from "lucide-react";

function isoDate(offsetDays: number) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  return d.toISOString().slice(0, 10);
}

function RoomBooking({ room, hotelId }: { room: HotelRoom; hotelId: string }) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [checkIn, setCheckIn] = useState(isoDate(1));
  const [checkOut, setCheckOut] = useState(isoDate(2));
  const [rooms, setRooms] = useState(1);
  const [guests, setGuests] = useState(2);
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
    setQuoting(true);
    try {
      const res = await quoteRoom({
        roomId: room.id,
        checkIn,
        checkOut,
        rooms,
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
    setBooking(true);
    try {
      if (!attemptKeyRef.current) {
        attemptKeyRef.current = newBookingIdempotencyKey(`web-hotel-${room.id}`);
      }
      const res = await createHotelBooking({
        roomId: room.id,
        checkIn,
        checkOut,
        rooms,
        guests,
        couponCode: coupon.trim() || undefined,
        idempotencyKey: attemptKeyRef.current,
      });
      const booking = res.data;
      if (booking?.checkout) {
        await completeProviderCheckout(booking.checkout, {
          description: `${booking.hotelName ?? "Hotel"} · ${booking.roomName ?? "Room"}`,
        });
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
    <div className="rounded-xl border border-white/10 bg-white/5 p-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0">
          <h4 className="font-semibold text-text-primary">{room.name}</h4>
          {room.category && <p className="text-xs text-text-secondary">{room.category}</p>}
          <p className="mt-1 flex items-center gap-1 text-xs text-text-secondary">
            <Users className="h-3.5 w-3.5" /> Sleeps {room.maxGuests} · {room.beds} bed(s) · {room.bathrooms} bath
          </p>
          {room.description && <p className="mt-2 text-sm text-text-secondary">{room.description}</p>}
          {room.amenities?.length > 0 && (
            <div className="mt-2 flex flex-wrap gap-1.5">
              {room.amenities.slice(0, 8).map((a) => (
                <span key={a} className="rounded-full bg-white/5 px-2 py-0.5 text-[10px] text-text-secondary">
                  {a}
                </span>
              ))}
            </div>
          )}
        </div>
        <div className="text-right">
          <div className="text-lg font-semibold text-text-primary">{formatInr(Number(room.basePrice))}</div>
          <div className="text-xs text-text-secondary">per night</div>
        </div>
      </div>

      <div className="mt-4 grid gap-3 sm:grid-cols-4">
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Check-in</label>
          <Input type="date" value={checkIn} onChange={(e) => setCheckIn(e.target.value)} />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Check-out</label>
          <Input type="date" value={checkOut} onChange={(e) => setCheckOut(e.target.value)} />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Rooms</label>
          <Input type="number" min={1} value={rooms} onChange={(e) => setRooms(Math.max(1, Number(e.target.value)))} />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Guests</label>
          <Input type="number" min={1} value={guests} onChange={(e) => setGuests(Math.max(1, Number(e.target.value)))} />
        </div>
      </div>

      <div className="mt-3 flex flex-wrap items-end gap-3">
        <div className="flex-1 min-w-[140px]">
          <label className="mb-1 block text-xs text-text-secondary">Coupon (optional)</label>
          <Input value={coupon} onChange={(e) => setCoupon(e.target.value)} placeholder="WELCOME10" />
        </div>
        <Button variant="outline" onClick={getQuote} disabled={quoting}>
          {quoting ? "Checking…" : "Check price"}
        </Button>
      </div>

      {quote && (
        <div className="mt-4 rounded-xl border border-white/10 bg-background/40 p-4">
          <h5 className="text-sm font-semibold text-text-primary">Price breakdown</h5>
          <dl className="mt-2 space-y-1 text-sm">
            <Row label={`Room subtotal (${quote.nights} night × ${quote.rooms})`} value={quote.roomSubtotal} />
            {Number(quote.discountAmount) > 0 && <Row label="Discount" value={-Number(quote.discountAmount)} />}
            {Number(quote.couponAmount) > 0 && (
              <Row label={`Coupon ${quote.couponCode ?? ""}`} value={-Number(quote.couponAmount)} />
            )}
            {Number(quote.extraGuestAmount) > 0 && <Row label="Extra guest" value={quote.extraGuestAmount} />}
            {Number(quote.extraBedAmount) > 0 && <Row label="Extra bed" value={quote.extraBedAmount} />}
            {Number(quote.cleaningFee) > 0 && <Row label="Cleaning fee" value={quote.cleaningFee} />}
            {Number(quote.serviceFee) > 0 && <Row label="Service fee" value={quote.serviceFee} />}
            {Number(quote.platformFee) > 0 && <Row label="Platform fee" value={quote.platformFee} />}
            {Number(quote.taxAmount) > 0 && (
              <Row label={`Taxes / GST (${Number(quote.taxPercent)}%)`} value={quote.taxAmount} />
            )}
            <div className="my-2 border-t border-white/10" />
            <Row label="Total payable" value={quote.total} bold />
            {Number(quote.securityDeposit) > 0 && (
              <p className="pt-1 text-xs text-text-secondary">
                + {formatInr(Number(quote.securityDeposit))} refundable security deposit
              </p>
            )}
          </dl>
          <Button className="mt-4 w-full" onClick={book} disabled={booking}>
            {booking ? "Booking…" : isAuthenticated ? "Confirm booking" : "Log in to book"}
          </Button>
          {!isAuthenticated && (
            <Link href={`/login?redirect=/hotels/${hotelId}`} className="mt-2 block text-center text-xs link-accent">
              Go to login
            </Link>
          )}
        </div>
      )}
    </div>
  );
}

function Row({ label, value, bold }: { label: string; value: number | string; bold?: boolean }) {
  return (
    <div className={`flex items-center justify-between ${bold ? "font-semibold text-text-primary" : "text-text-secondary"}`}>
      <dt>{label}</dt>
      <dd>{formatInr(Number(value))}</dd>
    </div>
  );
}

export default function HotelDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ["hotel-detail", id],
    queryFn: () => getHotelDetail(id),
    retry: false,
  });

  if (isLoading) return <p className="p-6 text-text-secondary">Loading hotel…</p>;
  if (isError || !data?.data)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Hotel not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/hotels">Back to search</Link>
        </Button>
      </div>
    );

  const detail = data.data;
  const hotel = detail.hotel;
  const images = detail.images ?? [];
  const rooms = (detail.rooms ?? []).filter((r) => r.visible && r.active);

  return (
    <div className="mx-auto max-w-5xl pb-12">
      <Link href="/hotels" className="text-sm link-accent">
        ← Search
      </Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl font-semibold text-primary">{hotel.name}</h1>
          <p className="mt-1 flex items-center gap-2 text-sm text-text-secondary">
            <MapPin className="h-4 w-4" /> {hotel.addressLine1 ? `${hotel.addressLine1}, ` : ""}
            {hotel.city}, {hotel.country}
            {hotel.starRating ? <span className="ml-2">{hotel.starRating}★</span> : null}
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
          <ImageGallery images={images} alt={hotel.name} />
        </div>
      )}

      {hotel.description && <p className="mt-5 text-text-secondary">{hotel.description}</p>}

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

      <section className="mt-8">
        <h2 className="text-lg font-semibold text-text-primary">Available rooms</h2>
        {rooms.length === 0 ? (
          <p className="mt-2 text-sm text-text-secondary">No rooms are currently available.</p>
        ) : (
          <div className="mt-4 space-y-4">
            {rooms.map((r) => (
              <RoomBooking key={r.id} room={r} hotelId={id} />
            ))}
          </div>
        )}
      </section>

      {(hotel.checkInTime || hotel.checkOutTime || hotel.cancellationPolicy || hotel.propertyRules) && (
        <section className="mt-8 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="text-sm font-semibold text-text-primary">Policies</h2>
          <div className="mt-2 space-y-2 text-sm text-text-secondary">
            {(hotel.checkInTime || hotel.checkOutTime) && (
              <p>
                Check-in {hotel.checkInTime ?? "—"} · Check-out {hotel.checkOutTime ?? "—"}
              </p>
            )}
            {hotel.cancellationPolicy && <p>Cancellation: {hotel.cancellationPolicy}</p>}
            {hotel.propertyRules && <p>House rules: {hotel.propertyRules}</p>}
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
  );
}
