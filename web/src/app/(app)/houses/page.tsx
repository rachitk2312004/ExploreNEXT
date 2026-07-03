"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { useQuery } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { formatInr } from "@/lib/trips/format";
import { cn } from "@/lib/utils";
import {
  listHouseAmenities,
  searchHouses,
  houseTypeLabel,
  HOUSE_TYPES,
  type HouseSearchParams,
  type HouseSummary,
  type HouseType,
} from "@/lib/api/houses";
import { Home, MapPin, RotateCcw, Search, Star } from "lucide-react";

const SORTS = [
  { value: "POPULARITY", label: "Most popular" },
  { value: "PRICE_ASC", label: "Price: low to high" },
  { value: "PRICE_DESC", label: "Price: high to low" },
  { value: "RATING", label: "Top rated" },
  { value: "NEWEST", label: "Newest" },
  { value: "FEATURED", label: "Featured" },
];

const STORAGE_KEY = "house-search-filters";

interface FormState {
  city: string;
  propertyType: "" | HouseType;
  checkIn: string;
  checkOut: string;
  guests: string;
  minBedrooms: string;
  minBathrooms: string;
  minPrice: string;
  maxPrice: string;
  minRating: string;
  instantBook: boolean;
  sort: string;
  amenities: string[];
}

const DEFAULT_FORM: FormState = {
  city: "",
  propertyType: "",
  checkIn: "",
  checkOut: "",
  guests: "",
  minBedrooms: "",
  minBathrooms: "",
  minPrice: "",
  maxPrice: "",
  minRating: "",
  instantBook: false,
  sort: "POPULARITY",
  amenities: [],
};

function toQuery(form: FormState, page: number): HouseSearchParams {
  return {
    city: form.city.trim() || undefined,
    propertyType: form.propertyType || undefined,
    checkIn: form.checkIn || undefined,
    checkOut: form.checkOut || undefined,
    guests: form.guests ? Number(form.guests) : undefined,
    minBedrooms: form.minBedrooms ? Number(form.minBedrooms) : undefined,
    minBathrooms: form.minBathrooms ? Number(form.minBathrooms) : undefined,
    minPrice: form.minPrice ? Number(form.minPrice) : undefined,
    maxPrice: form.maxPrice ? Number(form.maxPrice) : undefined,
    minRating: form.minRating ? Number(form.minRating) : undefined,
    instantBook: form.instantBook || undefined,
    amenities: form.amenities.length ? form.amenities.join(",") : undefined,
    sort: form.sort,
    page,
    size: 12,
  };
}

