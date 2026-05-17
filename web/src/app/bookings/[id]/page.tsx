"use client";

import { use, useState, Suspense } from "react";
import { useSearchParams } from "next/navigation";
import { useQuery, useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Navbar } from "@/components/layout/navbar";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { AvailabilityBadge } from "@/components/bookings/availability-badge";
import { getInventory, reserveBooking } from "@/lib/api/bookings";
import { formatInr } from "@/lib/trips/format";
import { useAuthStore } from "@/store/auth-store";
import { MapPin, Star } from "lucide-react";
import { cn } from "@/lib/utils";

const ROOM_OPTIONS = [
  { id: "std", label: "Standard Double", priceMul: 1 },
  { id: "dlx", label: "Deluxe Mountain View", priceMul: 1.35 },
  { id: "ste", label: "Suite", priceMul: 1.8 },
];

function BookingDetailInner({ id }: { id: string }) {
  const router = useRouter();
  const searchParams = useSearchParams();
  const tripId = searchParams.get("tripId");
  const nights = parseInt(searchParams.get("nights") ?? "2", 10);
  const { isAuthenticated } = useAuthStore();
  const [checkIn, setCheckIn] = useState("");
  const [checkOut, setCheckOut] = useState("");
  const [guests, setGuests] = useState(2);
  const [roomId, setRoomId] = useState("std");
  const [guestName, setGuestName] = useState("");

  const { data, isLoading } = useQuery({
    queryKey: ["inventory", id],
    queryFn: () => getInventory(id),
  });

  const item = data?.data;
  const room = ROOM_OPTIONS.find((r) => r.id === roomId) ?? ROOM_OPTIONS[0];
  const nightly = item ? item.basePrice * room.priceMul : 0;
  const total = nightly * nights;
  const unitsLeft = id.charCodeAt(0) % 5 || 2;

  const reserve = useMutation({
    mutationFn: async () => {
      const res = await reserveBooking({
        inventoryId: id,
        checkIn: new Date(checkIn).toISOString(),
        checkOut: new Date(checkOut).toISOString(),
        guestCount: guests,
        notes: guestName ? `Guest: ${guestName}` : undefined,
      });
      return res.data!;
    },
    onSuccess: (b) => {
      router.push(`/bookings/checkout?bookingId=${b.id}&amount=${b.totalAmount}&tripId=${tripId ?? ""}&title=${encodeURIComponent(item?.name ?? "Stay")}`);
    },
  });

  if (isLoading) {
    return <p className="pt-24 text-center text-text-secondary">Loading…</p>;
  }
  if (!item) {
    return <p className="pt-24 text-center text-primary">Listing not found</p>;
  }

  return (
    <main className="mx-auto max-w-4xl px-4 pb-20 pt-24">
      <Link href={tripId ? `/bookings?tripId=${tripId}&city=${item.city}` : "/bookings"} className="text-sm link-accent">
        ← Back
      </Link>
      <div className="mt-4 flex flex-wrap items-start justify-between gap-4">
        <div>
          <AvailabilityBadge unitsLeft={unitsLeft} />
          <h1 className="mt-2 font-display text-3xl font-semibold text-primary">{item.name}</h1>
          <p className="mt-2 flex items-center gap-2 text-text-secondary">
            <MapPin className="h-4 w-4" /> {item.city} · <Star className="h-4 w-4 fill-accent text-accent" /> 4.6
          </p>
        </div>
        <p className="font-mono-data text-2xl font-semibold text-primary">
          {formatInr(item.basePrice)}<span className="text-sm font-normal text-text-secondary">/night</span>
        </p>
      </div>

      <section className="card-tactile mt-8 p-6">
        <h2 className="font-semibold text-primary">Select room type</h2>
        <ul className="mt-4 space-y-2">
          {ROOM_OPTIONS.map((r) => (
            <li key={r.id}>
              <button
                type="button"
                onClick={() => setRoomId(r.id)}
                className={cn(
                  "flex w-full items-center justify-between rounded-[12px] border p-4 text-left",
                  roomId === r.id ? "border-accent bg-accent/8" : "border-border"
                )}
              >
                <span className="font-medium text-primary">{r.label}</span>
                <span className="font-mono-data text-primary">
                  {formatInr(item.basePrice * r.priceMul)}/night × {nights} = {formatInr(item.basePrice * r.priceMul * nights)}
                </span>
              </button>
            </li>
          ))}
        </ul>
      </section>

      <section className="card-tactile mt-6 p-6">
        <h2 className="font-semibold text-primary">Dates & guests</h2>
        {!isAuthenticated ? (
          <p className="mt-4 text-text-secondary">
            <Link href="/login" className="link-accent">Log in</Link> to book
          </p>
        ) : (
          <div className="mt-4 space-y-4">
            <div className="grid grid-cols-2 gap-4">
              <div><Label>Check-in</Label><Input type="date" value={checkIn} onChange={(e) => setCheckIn(e.target.value)} /></div>
              <div><Label>Check-out</Label><Input type="date" value={checkOut} onChange={(e) => setCheckOut(e.target.value)} /></div>
            </div>
            <div><Label>Guests</Label><Input type="number" min={1} value={guests} onChange={(e) => setGuests(parseInt(e.target.value, 10))} /></div>
            <div>
              <Label>Primary guest (from trip)</Label>
              <Input placeholder="Auto-filled from trip members" value={guestName} onChange={(e) => setGuestName(e.target.value)} />
            </div>
            <p className="text-sm text-text-secondary">Total: <strong className="text-primary">{formatInr(total)}</strong></p>
            <Button
              className="w-full"
              disabled={reserve.isPending || !checkIn || !checkOut}
              onClick={() => reserve.mutate()}
            >
              {reserve.isPending ? "Reserving…" : "Continue to payment"}
            </Button>
          </div>
        )}
      </section>
    </main>
  );
}

export default function BookingDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <div className="page-shell min-h-screen">
      <Navbar />
      <Suspense fallback={<p className="pt-24 text-center">Loading…</p>}>
        <BookingDetailInner id={id} />
      </Suspense>
    </div>
  );
}
