"use client";

import Link from "next/link";
import { getCategoryUi } from "@/lib/constants/place-categories";
import type { Category } from "@/lib/api/places";
import { cn } from "@/lib/utils";

interface CategoryPillScrollProps {
  categories: Category[];
  activeSlugs?: string[];
  city?: string;
  onToggle?: (slug: string) => void;
  linkMode?: boolean;
}

export function CategoryPillScroll({
  categories,
  activeSlugs = [],
  city = "Manali",
  onToggle,
  linkMode,
}: CategoryPillScrollProps) {
  return (
    <div className="relative">
      <div className="pointer-events-none absolute left-0 top-0 z-10 h-full w-8 bg-gradient-to-r from-background to-transparent" />
      <div className="pointer-events-none absolute right-0 top-0 z-10 h-full w-8 bg-gradient-to-l from-background to-transparent" />
      <div className="flex gap-2 overflow-x-auto pb-2 scrollbar-none [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
        {categories.map((c) => {
          const ui = getCategoryUi(c.slug);
          const active = activeSlugs.includes(c.slug);
          const inner = (
            <>
              <span className="text-base leading-none">{ui.emoji}</span>
              {c.name}
            </>
          );
          const className = cn(
            "flex shrink-0 items-center gap-2 rounded-full border px-4 py-2 text-sm font-medium transition-all duration-[250ms]",
            active
              ? "border-accent bg-accent text-white shadow-md shadow-accent/20"
              : "border-border bg-surface text-text-secondary hover:border-primary/30"
          );
          if (linkMode) {
            return (
              <Link
                key={c.id}
                href={`/places?city=${encodeURIComponent(city)}&categories=${c.slug}`}
                className={className}
              >
                {inner}
              </Link>
            );
          }
          return (
            <button key={c.id} type="button" onClick={() => onToggle?.(c.slug)} className={className}>
              {inner}
            </button>
          );
        })}
      </div>
    </div>
  );
}