export default function HouseSearchPage() {
  const [form, setForm] = useState<FormState>(DEFAULT_FORM);
  const [query, setQuery] = useState<HouseSearchParams>(toQuery(DEFAULT_FORM, 0));
  const [page, setPage] = useState(0);
  const [restored, setRestored] = useState(false);

  useEffect(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const saved = { ...DEFAULT_FORM, ...(JSON.parse(raw) as Partial<FormState>) };
        setForm(saved);
        setQuery(toQuery(saved, 0));
      }
    } catch {
      /* ignore corrupt storage */
    }
    setRestored(true);
  }, []);

  const { data: amenitiesRes } = useQuery({
    queryKey: ["house-amenities"],
    queryFn: () => listHouseAmenities(),
    staleTime: 1000 * 60 * 10,
  });
  const amenityCatalog = amenitiesRes?.data ?? [];

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ["house-search", query, page],
    queryFn: () => searchHouses({ ...query, page, size: 12 }),
    enabled: restored,
  });

  const result = data?.data;
  const houses: HouseSummary[] = result?.content ?? [];

  const persist = (next: FormState) => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    } catch {
      /* ignore */
    }
  };

  const runSearch = (next: FormState = form) => {
    setPage(0);
    setQuery(toQuery(next, 0));
    persist(next);
  };

  const changeSort = (sort: string) => {
    const next = { ...form, sort };
    setForm(next);
    runSearch(next);
  };

  const toggleAmenity = (key: string) => {
    const next = {
      ...form,
      amenities: form.amenities.includes(key) ? form.amenities.filter((a) => a !== key) : [...form.amenities, key],
    };
    setForm(next);
    runSearch(next);
  };

  const reset = () => {
    setForm(DEFAULT_FORM);
    setPage(0);
    setQuery(toQuery(DEFAULT_FORM, 0));
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch {
      /* ignore */
    }
  };

  const loading = isLoading || isFetching;
  const hasFilters = useMemo(() => JSON.stringify(form) !== JSON.stringify(DEFAULT_FORM), [form]);

  return (
    <div className="mx-auto max-w-6xl pb-12">
      <h1 className="font-display text-2xl font-semibold text-primary">Find a homestay</h1>
      <p className="text-text-secondary">Book entire houses, villas, cottages, and apartments.</p>

      <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-5">
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="lg:col-span-2">
            <label className="mb-1 block text-xs text-text-secondary">City</label>
            <Input value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} placeholder="Manali, Goa…" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Check-in</label>
            <Input type="date" value={form.checkIn} onChange={(e) => setForm({ ...form, checkIn: e.target.value })} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Check-out</label>
            <Input type="date" value={form.checkOut} onChange={(e) => setForm({ ...form, checkOut: e.target.value })} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Guests</label>
            <Input type="number" min={1} value={form.guests} onChange={(e) => setForm({ ...form, guests: e.target.value })} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Property type</label>
            <select
              className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
              value={form.propertyType}
              onChange={(e) => setForm({ ...form, propertyType: e.target.value as FormState["propertyType"] })}
            >
              <option value="">Any</option>
              {HOUSE_TYPES.map((t) => (
                <option key={t.value} value={t.value}>
                  {t.label}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Min bedrooms</label>
            <Input type="number" min={0} value={form.minBedrooms} onChange={(e) => setForm({ ...form, minBedrooms: e.target.value })} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Min bathrooms</label>
            <Input type="number" min={0} value={form.minBathrooms} onChange={(e) => setForm({ ...form, minBathrooms: e.target.value })} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Min price</label>
            <Input type="number" value={form.minPrice} onChange={(e) => setForm({ ...form, minPrice: e.target.value })} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Max price</label>
            <Input type="number" value={form.maxPrice} onChange={(e) => setForm({ ...form, maxPrice: e.target.value })} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Min rating</label>
            <select
              className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
              value={form.minRating}
              onChange={(e) => setForm({ ...form, minRating: e.target.value })}
            >
              <option value="">Any</option>
              {[3, 3.5, 4, 4.5].map((n) => (
                <option key={n} value={n}>
                  {n}+
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="mt-4 flex flex-wrap gap-4">
          <label className="flex items-center gap-2 text-xs text-text-secondary">
            <input
              type="checkbox"
              checked={form.instantBook}
              onChange={(e) => {
                const next = { ...form, instantBook: e.target.checked };
                setForm(next);
                runSearch(next);
              }}
            />
            Instant book only
          </label>
        </div>

        {amenityCatalog.length > 0 && (
          <div className="mt-4">
            <p className="mb-2 text-xs text-text-secondary">Amenities</p>
            <div className="flex flex-wrap gap-2">
              {amenityCatalog.map((a) => {
                const active = form.amenities.includes(a.key);
                return (
                  <button
                    key={a.key}
                    type="button"
                    onClick={() => toggleAmenity(a.key)}
                    className={cn(
                      "rounded-full px-3 py-1.5 text-xs font-medium transition",
                      active ? "bg-primary text-white" : "border border-white/10 bg-white/5 text-text-secondary hover:bg-white/10"
                    )}
                  >
                    {a.label}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
          <select
            className="h-11 rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
            value={form.sort}
            onChange={(e) => changeSort(e.target.value)}
          >
            {SORTS.map((s) => (
              <option key={s.value} value={s.value}>
                {s.label}
              </option>
            ))}
          </select>
          <div className="flex gap-2">
            {hasFilters && (
              <Button variant="ghost" onClick={reset}>
                <RotateCcw className="h-4 w-4" /> Reset
              </Button>
            )}
            <Button onClick={() => runSearch()}>
              <Search className="h-4 w-4" /> Search
            </Button>
          </div>
        </div>
      </div>

      <div className="mt-8">
        {loading ? (
          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {Array.from({ length: 6 }).map((_, i) => (
              <div key={i} className="overflow-hidden rounded-2xl border border-white/10 bg-white/5">
                <div className="h-44 w-full animate-pulse bg-white/5" />
                <div className="space-y-2 p-4">
                  <div className="h-4 w-2/3 animate-pulse rounded bg-white/10" />
                  <div className="h-3 w-1/2 animate-pulse rounded bg-white/10" />
                </div>
              </div>
            ))}
          </div>
        ) : houses.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-white/15 bg-white/5 p-12 text-center">
            <Search className="mx-auto h-10 w-10 text-text-muted" />
            <p className="mt-3 font-medium text-text-primary">No homestays matched your search</p>
            <p className="mt-1 text-sm text-text-secondary">Try widening your dates, price range, or amenities.</p>
            {hasFilters && (
              <Button variant="outline" className="mt-4" onClick={reset}>
                <RotateCcw className="h-4 w-4" /> Clear filters
              </Button>
            )}
          </div>
        ) : (
          <>
            <p className="mb-4 text-sm text-text-secondary">{result?.totalElements ?? 0} propert(ies) found</p>
            <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {houses.map((h) => (
                <Link
                  key={h.id}
                  href={`/houses/${h.id}`}
                  className="group overflow-hidden rounded-2xl border border-white/10 bg-white/5 transition hover:border-cyan-400/30"
                >
                  <div className="relative h-44 w-full bg-white/5">
                    {h.thumbnailUrl ? (
                      <Image src={h.thumbnailUrl} alt={h.name} fill loading="lazy" className="object-cover" unoptimized />
                    ) : (
                      <div className="flex h-full items-center justify-center text-text-muted">
                        <Home className="h-8 w-8" />
                      </div>
                    )}
                    <span className="absolute left-3 top-3 rounded-full bg-black/50 px-2 py-1 text-xs text-white">
                      {houseTypeLabel(h.houseType)}
                    </span>
                    {h.instantBook && (
                      <span className="absolute right-3 top-3 rounded-full bg-emerald-500/80 px-2 py-1 text-[10px] font-medium text-white">
                        Instant book
                      </span>
                    )}
                  </div>
                  <div className="p-4">
                    <h3 className="truncate font-semibold text-text-primary">{h.name}</h3>
                    <p className="mt-1 flex items-center gap-1 text-xs text-text-secondary">
                      <MapPin className="h-3.5 w-3.5" /> {h.city}, {h.country}
                    </p>
                    <p className="mt-2 text-xs text-text-secondary">
                      {h.bedrooms} BR · {h.bathrooms} BA · sleeps {h.maxGuests}
                    </p>
                    <div className="mt-3 flex items-center justify-between">
                      <div className="text-sm">
                        {typeof h.startingPrice === "number" ? (
                          <>
                            <span className="font-semibold text-text-primary">{formatInr(Number(h.startingPrice))}</span>
                            <span className="text-xs text-text-secondary"> / night</span>
                          </>
                        ) : (
                          <span className="text-xs text-text-secondary">Price on request</span>
                        )}
                      </div>
                      {typeof h.averageRating === "number" && h.reviewCount > 0 && (
                        <span className="flex items-center gap-1 text-xs text-text-secondary">
                          <Star className="h-3.5 w-3.5 text-amber-300" /> {h.averageRating.toFixed(1)} ({h.reviewCount})
                        </span>
                      )}
                    </div>
                  </div>
                </Link>
              ))}
            </div>

            {result && result.totalPages > 1 && (
              <div className="mt-8 flex items-center justify-center gap-3">
                <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                  Previous
                </Button>
                <span className="text-xs text-text-secondary">
                  Page {page + 1} of {result.totalPages}
                </span>
                <Button size="sm" variant="outline" disabled={result.last} onClick={() => setPage((p) => p + 1)}>
                  Next
                </Button>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
