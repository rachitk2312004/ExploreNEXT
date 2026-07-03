"use client";

import { useCallback, useEffect, useState } from "react";
import Image from "next/image";
import { ChevronLeft, ChevronRight, X, ZoomIn } from "lucide-react";
import type { PropertyImage } from "@/lib/api/hotels";

export function ImageGallery({ images, alt }: { images: PropertyImage[]; alt: string }) {
  const [open, setOpen] = useState(false);
  const [index, setIndex] = useState(0);
  const [zoom, setZoom] = useState(false);

  const count = images.length;

  const go = useCallback(
    (dir: number) => {
      setZoom(false);
      setIndex((i) => (i + dir + count) % count);
    },
    [count]
  );

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
      else if (e.key === "ArrowRight") go(1);
      else if (e.key === "ArrowLeft") go(-1);
    };
    window.addEventListener("keydown", onKey);
    document.body.style.overflow = "hidden";
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = "";
    };
  }, [open, go]);

  if (count === 0) return null;

  const openAt = (i: number) => {
    setIndex(i);
    setZoom(false);
    setOpen(true);
  };

  return (
    <>
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
        {images.slice(0, 8).map((img, i) => (
          <button
            key={img.id}
            type="button"
            onClick={() => openAt(i)}
            className="group relative h-32 overflow-hidden rounded-xl border border-white/10"
          >
            <Image
              src={img.url}
              alt={alt}
              fill
              loading="lazy"
              className="object-cover transition group-hover:scale-105"
              unoptimized
            />
            {i === 7 && count > 8 && (
              <span className="absolute inset-0 flex items-center justify-center bg-black/60 text-sm font-medium text-white">
                +{count - 8} more
              </span>
            )}
            <span className="absolute right-2 top-2 rounded-md bg-black/40 p-1 opacity-0 transition group-hover:opacity-100">
              <ZoomIn className="h-3.5 w-3.5 text-white" />
            </span>
          </button>
        ))}
      </div>

      {open && (
        <div className="fixed inset-0 z-[70] flex flex-col bg-black/95">
          <div className="flex items-center justify-between p-4 text-white">
            <span className="text-sm text-white/60">
              {index + 1} / {count}
            </span>
            <button onClick={() => setOpen(false)} aria-label="Close" className="rounded-lg p-2 hover:bg-white/10">
              <X className="h-5 w-5" />
            </button>
          </div>

          <div className="relative flex flex-1 items-center justify-center px-4">
            {count > 1 && (
              <button
                onClick={() => go(-1)}
                aria-label="Previous"
                className="absolute left-4 z-10 rounded-full bg-white/10 p-3 text-white hover:bg-white/20"
              >
                <ChevronLeft className="h-6 w-6" />
              </button>
            )}
            <button
              type="button"
              onClick={() => setZoom((z) => !z)}
              className="relative h-[70vh] w-full max-w-4xl cursor-zoom-in overflow-auto"
            >
              <Image
                src={images[index].url}
                alt={alt}
                fill={!zoom}
                width={zoom ? 1600 : undefined}
                height={zoom ? 1200 : undefined}
                className={zoom ? "h-auto w-auto max-w-none" : "object-contain"}
                unoptimized
              />
            </button>
            {count > 1 && (
              <button
                onClick={() => go(1)}
                aria-label="Next"
                className="absolute right-4 z-10 rounded-full bg-white/10 p-3 text-white hover:bg-white/20"
              >
                <ChevronRight className="h-6 w-6" />
              </button>
            )}
          </div>

          <div className="flex gap-2 overflow-x-auto p-4">
            {images.map((img, i) => (
              <button
                key={img.id}
                onClick={() => {
                  setIndex(i);
                  setZoom(false);
                }}
                className={`relative h-16 w-24 shrink-0 overflow-hidden rounded-lg border-2 ${
                  i === index ? "border-cyan-400" : "border-transparent opacity-60"
                }`}
              >
                <Image src={img.url} alt={alt} fill loading="lazy" className="object-cover" unoptimized />
              </button>
            ))}
          </div>
        </div>
      )}
    </>
  );
}
