"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  ROUTE_FREQUENCIES,
  createRoute,
  deleteRoute,
  listRoutes,
  updateRoute,
  labelize,
  type BusRoute,
  type BusRouteUpsertPayload,
  type RouteFrequency,
} from "@/lib/api/buses";
import { MapPin, Pencil, Plus, Trash2 } from "lucide-react";

const EMPTY: BusRouteUpsertPayload = {
  origin: "",
  destination: "",
  durationMinutes: 0,
  frequency: "DAILY",
  active: true,
};

interface Props {
  operatorId: string;
}

export function RoutesManager({ operatorId }: Props) {
  const [editing, setEditing] = useState<BusRoute | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<BusRouteUpsertPayload>(EMPTY);
  const [stopsText, setStopsText] = useState("");
  const [saving, setSaving] = useState(false);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["bus-routes", operatorId],
    queryFn: () => listRoutes(operatorId),
  });
  const routes = data?.data ?? [];

  const resetForm = () => {
    setForm(EMPTY);
    setStopsText("");
    setEditing(null);
    setCreating(false);
  };

  const startCreate = () => {
    setForm(EMPTY);
    setStopsText("");
    setEditing(null);
    setCreating(true);
  };

  const startEdit = (r: BusRoute) => {
    setCreating(false);
    setEditing(r);
    setForm({
      name: r.name,
      origin: r.origin,
      destination: r.destination,
      originLat: r.originLat,
      originLng: r.originLng,
      destinationLat: r.destinationLat,
      destinationLng: r.destinationLng,
      distanceKm: r.distanceKm,
      durationMinutes: r.durationMinutes,
      frequency: r.frequency,
      active: r.active,
    });
    setStopsText((r.intermediateStops ?? []).map((s) => s.name).join(", "));
  };

  const onSave = async () => {
    if (!form.origin.trim() || !form.destination.trim()) {
      toast.error("Origin and destination are required");
      return;
    }
    const intermediateStops = stopsText
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean)
      .map((name) => ({ name }));
    setSaving(true);
    try {
      const payload = { ...form, intermediateStops };
      if (editing) {
        await updateRoute(operatorId, editing.id, payload);
        toast.success("Route updated");
      } else {
        await createRoute(operatorId, payload);
        toast.success("Route created");
      }
      resetForm();
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save route"));
    } finally {
      setSaving(false);
    }
  };

  const onDelete = async (r: BusRoute) => {
    if (!confirm(`Delete route ${r.origin} → ${r.destination}?`)) return;
    try {
      await deleteRoute(operatorId, r.id);
      toast.success("Route deleted");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not delete"));
    }
  };

  const label = "mb-1 block text-xs text-text-secondary";
  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";

  return (
    <div>
      <div className="flex items-center justify-between">
        <h3 className="font-semibold text-text-primary">Routes ({routes.length})</h3>
        <Button size="sm" onClick={startCreate}>
          <Plus className="h-4 w-4" /> Add route
        </Button>
      </div>

      {(creating || editing) && (
        <div className="mt-4 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h4 className="font-medium text-text-primary">{editing ? "Edit route" : "New route"}</h4>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className={label}>Route name (optional)</label>
              <Input value={form.name ?? ""} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Mumbai–Pune Express" />
            </div>
            <div>
              <label className={label}>Origin *</label>
              <Input value={form.origin} onChange={(e) => setForm({ ...form, origin: e.target.value })} />
            </div>
            <div>
              <label className={label}>Destination *</label>
              <Input value={form.destination} onChange={(e) => setForm({ ...form, destination: e.target.value })} />
            </div>
            <div>
              <label className={label}>Distance (km)</label>
              <Input type="number" value={form.distanceKm ?? ""} onChange={(e) => setForm({ ...form, distanceKm: e.target.value ? Number(e.target.value) : undefined })} />
            </div>
            <div>
              <label className={label}>Duration (minutes)</label>
              <Input type="number" value={form.durationMinutes ?? 0} onChange={(e) => setForm({ ...form, durationMinutes: Number(e.target.value) })} />
            </div>
            <div>
              <label className={label}>Frequency</label>
              <select className={selectCls} value={form.frequency} onChange={(e) => setForm({ ...form, frequency: e.target.value as RouteFrequency })}>
                {ROUTE_FREQUENCIES.map((f) => (
                  <option key={f.value} value={f.value}>{f.label}</option>
                ))}
              </select>
            </div>
            <div className="sm:col-span-2">
              <label className={label}>Intermediate stops (comma-separated)</label>
              <Input value={stopsText} onChange={(e) => setStopsText(e.target.value)} placeholder="Lonavala, Khandala" />
            </div>
          </div>
          <label className="mt-3 flex items-center gap-2 text-sm text-text-secondary">
            <input type="checkbox" checked={!!form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
            Active route
          </label>
          <div className="mt-4 flex gap-2">
            <Button onClick={onSave} disabled={saving}>{saving ? "Saving…" : editing ? "Update route" : "Create route"}</Button>
            <Button variant="ghost" onClick={resetForm}>Cancel</Button>
          </div>
        </div>
      )}

      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading routes…</p>
      ) : routes.length === 0 ? (
        <div className="mt-6 rounded-xl border border-dashed border-white/15 p-8 text-center">
          <MapPin className="mx-auto h-8 w-8 text-text-muted" />
          <p className="mt-2 text-sm text-text-secondary">No routes yet. Define origin–destination pairs before scheduling trips.</p>
        </div>
      ) : (
        <div className="mt-4 space-y-3">
          {routes.map((r) => (
            <div key={r.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-white/10 bg-white/5 p-4">
              <div>
                <p className="font-medium text-text-primary">
                  {r.name || `${r.origin} → ${r.destination}`}
                </p>
                <p className="mt-1 text-xs text-text-secondary">
                  {r.distanceKm != null ? `${r.distanceKm} km · ` : ""}
                  {r.durationMinutes} min · {labelize(r.frequency)}
                  {!r.active && " · Inactive"}
                  {(r.intermediateStops?.length ?? 0) > 0 && ` · ${r.intermediateStops.length} stop(s)`}
                </p>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => startEdit(r)}><Pencil className="h-3.5 w-3.5" /></Button>
                <Button size="sm" variant="ghost" onClick={() => onDelete(r)}><Trash2 className="h-3.5 w-3.5" /></Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
