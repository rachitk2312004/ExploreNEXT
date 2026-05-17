"use client";

import { useState, useEffect, useCallback } from "react";
import { ChevronLeft, ChevronRight, X } from "lucide-react";
import { cn } from "@/lib/utils";

interface MediaItem {
  url: string;
  type?: string;
  thumbnailUrl?: string;
}

export function PlaceGallery({ media }: { media: MediaItem[] }) {
  const items = media.slice(0, 10);
  const [index, setIndex] = useState(0);
  const [lightbox, setLightbox] = useState(false);

  const prev = useCallback(() => setIndex((i) => (i === 0 ? items.length - 1 : i - 1)), [items.length]);
  const next = useCallback(() => setIndex((i) => (i === items.length - 1 ? 0 : i + 1)), [items.length]);

  useEffect(() => {
    if (!lightbox) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "ArrowLeft") prev();
      if (e.key === "ArrowRight") next();
      if (e.key === "Escape") setLightbox(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [lightbox, prev, next]);

  if (items.length === 0) {
    return (
      <div className="aspect-[21/9] rounded-[14px] bg-border flex items-center justify-center text-text-secondary">
        No photos yet
      </div>
    );
  }

  const current = items[index];

  return (
    <>
      <div className="space-y-3">
        <button
          type="button"
          className="relative aspect-[21/9] w-full overflow-hidden rounded-[14px] bg-border"
          onClick={() => setLightbox(true)}
        >
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={current.url} alt="" className="h-full w-full object-cover" />
          {items.length > 1 && (
            <>
              <button
                type="button"
                className="absolute left-3 top-1/2 -translate-y-1/2 rounded-full bg-black/40 p-2 text-white"
                onClick={(e) => {
                  e.stopPropagation();
                  prev();
                }}
              >
                <ChevronLeft className="h-5 w-5" />
              </button>
              <button
                type="button"
                className="absolute right-3 top-1/2 -translate-y-1/2 rounded-full bg-black/40 p-2 text-white"
                onClick={(e) => {
                  e.stopPropagation();
                  next();
                }}
              >
                <ChevronRight className="h-5 w-5" />
              </button>
            </>
          )}
        </button>
        {items.length > 1 && (
          <div className="flex gap-2 overflow-x-auto pb-1">
            {items.map((m, i) => (
              <button
                key={i}
                type="button"
                onClick={() => setIndex(i)}
                className={cn(
                  "h-16 w-24 shrink-0 overflow-hidden rounded-lg border-2",
                  i === index ? "border-accent" : "border-transparent opacity-70"
                )}
              >
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={m.thumbnailUrl ?? m.url} alt="" className="h-full w-full object-cover" />
              </button>
            ))}
          </div>
        )}
      </div>

      {lightbox && (
        <div
          className="fixed inset-0 z-[80] flex items-center justify-center bg-black/90 p-4"
          role="dialog"
          aria-modal
        >
          <button
            type="button"
            className="absolute right-4 top-4 rounded-full bg-white/10 p-2 text-white"
            onClick={() => setLightbox(false)}
          >
            <X className="h-6 w-6" />
          </button>
          <button type="button" className="absolute left-4 text-white" onClick={prev}>
            <ChevronLeft className="h-10 w-10" />
          </button>
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={current.url} alt="" className="max-h-[85vh] max-w-full object-contain" />
          <button type="button" className="absolute right-4 text-white" onClick={next}>
            <ChevronRight className="h-10 w-10" />
          </button>
        </div>
      )}
    </>
  );
}
