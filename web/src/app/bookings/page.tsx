"use client";

import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Navbar } from "@/components/layout/navbar";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { StayCard } from "@/components/bookings/stay-card";
import { TransportPartnerCard, type TransportOffer } from "@/components/bookings/transport-partner-card";
import { searchInventories } from "@/lib/api/bookings";

const DEMO_TRANSPORT: TransportOffer[] = [
  { id: "t1", providerName: "Himalayan Cabs", vehicleType: "SUV · 6 seater", capacity: 6, price: 4500, rating: 4.8, pickup: "Manali Bus Stand", drop: "Solang Valley" },
  { id: "t2", providerName: "Valley Taxi Co.", vehicleType: "Sedan", capacity: 4, price: 2800, rating: 4.5, pickup: "Old Manali", drop: "Rohtang Pass" },
];

function BookingsSearchContent() {
  const searchParams = useSearchParams();
  const tripId = searchParams.get("tripId");
  const mode = searchParams.get("mode") ?? "stay";
  const city = searchParams.get("city") ?? "Manali";
  const budget = searchParams.get("budget");
  const nights = parseInt(searchParams.get("nights") ?? "2", 10);

  const [cityInput, setCityInput] = useState(city);
  const [type, setType] = useState("");
  const [selectedTransport, setSelectedTransport] = useState<string | null>(null);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["inventories", cityInput, type],
    queryFn: () => searchInventories({ city: cityInput, type: type || undefined }),
  });

  const items = data?.data?.content ?? [];
  const tripBudget = budget ? parseFloat(budget) : undefined;

  return (
    <main className="mx-auto max-w-7xl px-4 pt-4 sm:px-6">
        {tripId && (
          <Link href={`/trips/${tripId}`} className="text-sm link-accent">← Back to itinerary</Link>
        )}
        <h1 className="mt-2 font-display text-3xl font-semibold text-primary">
          {mode === "transport" ? "Book transport" : "Book stays"}
        </h1>
        <p className="mt-2 text-text-secondary">
          {tripBudget ? `Budget filter up to ₹${tripBudget.toLocaleString("en-IN")} applied from your trip` : "Real-time availability · Secure booking"}
        </p>

        {mode !== "transport" && (
          <div className="mt-8 flex flex-col gap-4 sm:flex-row">
            <Input placeholder="City" value={cityInput} onChange={(e) => setCityInput(e.target.value)} />
            <select
              className="rounded-[12px] border border-border bg-surface px-4 py-2 text-sm"
              value={type}
              onChange={(e) => setType(e.target.value)}
            >
              <option value="">All types</option>
              <option value="HOTEL_ROOM">Hotels</option>
              <option value="HOSTEL_BED">Hostels</option>
              <option value="LOCAL_HOUSE">Homestays</option>
            </select>
            <Button onClick={() => refetch()}>Search</Button>
            <Link href="/bookings/history"><Button variant="outline">My bookings</Button></Link>
          </div>
        )}

        {mode === "transport" ? (
          <div className="mt-10 space-y-4">
            {DEMO_TRANSPORT.map((o) => (
              <TransportPartnerCard
                key={o.id}
                offer={o}
                selected={selectedTransport === o.id}
                onSelect={() => setSelectedTransport(o.id)}
              />
            ))}
            {selectedTransport && (
              <Link href={`/bookings/checkout?transport=${selectedTransport}&tripId=${tripId ?? ""}&amount=4500`}>
                <Button className="w-full sm:w-auto">Continue to payment</Button>
              </Link>
            )}
          </div>
        ) : isLoading ? (
          <p className="mt-12 text-text-secondary">Loading listings…</p>
        ) : (
          <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {items.map((item) => (
              <StayCard
                key={item.id}
                item={item}
                nights={nights}
                tripBudget={tripBudget}
                selectHref={
                  tripId
                    ? `/bookings/${item.id}?tripId=${tripId}&nights=${nights}`
                    : `/bookings/${item.id}?nights=${nights}`
                }
              />
            ))}
          </div>
        )}
        {!isLoading && mode !== "transport" && items.length === 0 && (
          <p className="mt-12 text-center text-text-secondary">No listings found.</p>
        )}

        <div className="mt-12 border-t border-border pt-8 text-center">
          <Link href="/partner/onboard" className="text-sm link-accent">List your property as a partner →</Link>
        </div>
    </main>
  );
}

export default function BookingsSearchPage() {
  return (
    <div className="page-shell min-h-screen pb-20">
      <Navbar />
      <Suspense fallback={<main className="px-4 pt-24 text-text-secondary">Loading…</main>}>
        <BookingsSearchContent />
      </Suspense>
    </div>
  );
}
