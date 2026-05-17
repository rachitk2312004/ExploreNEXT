"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { searchPlaces, type PlaceCard } from "@/lib/api/places";
import { PlaceSelectCard } from "@/components/trips/place-select-card";
import { Button } from "@/components/ui/button";
import { MapPin, Loader2 } from "lucide-react";

const PAGE_SIZE = 12;
const DEFAULT_RADIUS_KM = 100;

interface TripPlacePickerProps {
  city: string;
  radiusKm?: number;
  selectedIds: string[];
  onSelectionChange: (ids: string[]) => void;
  excludeIds?: string[];
  minSelection?: number;
}

export function TripPlacePicker({
  city,
  radiusKm = DEFAULT_RADIUS_KM,
  selectedIds,
  onSelectionChange,
  excludeIds,
  minSelection = 0,
}: TripPlacePickerProps) {
  const [places, setPlaces] = useState<PlaceCard[]>([]);
  const [page, setPage] = useState(0);
  const [last, setLast] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const excludeKey = useMemo(
    () => (excludeIds?.length ? [...excludeIds].sort().join(",") : ""),
    [excludeIds]
  );
  const excludeSet = useMemo(
    () => new Set(excludeKey ? excludeKey.split(",") : []),
    [excludeKey]
  );
  const excludeRef = useRef(excludeSet);
  excludeRef.current = excludeSet;

  const fetchIdRef = useRef(0);

  const loadPage = useCallback(
    async (pageNum: number, append: boolean) => {
      const trimmed = city.trim();
      if (!trimmed) return;

      const fetchId = ++fetchIdRef.current;
      setLoading(true);
      setError(null);

      try {
        const res = await searchPlaces({
          city: trimmed,
          radiusKm,
          page: pageNum,
          size: PAGE_SIZE,
        });
        if (fetchId !== fetchIdRef.current) return;

        const exclude = excludeRef.current;
        const batch = (res.data?.content ?? []).filter((p) => !exclude.has(p.id));
        setPlaces((prev) => (append ? [...prev, ...batch] : batch));
        setLast(res.data?.last ?? true);
        setPage(pageNum);
      } catch {
        if (fetchId === fetchIdRef.current) {
          setError("Could not load places. Try again.");
        }
      } finally {
        if (fetchId === fetchIdRef.current) {
          setLoading(false);
        }
      }
    },
    [city, radiusKm]
  );

  useEffect(() => {
    setPlaces([]);
    setPage(0);
    setLast(false);
    void loadPage(0, false);
    // eslint-disable-next-line react-hooks/exhaustive-deps -- loadPage is tied to city/radiusKm; excludeKey refetches when exclusions change
  }, [city, radiusKm, excludeKey]);

  const toggle = (id: string) => {
    onSelectionChange(
      selectedIds.includes(id) ? selectedIds.filter((x) => x !== id) : [...selectedIds, id]
    );
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="flex items-center gap-2 text-sm text-text-secondary">
          <MapPin className="h-4 w-4 text-accent" />
          Sites within {radiusKm} km of {city}
        </p>
        <span className="text-xs font-medium text-accent">
          {selectedIds.length} selected
          {minSelection > 0 ? ` (pick at least ${minSelection})` : ""}
        </span>
      </div>

      {error && <p className="text-sm text-danger">{error}</p>}

      {loading && places.length === 0 ? (
        <div className="flex justify-center py-12">
          <Loader2 className="h-8 w-8 animate-spin text-accent" />
        </div>
      ) : places.length === 0 ? (
        <p className="rounded-xl border border-dashed border-border p-8 text-center text-sm text-text-secondary">
          No places found for {city}. Try another city or load more after adding listings.
        </p>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          {places.map((place) => (
            <PlaceSelectCard
              key={place.id}
              place={place}
              selected={selectedIds.includes(place.id)}
              onToggle={() => toggle(place.id)}
            />
          ))}
        </div>
      )}

      {!last && places.length > 0 && (
        <Button
          type="button"
          variant="outline"
          className="w-full"
          disabled={loading}
          onClick={() => void loadPage(page + 1, true)}
        >
          {loading ? (
            <>
              <Loader2 className="mr-2 h-4 w-4 animate-spin" /> Loading…
            </>
          ) : (
            "Load more places"
          )}
        </Button>
      )}
    </div>
  );
}
