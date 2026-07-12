"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight } from "lucide-react";
import {
  getPartnerCalendar,
  type PartnerCalendarEvent,
} from "@/lib/api/partner";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const DAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
const PARTNER_TZ = "Asia/Kolkata";

/** Local calendar Y-M-D in partner zone (avoids UTC day shift from toISOString). */
export function formatPartnerDate(d: Date): string {
  return new Intl.DateTimeFormat("en-CA", {
    timeZone: PARTNER_TZ,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(d);
}

function startOfMonth(year: number, month: number): Date {
  return new Date(year, month, 1);
}

function addMonths(year: number, month: number, delta: number) {
  const d = new Date(year, month + delta, 1);
  return { year: d.getFullYear(), month: d.getMonth() };
}

function monthRange(year: number, month: number): { from: string; to: string } {
  const from = `${year}-${String(month + 1).padStart(2, "0")}-01`;
  const next = addMonths(year, month, 1);
  const to = `${next.year}-${String(next.month + 1).padStart(2, "0")}-01`;
  return { from, to };
}

function eventTouchesDay(event: PartnerCalendarEvent, dayIso: string): boolean {
  if (event.allDay && event.startDate && event.endDate) {
    return event.startDate <= dayIso && dayIso < event.endDate;
  }
  if (!event.startAt) return false;
  const startDay = formatPartnerDate(new Date(event.startAt));
  const endDay = formatPartnerDate(new Date(event.endAt ?? event.startAt));
  return startDay <= dayIso && dayIso <= endDay;
}

function buildCells(year: number, month: number) {
  const first = startOfMonth(year, month);
  const startPad = first.getDay();
  const daysInMonth = new Date(year, month + 1, 0).getDate();
  const cells: { day: number | null; iso: string | null }[] = [];
  for (let i = 0; i < startPad; i++) cells.push({ day: null, iso: null });
  for (let d = 1; d <= daysInMonth; d++) {
    const iso = `${year}-${String(month + 1).padStart(2, "0")}-${String(d).padStart(2, "0")}`;
    cells.push({ day: d, iso });
  }
  return cells;
}

export function PartnerScheduleCalendar({ className }: { className?: string }) {
  const now = new Date();
  const [{ year, month }, setCursor] = useState({
    year: now.getFullYear(),
    month: now.getMonth(),
  });
  const [selected, setSelected] = useState<string | null>(null);
  const range = monthRange(year, month);

  const { data, isLoading, isError, refetch, isFetching } = useQuery({
    queryKey: ["partner-calendar", range.from, range.to],
    queryFn: async () => {
      const res = await getPartnerCalendar(range.from, range.to);
      return res.data ?? [];
    },
  });

  const events = data ?? [];
  const cells = useMemo(() => buildCells(year, month), [year, month]);
  const selectedEvents = useMemo(
    () => (selected ? events.filter((e) => eventTouchesDay(e, selected)) : []),
    [events, selected],
  );

  const label = new Date(year, month, 1).toLocaleDateString("en-IN", {
    month: "long",
    year: "numeric",
  });

  return (
    <div className={cn("card-tactile p-5", className)}>
      <div className="flex items-center justify-between gap-2">
        <div>
          <h3 className="font-semibold text-primary">Schedule calendar</h3>
          <p className="text-sm text-text-secondary">{label} · Asia/Kolkata</p>
        </div>
        <div className="flex gap-1">
          <Button
            size="sm"
            variant="outline"
            onClick={() => setCursor((c) => addMonths(c.year, c.month, -1))}
            aria-label="Previous month"
          >
            <ChevronLeft className="h-4 w-4" />
          </Button>
          <Button
            size="sm"
            variant="outline"
            onClick={() => setCursor((c) => addMonths(c.year, c.month, 1))}
            aria-label="Next month"
          >
            <ChevronRight className="h-4 w-4" />
          </Button>
        </div>
      </div>

      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading schedule…</p>
      ) : isError ? (
        <div className="mt-4 space-y-2">
          <p className="text-sm text-danger">Could not load calendar.</p>
          <Button size="sm" variant="outline" onClick={() => void refetch()} disabled={isFetching}>
            {isFetching ? "Retrying…" : "Retry"}
          </Button>
        </div>
      ) : (
        <>
          <div className="mt-4 grid grid-cols-7 gap-1 text-center text-xs">
            {DAYS.map((d) => (
              <span key={d} className="py-1 font-medium text-text-secondary">
                {d}
              </span>
            ))}
            {cells.map((c, i) => {
              const dayEvents = c.iso ? events.filter((e) => eventTouchesDay(e, c.iso!)) : [];
              const hasEvents = dayEvents.length > 0;
              return (
                <button
                  key={i}
                  type="button"
                  disabled={!c.day}
                  onClick={() => c.iso && setSelected(c.iso)}
                  className={cn(
                    "min-h-[2.5rem] rounded-lg py-1 text-xs",
                    !c.day && "invisible",
                    c.day && !hasEvents && "bg-surface-alt text-text-secondary",
                    c.day && hasEvents && "bg-primary/15 font-semibold text-primary",
                    selected === c.iso && "ring-2 ring-primary",
                  )}
                >
                  <span className="block">{c.day ?? ""}</span>
                  {hasEvents ? (
                    <span className="mt-0.5 block text-[10px] text-text-muted">{dayEvents.length}</span>
                  ) : null}
                </button>
              );
            })}
          </div>

          <div className="mt-4 border-t border-border pt-3">
            {!selected ? (
              <p className="text-sm text-text-secondary">
                {events.length === 0
                  ? "No bookings or trips in this month."
                  : "Select a day to see events."}
              </p>
            ) : selectedEvents.length === 0 ? (
              <p className="text-sm text-text-secondary">No events on {selected}.</p>
            ) : (
              <ul className="space-y-2">
                {selectedEvents.map((e) => (
                  <li key={e.id} className="rounded-lg bg-surface-alt px-3 py-2 text-sm">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="font-medium text-text-primary">{e.title}</p>
                        <p className="text-xs text-text-secondary">
                          {e.vertical} · {e.status}
                          {e.allDay
                            ? ` · ${e.startDate} → ${e.endDate} (end exclusive)`
                            : e.startAt
                              ? ` · ${new Date(e.startAt).toLocaleString("en-IN", { timeZone: PARTNER_TZ })}`
                              : ""}
                        </p>
                      </div>
                      {e.href ? (
                        <Link href={e.href} className="shrink-0 text-xs font-medium text-primary">
                          Open
                        </Link>
                      ) : null}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </>
      )}
    </div>
  );
}

/** @deprecated Use PartnerScheduleCalendar — kept name for existing imports. */
export function AvailabilityCalendar(props: { className?: string }) {
  return <PartnerScheduleCalendar {...props} />;
}
