"use client";

import { motion } from "framer-motion";
import { getCategoryUi } from "@/lib/constants/place-categories";
import type { Category } from "@/lib/api/places";
import { cn } from "@/lib/utils";

interface CategoryPickerCardsProps {
  categories: Category[];
  selected: string[];
  onToggle: (slug: string) => void;
}

export function CategoryPickerCards({ categories, selected, onToggle }: CategoryPickerCardsProps) {
  return (
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {categories.map((c, i) => {
        const ui = getCategoryUi(c.slug);
        const active = selected.includes(c.slug);
        return (
          <motion.button
            key={c.id}
            type="button"
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: i * 0.05 }}
            onClick={() => onToggle(c.slug)}
            className={cn(
              "relative aspect-[4/3] overflow-hidden rounded-[14px] border-2 text-left transition-all",
              active ? "border-accent ring-2 ring-accent/30" : "border-border hover:border-primary/30"
            )}
          >
            <div
              className="absolute inset-0 bg-cover bg-center"
              style={{ backgroundImage: `url(${c.iconUrl || ui.image})` }}
            />
            <div className="absolute inset-0 bg-gradient-to-t from-primary-dark/90 via-primary-dark/40 to-transparent" />
            <div className="absolute bottom-0 p-4">
              <span className="text-2xl">{ui.emoji}</span>
              <p className="mt-1 font-display text-lg font-semibold text-white">{c.name}</p>
              {c.placeCount != null && (
                <p className="text-xs text-white/70">{c.placeCount} places</p>
              )}
            </div>
            {active && (
              <span className="absolute right-3 top-3 rounded-full bg-accent px-2 py-0.5 text-xs font-medium text-white">
                Selected
              </span>
            )}
          </motion.button>
        );
      })}
    </div>
  );
}
