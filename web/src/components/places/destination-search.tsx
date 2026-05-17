"use client";

import { useState, useRef, useEffect } from "react";
import { useRouter } from "next/navigation";
import { Search } from "lucide-react";
import { POPULAR_DESTINATIONS } from "@/lib/constants/place-categories";
import { cn } from "@/lib/utils";

interface DestinationSearchProps {
  large?: boolean;
  defaultCity?: string;
  onSelect?: (city: string) => void;
}

export function DestinationSearch({ large, defaultCity = "", onSelect }: DestinationSearchProps) {
  const router = useRouter();
  const [query, setQuery] = useState(defaultCity);
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  const filtered = POPULAR_DESTINATIONS.filter(
    (d) =>
      d.city.toLowerCase().includes(query.toLowerCase()) ||
      d.state.toLowerCase().includes(query.toLowerCase())
  );

  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  const pick = (city: string) => {
    setQuery(city);
    setOpen(false);
    if (onSelect) onSelect(city);
    else router.push(`/places/discover?city=${encodeURIComponent(city)}`);
  };

  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!query.trim()) return;
    if (onSelect) onSelect(query.trim());
    else router.push(`/places/discover?city=${encodeURIComponent(query.trim())}`);
  };

  return (
    <div ref={ref} className="relative w-full">
      <form onSubmit={submit}>
        <div
          className={cn(
            "flex items-center gap-3 rounded-[16px] border border-border bg-surface shadow-[var(--shadow-card)] transition-shadow focus-within:shadow-[var(--shadow-elevated)]",
            large ? "px-5 py-4" : "px-4 py-2.5"
          )}
        >
          <Search className={cn("shrink-0 text-text-secondary", large ? "h-6 w-6" : "h-5 w-5")} />
          <input
            type="text"
            value={query}
            onChange={(e) => {
              setQuery(e.target.value);
              setOpen(true);
            }}
            onFocus={() => setOpen(true)}
            placeholder="Where do you want to go?"
            className={cn(
              "w-full bg-transparent text-text-primary placeholder:text-text-secondary/70 focus:outline-none",
              large ? "text-lg" : "text-sm"
            )}
          />
        </div>
      </form>
      {open && filtered.length > 0 && (
        <ul className="absolute left-0 right-0 top-full z-50 mt-2 max-h-72 overflow-auto rounded-[14px] border border-border bg-surface py-2 shadow-[var(--shadow-elevated)]">
          {filtered.map((d) => (
            <li key={d.city}>
              <button
                type="button"
                className="flex w-full items-center gap-3 px-4 py-2.5 text-left hover:bg-background"
                onClick={() => pick(d.city)}
              >
                <div
                  className="h-10 w-10 shrink-0 rounded-lg bg-cover bg-center"
                  style={{ backgroundImage: `url(${d.thumb})` }}
                />
                <div>
                  <p className="font-medium text-primary">{d.city}</p>
                  <p className="text-xs text-text-secondary">{d.state}</p>
                </div>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
