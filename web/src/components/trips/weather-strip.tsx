"use client";

import { useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import type { WeatherDay } from "@/lib/api/trips";
import { cn } from "@/lib/utils";

function weatherEmoji(desc?: string, alert?: string): string {
  const d = (desc ?? alert ?? "").toLowerCase();
  if (d.includes("snow")) return "❄️";
  if (d.includes("rain") || d.includes("shower")) return "🌧️";
  if (d.includes("cloud")) return "☁️";
  if (d.includes("clear") || d.includes("sun")) return "☀️";
  return "🌤️";
}

export function WeatherStrip({ days }: { days: WeatherDay[] }) {
  const [expanded, setExpanded] = useState<string | null>(null);

  if (!days.length) return null;

  return (
    <div className="rounded-[14px] border border-border bg-surface p-4">
      <h3 className="mb-3 text-sm font-semibold text-primary">Weather forecast</h3>
      <div className="flex gap-2 overflow-x-auto pb-1 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
        {days.map((w) => {
          const date = w.forecastDate;
          const hasAlert = !!w.alertType || !!w.alertMessage;
          const isExpanded = expanded === date;
          return (
            <button
              key={date}
              type="button"
              onClick={() => setExpanded(isExpanded ? null : date)}
              className={cn(
                "min-w-[100px] shrink-0 rounded-[12px] border p-3 text-left transition-all",
                hasAlert ? "border-warning/40 bg-warning/5" : "border-border bg-background",
                isExpanded && "ring-2 ring-accent/30"
              )}
            >
              <p className="text-xs text-text-secondary">
                {new Date(date).toLocaleDateString("en-IN", { weekday: "short", day: "numeric" })}
              </p>
              <p className="mt-1 text-2xl">{weatherEmoji(w.description, w.alertType)}</p>
              <p className="font-mono-data text-sm font-medium text-primary">
                {w.tempMin}° – {w.tempMax}°
              </p>
              <p className="mt-1 line-clamp-1 text-xs text-text-secondary">{w.description}</p>
              {hasAlert && (
                <p className="mt-2 text-xs font-medium text-warning">
                  {w.alertMessage ?? `${w.alertType} alert`}
                </p>
              )}
            </button>
          );
        })}
      </div>
      <AnimatePresence>
        {expanded && (
          <motion.div
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: "auto", opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            className="mt-3 overflow-hidden rounded-[12px] bg-background p-3 text-sm text-text-secondary"
          >
            Hourly detail coming soon — use expanded day view on itinerary.
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
