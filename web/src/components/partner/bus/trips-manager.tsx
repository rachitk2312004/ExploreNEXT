"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  BUS_TRIP_STATUS_LABEL,
  cancelTrip,
  createTrips,
  listFleet,
  listRoutes,
  listTrips,
  type BusTrip,
  type BusTripUpsertPayload,
} from "@/lib/api/buses";
import { formatInr } from "@/lib/trips/format";
import { Calendar, Plus } from "lucide-react";

const DAY_LABELS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

interface Props {
  operatorId: string;
}

export function TripsManager({ operatorId }: Props) {
  const [creating, setCreating] = useState(false);
  const [recurring, setRecurring] = useState(false);
  const [form, setForm] = useState<BusTripUpsertPayload>({
    routeId: "",
    busId: "",
    departureAt: "",
    arrivalAt: "",
  });
  const [recurDays, setRecurDays] = useState<number[]>([1, 2, 3, 4, 5]);
  const [recurUntil, setRecurUntil] = useState("");
  const [recurTime, setRecurTime] = useState("06:00");
  const [saving, setSaving] = useState(false);
  const [busy, setBusy] = useState(false);

  const { data, refetch, isLoading } = useQuery({
    queryKey: ["bus-trips", operatorId],
    queryFn: () => listTrips(operatorId),
  });
  const { data: routesRes } = useQuery({
    queryKey: ["bus-routes", operatorId],
    queryFn: () => listRoutes(operatorId),
  });
  const { data: fleetRes } = useQuery({
    queryKey: ["bus-fleet", operatorId],
    queryFn: () => listFleet(operatorId),
  });

  const trips: BusTrip[] = data?.data ?? [];
  const routes = routesRes?.data ?? [];
  const fleet = fleetRes?.data ?? [];

  const onCreate = async () => {
    if (!form.routeId || !form.busId || !form.departureAt || !form.arrivalAt) {
      toast.error("Route, bus, departure and arrival are required");
      return;
    }
    setSaving(true);
    try {
      const payload: BusTripUpsertPayload = {
        ...form,
        departureAt: new Date(form.departureAt).toISOString(),
        arrivalAt: new Date(form.arrivalAt).toISOString(),
        recurring: recurring
          ? {
              daysOfWeek: recurDays,
              departureTime: recurTime,
              untilDate: recurUntil || undefined,
            }
          : undefined,
      };
      const res = await createTrips(operatorId, payload);
      const count = res.data?.length ?? 1;
      toast.success(recurring ? `${count} recurring trip(s) created` : "Trip scheduled");
      setCreating(false);
      setRecurring(false);
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not create trip"));
    } finally {
      setSaving(false);
    }
  };

  const onCancelTrip = async (trip: BusTrip) => {
    if (!confirm(`Cancel trip ${trip.origin} → ${trip.destination} on ${new Date(trip.departureAt).toLocaleString()}?`)) return;
    setBusy(true);
    try {
      const res = await cancelTrip(operatorId, trip.id);
      const cascade = res.data;
      const summary =
        cascade?.message ??
        `Trip cancelled. ${cascade?.bookingsCancelled ?? 0} booking(s) cancelled` +
          (cascade?.refundsPending || cascade?.refundsInitiated
            ? "; eligible refunds are processing and confirm when the payment provider reports success."
            : ".");
      if ((cascade?.failures ?? 0) > 0 || (cascade?.refundsFailedOrReview ?? 0) > 0) {
        toast.error(
          `${summary} ${cascade?.failures ?? 0} booking(s) failed; ${cascade?.refundsFailedOrReview ?? 0} refund(s) need review.`,
        );
      } else {
        toast.success(summary);
      }
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not cancel trip"));
    } finally {
      setBusy(false);
    }
  };

  const toggleDay = (d: number) => {
    setRecurDays((prev) => (prev.includes(d) ? prev.filter((x) => x !== d) : [...prev, d].sort()));
  };

  const label = "mb-1 block text-xs text-text-secondary";
  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";

  return (
    <div>
      <div className="flex items-center justify-between">
        <h3 className="font-semibold text-text-primary">Scheduled trips ({trips.length})</h3>
        <Button size="sm" onClick={() => setCreating((v) => !v)}>
          <Plus className="h-4 w-4" /> Schedule trip
        </Button>
      </div>

      {creating && (
        <div className="mt-4 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h4 className="font-medium text-text-primary">New trip</h4>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div>
              <label className={label}>Route *</label>
              <select className={selectCls} value={form.routeId} onChange={(e) => setForm({ ...form, routeId: e.target.value })}>
                <option value="">Select route</option>
                {routes.filter((r) => r.active).map((r) => (
                  <option key={r.id} value={r.id}>{r.origin} → {r.destination}</option>
                ))}
              </select>
            </div>
            <div>
              <label className={label}>Bus *</label>
              <select className={selectCls} value={form.busId} onChange={(e) => setForm({ ...form, busId: e.target.value })}>
                <option value="">Select bus</option>
                {fleet.filter((b) => b.status === "ACTIVE").map((b) => (
                  <option key={b.id} value={b.id}>{b.name} ({b.capacity} seats)</option>
                ))}
              </select>
            </div>
            <div>
              <label className={label}>Departure *</label>
              <Input type="datetime-local" value={form.departureAt} onChange={(e) => setForm({ ...form, departureAt: e.target.value })} />
            </div>
            <div>
              <label className={label}>Arrival *</label>
              <Input type="datetime-local" value={form.arrivalAt} onChange={(e) => setForm({ ...form, arrivalAt: e.target.value })} />
            </div>
            <div>
              <label className={label}>Base fare</label>
              <Input type="number" value={form.baseFare ?? ""} onChange={(e) => setForm({ ...form, baseFare: e.target.value ? Number(e.target.value) : undefined })} />
            </div>
            <div>
              <label className={label}>Sleeper fare</label>
              <Input type="number" value={form.sleeperFare ?? ""} onChange={(e) => setForm({ ...form, sleeperFare: e.target.value ? Number(e.target.value) : undefined })} />
            </div>
            <div>
              <label className={label}>Seater fare</label>
              <Input type="number" value={form.seaterFare ?? ""} onChange={(e) => setForm({ ...form, seaterFare: e.target.value ? Number(e.target.value) : undefined })} />
            </div>
          </div>

          <label className="mt-4 flex items-center gap-2 text-sm text-text-secondary">
            <input type="checkbox" checked={recurring} onChange={(e) => setRecurring(e.target.checked)} />
            Create recurring trips
          </label>

          {recurring && (
            <div className="mt-4 rounded-xl border border-white/10 bg-black/20 p-4">
              <p className="text-xs text-text-secondary">Repeat on selected days until the end date.</p>
              <div className="mt-3 flex flex-wrap gap-2">
                {DAY_LABELS.map((d, i) => (
                  <button
                    key={d}
                    type="button"
                    onClick={() => toggleDay(i)}
                    className={`rounded-full px-3 py-1 text-xs font-medium transition ${
                      recurDays.includes(i) ? "bg-primary/20 text-primary" : "bg-white/10 text-text-secondary"
                    }`}
                  >
                    {d}
                  </button>
                ))}
              </div>
              <div className="mt-3 grid gap-3 sm:grid-cols-2">
                <div>
                  <label className={label}>Departure time</label>
                  <Input type="time" value={recurTime} onChange={(e) => setRecurTime(e.target.value)} />
                </div>
                <div>
                  <label className={label}>Until date</label>
                  <Input type="date" value={recurUntil} onChange={(e) => setRecurUntil(e.target.value)} />
                </div>
              </div>
            </div>
          )}

          <div className="mt-4 flex gap-2">
            <Button onClick={onCreate} disabled={saving}>{saving ? "Creating…" : "Create trip(s)"}</Button>
            <Button variant="ghost" onClick={() => setCreating(false)}>Cancel</Button>
          </div>
        </div>
      )}

      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading trips…</p>
      ) : trips.length === 0 ? (
        <div className="mt-6 rounded-xl border border-dashed border-white/15 p-8 text-center">
          <Calendar className="mx-auto h-8 w-8 text-text-muted" />
          <p className="mt-2 text-sm text-text-secondary">No trips scheduled. Add routes and buses first.</p>
        </div>
      ) : (
        <div className="mt-4 space-y-3">
          {trips.map((t) => (
            <div key={t.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <p className="font-medium text-text-primary">{t.origin} → {t.destination}</p>
                  <p className="mt-1 text-xs text-text-secondary">
                    {new Date(t.departureAt).toLocaleString()} – {new Date(t.arrivalAt).toLocaleTimeString()}
                    {t.busName && ` · ${t.busName}`}
                  </p>
                  <p className="mt-1 text-xs text-text-muted">
                    {t.availableSeats}/{t.totalSeats} seats · {t.baseFare != null ? formatInr(t.baseFare) : "—"}
                    {t.recurringGroupId && " · Recurring"}
                  </p>
                </div>
                <span className="rounded-full bg-white/10 px-2.5 py-1 text-xs text-text-secondary">
                  {BUS_TRIP_STATUS_LABEL[t.status]}
                </span>
              </div>
              {(t.status === "SCHEDULED" || t.status === "BOARDING") && (
                <Button size="sm" variant="ghost" className="mt-3" disabled={busy} onClick={() => onCancelTrip(t)}>
                  Cancel trip
                </Button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
