"use client";

import { useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { useQuery } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { formatInr } from "@/lib/trips/format";
import {
  searchTaxis,
  VEHICLE_CATEGORIES,
  labelize,
  type TaxiSearchParams,
  type TaxiOperatorSummary,
  type VehicleCategory,
} from "@/lib/api/taxis";
import { Car, MapPin, Search, Star } from "lucide-react";

const SORTS = [
  { value: "FEATURED", label: "Featured" },
  { value: "RATING", label: "Top rated" },
  { value: "PRICE_ASC", label: "Price: low to high" },
  { value: "PRICE_DESC", label: "Price: high to low" },
  { value: "NEWEST", label: "Newest" },
];

export default function TaxiSearchPage() {
  const [city, setCity] = useState("");
  const [category, setCategory] = useState<"" | VehicleCategory>("");
  const [minSeats, setMinSeats] = useState("");
  const [minRating, setMinRating] = useState("");
  const [availableOnly, setAvailableOnly] = useState(true);
  const [sort, setSort] = useState("FEATURED");
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState<TaxiSearchParams>({ sort: "FEATURED", page: 0, size: 12, availableOnly: true });

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ["taxi-search", query],
    queryFn: () => searchTaxis(query),
  });

  const result = data?.data;
  const operators: TaxiOperatorSummary[] = result?.content ?? [];

  const onSearch = () => {
    setPage(0);
    setQuery({
      city: city.trim() || undefined,
      category: category || undefined,
      minSeats: minSeats ? Number(minSeats) : undefined,
      minRating: minRating ? Number(minRating) : undefined,
      availableOnly: availableOnly || undefined,
      sort,
      page: 0,
      size: 12,
    });
  };

  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";

  return (
    <div className="mx-auto max-w-6xl pb-12">
      <h1 className="font-display text-2xl font-semibold text-primary">Book a taxi</h1>
      <p className="text-text-secondary">Find verified operators with live fleet availability.</p>

      <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-5">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div>
            <label className="mb-1 block text-xs text-text-secondary">City</label>
            <Input value={city} onChange={(e) => setCity(e.target.value)} placeholder="Delhi" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Vehicle category</label>
            <select className={selectCls} value={category} onChange={(e) => setCategory(e.target.value as "" | VehicleCategory)}>
              <option value="">Any</option>
              {VEHICLE_CATEGORIES.map((c) => (
                <option key={c.value} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Min seats</label>
            <Input type="number" value={minSeats} onChange={(e) => setMinSeats(e.target.value)} placeholder="4" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Sort</label>
            <select className={selectCls} value={sort} onChange={(e) => setSort(e.target.value)}>
              {SORTS.map((s) => (
                <option key={s.value} value={s.value}>
                  {s.label}
                </option>
              ))}
            </select>
          </div>
        </div>
        <div className="mt-4 flex flex-wrap items-center gap-4">
          <label className="flex items-center gap-2 text-sm text-text-secondary">
            <input type="checkbox" checked={availableOnly} onChange={(e) => setAvailableOnly(e.target.checked)} />
            Available drivers only
          </label>
          <Button onClick={onSearch}>
            <Search className="h-4 w-4" /> Search
          </Button>
        </div>
      </div>

      {isLoading || isFetching ? (
        <p className="mt-8 text-text-secondary">Searching operators…</p>
      ) : operators.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-dashed border-white/15 p-10 text-center">
          <Car className="mx-auto h-10 w-10 text-text-muted" />
          <p className="mt-3 text-text-secondary">No operators match your filters.</p>
        </div>
      ) : (
        <>
          <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {operators.map((o) => (
              <Link
                key={o.id}
                href={`/taxis/book?operator=${o.id}`}
                className="group overflow-hidden rounded-2xl border border-white/10 bg-white/5 transition hover:border-white/20"
              >
                <div className="relative h-36 bg-white/5">
                  {o.thumbnailUrl ? (
                    <Image src={o.thumbnailUrl} alt={o.name} fill className="object-cover" unoptimized />
                  ) : (
                    <div className="flex h-full items-center justify-center">
                      <Car className="h-10 w-10 text-text-muted" />
                    </div>
                  )}
                  {o.featured && (
                    <span className="absolute left-2 top-2 rounded-full bg-amber-500/90 px-2 py-0.5 text-[10px] font-semibold text-white">
                      Featured
                    </span>
                  )}
                </div>
                <div className="p-4">
                  <h3 className="font-semibold text-text-primary group-hover:text-primary">{o.name}</h3>
                  <p className="mt-1 flex items-center gap-1 text-xs text-text-secondary">
                    <MapPin className="h-3 w-3" /> {o.baseCity}
                  </p>
                  <div className="mt-2 flex flex-wrap gap-1">
                    {o.categories.map((c) => (
                      <span key={c} className="rounded bg-white/10 px-1.5 py-0.5 text-[10px] text-text-secondary">
                        {labelize(c)}
                      </span>
                    ))}
                  </div>
                  <div className="mt-3 flex items-center justify-between text-xs">
                    <span className="font-medium text-text-primary">
                      from {formatInr(o.startingPerKmRate ?? 0)}/km
                    </span>
                    {typeof o.averageRating === "number" && (
                      <span className="flex items-center gap-1 text-text-secondary">
                        <Star className="h-3 w-3 text-amber-300" /> {o.averageRating.toFixed(1)}
                      </span>
                    )}
                  </div>
                  <p className="mt-1 text-[11px] text-text-muted">{o.availableDrivers} driver(s) available · up to {o.maxSeats} seats</p>
                </div>
              </Link>
            ))}
          </div>

          {result && result.totalPages > 1 && (
            <div className="mt-8 flex justify-center gap-2">
              <Button variant="outline" disabled={page === 0} onClick={() => { setPage((p) => p - 1); setQuery({ ...query, page: page - 1 }); }}>
                Previous
              </Button>
              <Button variant="outline" disabled={result.last} onClick={() => { setPage((p) => p + 1); setQuery({ ...query, page: page + 1 }); }}>
                Next
              </Button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
