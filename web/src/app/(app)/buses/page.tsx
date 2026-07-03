"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { formatInr } from "@/lib/trips/format";
import {
  searchBusTrips,
  BUS_TRIP_SORTS,
  BUS_TYPES,
  labelize,
  type BusSearchParams,
  type BusTrip,
  type BusType,
} from "@/lib/api/buses";
import { Bus, Clock, MapPin, Search, Users } from "lucide-react";

export default function BusSearchPage() {
  const today = new Date().toISOString().slice(0, 10);
  const [origin, setOrigin] = useState("");
  const [destination, setDestination] = useState("");
  const [travelDate, setTravelDate] = useState(today);
  const [busType, setBusType] = useState<"" | BusType>("");
  const [minSeats, setMinSeats] = useState("1");
  const [sort, setSort] = useState("DEPARTURE_ASC");
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState<BusSearchParams>({ travelDate: today, sort: "DEPARTURE_ASC", page: 0, size: 12, minSeats: 1 });

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ["bus-search", query],
    queryFn: () => searchBusTrips(query),
  });

  const result = data?.data;
  const trips: BusTrip[] = result?.content ?? [];

  const onSearch = () => {
    setPage(0);
    setQuery({
      origin: origin.trim() || undefined,
      destination: destination.trim() || undefined,
      travelDate: travelDate || undefined,
      busType: busType || undefined,
      minSeats: minSeats ? Number(minSeats) : 1,
      sort,
      page: 0,
      size: 12,
    });
  };

  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";

  return (
    <div className="mx-auto max-w-6xl pb-12">
      <h1 className="font-display text-2xl font-semibold text-primary">Book a bus</h1>
      <p className="text-text-secondary">Search intercity trips and pick your seats.</p>

      <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-5">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <label className="mb-1 block text-xs text-text-secondary">From</label>
            <Input value={origin} onChange={(e) => setOrigin(e.target.value)} placeholder="Mumbai" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">To</label>
            <Input value={destination} onChange={(e) => setDestination(e.target.value)} placeholder="Pune" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Travel date</label>
            <Input type="date" value={travelDate} onChange={(e) => setTravelDate(e.target.value)} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Bus type</label>
            <select className={selectCls} value={busType} onChange={(e) => setBusType(e.target.value as "" | BusType)}>
              <option value="">Any</option>
              {BUS_TYPES.map((t) => (
                <option key={t.value} value={t.value}>{t.label}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Min seats</label>
            <Input type="number" value={minSeats} onChange={(e) => setMinSeats(e.target.value)} min={1} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Sort</label>
            <select className={selectCls} value={sort} onChange={(e) => setSort(e.target.value)}>
              {BUS_TRIP_SORTS.map((s) => (
                <option key={s.value} value={s.value}>{s.label}</option>
              ))}
            </select>
          </div>
        </div>
        <div className="mt-4">
          <Button onClick={onSearch}><Search className="h-4 w-4" /> Search trips</Button>
        </div>
      </div>

      {isLoading || isFetching ? (
        <p className="mt-8 text-text-secondary">Searching trips…</p>
      ) : trips.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-dashed border-white/15 p-10 text-center">
          <Bus className="mx-auto h-10 w-10 text-text-muted" />
          <p className="mt-3 text-text-secondary">No trips match your search.</p>
        </div>
      ) : (
        <>
          <div className="mt-8 space-y-4">
            {trips.map((t) => (
              <Link
                key={t.id}
                href={`/buses/${t.id}`}
                className="group flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-white/10 bg-white/5 p-5 transition hover:border-white/20"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <h3 className="font-semibold text-text-primary group-hover:text-primary">
                      {t.origin} → {t.destination}
                    </h3>
                    {t.busType && (
                      <span className="rounded bg-white/10 px-2 py-0.5 text-[10px] text-text-secondary">{labelize(t.busType)}</span>
                    )}
                  </div>
                  <p className="mt-1 text-sm text-text-secondary">{t.operatorName}{t.busName && ` · ${t.busName}`}</p>
                  <div className="mt-2 flex flex-wrap gap-4 text-xs text-text-muted">
                    <span className="flex items-center gap-1"><Clock className="h-3.5 w-3.5" /> {new Date(t.departureAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })} – {new Date(t.arrivalAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}</span>
                    <span className="flex items-center gap-1"><Users className="h-3.5 w-3.5" /> {t.availableSeats} seats left</span>
                    <span className="flex items-center gap-1"><MapPin className="h-3.5 w-3.5" /> {new Date(t.departureAt).toLocaleDateString()}</span>
                  </div>
                </div>
                <div className="text-right">
                  <p className="text-lg font-semibold text-text-primary">{formatInr(t.baseFare ?? t.seaterFare ?? 0)}</p>
                  <p className="text-xs text-text-muted">per seat</p>
                </div>
              </Link>
            ))}
          </div>

          {result && result.totalPages > 1 && (
            <div className="mt-8 flex justify-center gap-2">
              <Button variant="outline" disabled={page === 0} onClick={() => { setPage((p) => p - 1); setQuery({ ...query, page: page - 1 }); }}>Previous</Button>
              <Button variant="outline" disabled={result.last} onClick={() => { setPage((p) => p + 1); setQuery({ ...query, page: page + 1 }); }}>Next</Button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
