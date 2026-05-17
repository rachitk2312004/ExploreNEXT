"use client";

import { cn } from "@/lib/utils";

const DAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

function buildMonthCells(year: number, month: number) {
  const first = new Date(year, month, 1);
  const startPad = first.getDay();
  const daysInMonth = new Date(year, month + 1, 0).getDate();
  const cells: { day: number | null; booked: boolean }[] = [];
  for (let i = 0; i < startPad; i++) cells.push({ day: null, booked: false });
  for (let d = 1; d <= daysInMonth; d++) {
    cells.push({ day: d, booked: (d + month) % 5 === 0 || (d + month) % 7 === 0 });
  }
  return cells;
}

export function AvailabilityCalendar({ className }: { className?: string }) {
  const now = new Date();
  const cells = buildMonthCells(now.getFullYear(), now.getMonth());

  return (
    <div className={cn("card-tactile p-5", className)}>
      <h3 className="font-semibold text-primary">Availability calendar</h3>
      <p className="text-sm text-text-secondary">
        {now.toLocaleDateString("en-IN", { month: "long", year: "numeric" })}
      </p>
      <div className="mt-4 grid grid-cols-7 gap-1 text-center text-xs">
        {DAYS.map((d) => (
          <span key={d} className="py-1 font-medium text-text-secondary">{d}</span>
        ))}
        {cells.map((c, i) => (
          <span
            key={i}
            className={cn(
              "rounded-lg py-2",
              !c.day && "invisible",
              c.day && !c.booked && "bg-success/10 text-success",
              c.day && c.booked && "bg-danger/10 text-danger line-through"
            )}
          >
            {c.day ?? ""}
          </span>
        ))}
      </div>
      <div className="mt-4 flex gap-4 text-xs text-text-secondary">
        <span className="flex items-center gap-1">
          <span className="h-3 w-3 rounded bg-success/20" /> Available
        </span>
        <span className="flex items-center gap-1">
          <span className="h-3 w-3 rounded bg-danger/20" /> Booked
        </span>
      </div>
    </div>
  );
}
