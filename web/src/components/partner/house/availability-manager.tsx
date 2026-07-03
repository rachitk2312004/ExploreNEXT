"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { blockHouseDates, getHouseAvailability, reopenHouseDates, type HouseCalendarDay } from "@/lib/api/houses";
import { cn } from "@/lib/utils";

function isoDate(offsetDays: number) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  return d.toISOString().slice(0, 10);
}

function dayClass(d: HouseCalendarDay): string {
  if (d.past) return "bg-white/5 text-text-muted";
  if (d.booked) return "bg-orange-500/20 text-orange-200 border-orange-500/30";
  if (d.maintenance) return "bg-red-500/15 text-red-200 border-red-500/30";
  if (d.cleaningDay) return "bg-sky-500/15 text-sky-200 border-sky-500/30";
  if (d.blocked) return "bg-white/10 text-text-secondary";
  return "bg-emerald-500/10 text-emerald-200 border-emerald-500/20";
}

function dayLabel(d: HouseCalendarDay): string {
  if (d.booked) return "Booked";
  if (d.maintenance) return "Maintenance";
  if (d.cleaningDay) return "Cleaning";
  if (d.blocked) return "Blocked";
  return "Open";
}

export function HouseAvailabilityManager({ houseId }: { houseId: string }) {
  const [from, setFrom] = useState(isoDate(0));
  const [to, setTo] = useState(isoDate(45));
  const [blockFrom, setBlockFrom] = useState(isoDate(1));
  const [blockTo, setBlockTo] = useState(isoDate(2));
  const [mode, setMode] = useState<"block" | "cleaning" | "maintenance">("block");
  const [reason, setReason] = useState("");
  const [working, setWorking] = useState(false);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["house-availability", houseId, from, to],
    queryFn: () => getHouseAvailability(houseId, from, to),
  });

  const cal = data?.data;
  const days: HouseCalendarDay[] = cal?.days ?? [];

  const doBlock = async () => {
    if (blockTo < blockFrom) {
      toast.error("End date must be after start date");
      return;
    }
    setWorking(true);
    try {
      await blockHouseDates(houseId, {
        from: blockFrom,
        to: blockTo,
        reason: reason.trim() || undefined,
        cleaning: mode === "cleaning",
        maintenance: mode === "maintenance",
      });
      toast.success("Dates updated");
      setReason("");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not block dates"));
    } finally {
      setWorking(false);
    }
  };

  const doReopen = async () => {
    if (blockTo < blockFrom) {
      toast.error("End date must be after start date");
      return;
    }
    setWorking(true);
    try {
      await reopenHouseDates(houseId, { from: blockFrom, to: blockTo });
      toast.success("Dates reopened");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not reopen dates"));
    } finally {
      setWorking(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
        <h4 className="text-sm font-semibold text-text-primary">Block / cleaning / maintenance</h4>
        <p className="mt-1 text-xs text-text-secondary">
          Mark dates as unavailable. Booked dates cannot be blocked.
        </p>
        <div className="mt-4 grid gap-3 sm:grid-cols-4">
          <div>
            <label className="mb-1 block text-xs text-text-secondary">From</label>
            <Input type="date" value={blockFrom} onChange={(e) => setBlockFrom(e.target.value)} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">To</label>
            <Input type="date" value={blockTo} onChange={(e) => setBlockTo(e.target.value)} />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Type</label>
            <select
              className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
              value={mode}
              onChange={(e) => setMode(e.target.value as typeof mode)}
            >
              <option value="block">Owner block</option>
              <option value="cleaning">Cleaning day</option>
              <option value="maintenance">Maintenance</option>
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">Reason (optional)</label>
            <Input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="e.g. Personal use" />
          </div>
        </div>
        <div className="mt-4 flex gap-2">
          <Button size="sm" onClick={doBlock} disabled={working}>
            {working ? "Working…" : "Block dates"}
          </Button>
          <Button size="sm" variant="outline" onClick={doReopen} disabled={working}>
            Reopen dates
          </Button>
        </div>
      </div>

      <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <h4 className="text-sm font-semibold text-text-primary">Calendar</h4>
          <div className="flex items-end gap-2">
            <div>
              <label className="mb-1 block text-[11px] text-text-secondary">From</label>
              <Input type="date" value={from} onChange={(e) => setFrom(e.target.value)} className="h-9" />
            </div>
            <div>
              <label className="mb-1 block text-[11px] text-text-secondary">To</label>
              <Input type="date" value={to} onChange={(e) => setTo(e.target.value)} className="h-9" />
            </div>
          </div>
        </div>

        <div className="mt-4 flex flex-wrap gap-3 text-[11px] text-text-secondary">
          <span className="flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-emerald-400" /> Open</span>
          <span className="flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-orange-400" /> Booked</span>
          <span className="flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-sky-400" /> Cleaning</span>
          <span className="flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-red-400" /> Maintenance</span>
          <span className="flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-white/40" /> Blocked</span>
        </div>

        {isLoading ? (
          <p className="mt-4 text-sm text-text-secondary">Loading calendar…</p>
        ) : days.length === 0 ? (
          <p className="mt-4 text-sm text-text-secondary">No dates in range.</p>
        ) : (
          <div className="mt-4 grid grid-cols-3 gap-2 sm:grid-cols-5 lg:grid-cols-7">
            {days.map((d) => (
              <div
                key={d.date}
                className={cn("rounded-lg border border-white/10 px-2 py-2 text-center", dayClass(d))}
                title={`${d.date} · ${dayLabel(d)} · ${formatInr(Number(d.price))}`}
              >
                <div className="text-[11px] font-medium">{d.date.slice(5)}</div>
                <div className="text-[10px] opacity-80">{dayLabel(d)}</div>
                <div className="text-[10px] opacity-70">{formatInr(Number(d.price))}</div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
