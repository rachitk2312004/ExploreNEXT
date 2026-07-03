"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { formatInr } from "@/lib/trips/format";
import {
  searchBikes,
  BIKE_CATEGORIES,
  BIKE_SORTS,
  labelize,
  type Bike,
  type BikeCategory,
  type BikeSearchParams,
} from "@/lib/api/bikes";
import { Bike as BikeIcon, MapPin, Search, Star } from "lucide-react";

function toIsoLocal(dt: string) {
  if (!dt) return undefined;
  return new Date(dt).toISOString();
}

export default function BikeSearchPage() {
  const [city, setCity] = useState("");
  const [category, setCategory] = useState<BikeCategory | "">("");
  const [pickupAt, setPickupAt] = useState("");
  const [returnAt, setReturnAt] = useState("");
  const [sort, setSort] = useState("FEATURED");
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState<BikeSearchParams>({ page: 0, size: 12, sort: "FEATURED" });

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ["bike-search", query],
    queryFn: () => searchBikes(query),
  });

  const result = data?.data;
  const bikes: Bike[] = result?.content ?? [];

  const onSearch = () => {
    setPage(0);
    setQuery({
      city: city.trim() || undefined,
      category: category || undefined,
      pickupAt: toIsoLocal(pickupAt),
      returnAt: toIsoLocal(returnAt),
      sort,
      page: 0,
      size: 12,
    });
  };

  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";

  return (
    <div className="mx-auto max-w-6xl pb-12">
      <h1 className="font-display text-2xl font-semibold text-primary">Rent a bike</h1>
      <p className="text-text-secondary">Search two-wheelers by city, dates, and category.</p>

      <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-5">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <label className="mb-1 block text-xs text-text-secondary">City</label>
            <Input value={city} onChange={(e) => setCity(e.target.value)} placeholder="Goa" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Category</label>
            <select className={selectCls} value={category} onChange={(e) => setCategory(e.target.value as BikeCategory | "")}>
              <option value="">Any</option>
              {BIKE_CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Pickup</label>
            <Input type="datetime-local" value={pickupAt} onChange={(e) => setPickupAt(e.target.value)} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Return</label>
            <Input type="datetime-local" value={returnAt} onChange={(e) => setReturnAt(e.target.value)} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Sort</label>
            <select className={selectCls} value={sort} onChange={(e) => setSort(e.target.value)}>
              {BIKE_SORTS.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
            </select>
          </div>
        </div>
        <div className="mt-4">
          <Button onClick={onSearch}><Search className="h-4 w-4" /> Search bikes</Button>
        </div>
      </div>

      <div className="mt-8">
        {isLoading || isFetching ? (
          <p className="text-text-secondary">Searching…</p>
        ) : bikes.length === 0 ? (
          <p className="text-text-secondary">No bikes found. Try different dates or city.</p>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {bikes.map((b) => (
              <Link
                key={b.id}
                href={`/bikes/${b.id}?pickup=${encodeURIComponent(pickupAt)}&return=${encodeURIComponent(returnAt)}`}
                className="rounded-2xl border border-white/10 bg-white/5 p-4 transition hover:border-primary/40"
              >
                <div className="flex items-start gap-3">
                  <BikeIcon className="h-8 w-8 text-text-muted" />
                  <div>
                    <h3 className="font-semibold text-text-primary">{b.name}</h3>
                    <p className="text-sm text-text-secondary">{labelize(b.category)}{b.brand && ` · ${b.brand}`}</p>
                    {b.helmetIncluded && <p className="mt-1 text-xs text-emerald-300">Helmet included</p>}
                    {(b.fullDayRate ?? 0) > 0 && (
                      <p className="mt-2 font-medium text-text-primary">{formatInr(b.fullDayRate!)}/day</p>
                    )}
                  </div>
                </div>
              </Link>
            ))}
          </div>
        )}

        {result && result.totalPages > 1 && (
          <div className="mt-6 flex justify-center gap-2">
            <Button size="sm" variant="outline" disabled={page === 0} onClick={() => { setPage((p) => p - 1); setQuery((q) => ({ ...q, page: page - 1 })); }}>Previous</Button>
            <Button size="sm" variant="outline" disabled={result.last} onClick={() => { setPage((p) => p + 1); setQuery((q) => ({ ...q, page: page + 1 })); }}>Next</Button>
          </div>
        )}
      </div>
    </div>
  );
}
