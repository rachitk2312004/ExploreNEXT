"use client";

import { useEffect, useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  blockRoomDates,
  getRoomAvailability,
  reopenRoomDates,
  type RoomAvailability,
} from "@/lib/api/hotels";
import { formatInr } from "@/lib/trips/format";

function isoDate(d: Date) {
  return d.toISOString().slice(0, 10);
}

export function AvailabilityManager({ roomId }: { roomId: string }) {
  const today = new Date();
  const monthAhead = new Date();
  monthAhead.setDate(monthAhead.getDate() + 30);

  const [from, setFrom] = useState(isoDate(today));
  const [to, setTo] = useState(isoDate(monthAhead));
  const [data, setData] = useState<RoomAvailability | null>(null);
  const [loading, setLoading] = useState(false);
  const [blockFrom, setBlockFrom] = useState(isoDate(today));
  const [blockTo, setBlockTo] = useState(isoDate(today));
  const [reason, setReason] = useState("");
  const [maintenance, setMaintenance] = useState(false);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const res = await getRoomAvailability(roomId, from, to);
      setData(res.data);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not load availability"));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [roomId]);

  const doBlock = async () => {
    setBusy(true);
    try {
      await blockRoomDates(roomId, { from: blockFrom, to: blockTo, reason: reason || undefined, maintenance });
      toast.success(maintenance ? "Marked maintenance" : "Dates blocked");
      await load();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not block dates"));
    } finally {
      setBusy(false);
    }
  };

  const doReopen = async () => {
    setBusy(true);
    try {
      await reopenRoomDates(roomId, { from: blockFrom, to: blockTo });
      toast.success("Dates reopened");
      await load();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not reopen dates"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end gap-3">
        <div>
          <label className="mb-1 block text-xs text-text-secondary">From</label>
          <Input type="date" value={from} onChange={(e) => setFrom(e.target.value)} className="w-40" />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">To</label>
          <Input type="date" value={to} onChange={(e) => setTo(e.target.value)} className="w-40" />
        </div>
        <Button size="sm" variant="outline" onClick={load} disabled={loading}>
          {loading ? "Loading…" : "View calendar"}
        </Button>
      </div>

      {data && (
        <div className="grid grid-cols-3 gap-2 sm:grid-cols-5 md:grid-cols-7">
          {data.days.map((d) => {
            const tone = d.blocked
              ? d.maintenance
                ? "border-amber-500/40 bg-amber-500/10"
                : "border-red-500/40 bg-red-500/10"
              : d.availableUnits <= 0
              ? "border-red-500/30 bg-red-500/5"
              : "border-emerald-500/30 bg-emerald-500/5";
            return (
              <div key={d.date} className={`rounded-lg border p-2 text-center ${tone} ${d.past ? "opacity-40" : ""}`}>
                <div className="text-[11px] text-text-secondary">{d.date.slice(5)}</div>
                <div className="text-sm font-semibold text-text-primary">{d.availableUnits}</div>
                <div className="text-[10px] text-text-muted">{formatInr(Number(d.price))}</div>
                {d.blocked && (
                  <div className="text-[9px] uppercase text-text-secondary">{d.maintenance ? "maint" : "blocked"}</div>
                )}
              </div>
            );
          })}
        </div>
      )}

      <div className="rounded-xl border border-white/10 bg-white/5 p-4">
        <h4 className="text-sm font-semibold text-text-primary">Block / reopen dates</h4>
        <div className="mt-3 flex flex-wrap items-end gap-3">
          <div>
            <label className="mb-1 block text-xs text-text-secondary">From</label>
            <Input type="date" value={blockFrom} onChange={(e) => setBlockFrom(e.target.value)} className="w-40" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">To</label>
            <Input type="date" value={blockTo} onChange={(e) => setBlockTo(e.target.value)} className="w-40" />
          </div>
          <div className="flex-1 min-w-[160px]">
            <label className="mb-1 block text-xs text-text-secondary">Reason</label>
            <Input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Optional" />
          </div>
          <label className="flex items-center gap-2 pb-2 text-xs text-text-secondary">
            <input type="checkbox" checked={maintenance} onChange={(e) => setMaintenance(e.target.checked)} />
            Maintenance
          </label>
        </div>
        <div className="mt-3 flex gap-2">
          <Button size="sm" onClick={doBlock} disabled={busy}>
            Block dates
          </Button>
          <Button size="sm" variant="outline" onClick={doReopen} disabled={busy}>
            Reopen dates
          </Button>
        </div>
      </div>
    </div>
  );
}
