"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import {
  createVehicle,
  deleteVehicle,
  deleteVehicleImage,
  listVehicles,
  uploadVehicleImage,
  updateVehicle,
  VEHICLE_CATEGORIES,
  FUEL_TYPES,
  TRANSMISSION_TYPES,
  labelize,
  type Vehicle,
  type VehicleCategory,
  type VehicleUpsertPayload,
  type FuelType,
  type TransmissionType,
  type VehicleStatus,
} from "@/lib/api/taxis";
import { formatInr } from "@/lib/trips/format";
import { Car, Pencil, Plus, Trash2 } from "lucide-react";

const EMPTY: VehicleUpsertPayload = {
  name: "",
  registrationNumber: "",
  category: "SEDAN",
  seats: 4,
  luggageCapacity: 1,
  airConditioning: true,
  baseFare: 0,
  perKmRate: 0,
  perMinuteRate: 0,
  visible: true,
};

interface Props {
  operatorId: string;
}

export function FleetManager({ operatorId }: Props) {
  const qc = useQueryClient();
  const [editing, setEditing] = useState<Vehicle | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<VehicleUpsertPayload>(EMPTY);
  const [saving, setSaving] = useState(false);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["vehicles", operatorId],
    queryFn: () => listVehicles(operatorId),
  });
  const vehicles = data?.data ?? [];

  const resetForm = () => {
    setForm(EMPTY);
    setEditing(null);
    setCreating(false);
  };

  const startCreate = () => {
    setForm(EMPTY);
    setEditing(null);
    setCreating(true);
  };

  const startEdit = (v: Vehicle) => {
    setCreating(false);
    setEditing(v);
    setForm({
      name: v.name,
      registrationNumber: v.registrationNumber,
      category: v.category,
      fuelType: v.fuelType,
      transmission: v.transmission,
      seats: v.seats,
      luggageCapacity: v.luggageCapacity,
      airConditioning: v.airConditioning,
      color: v.color,
      baseFare: v.baseFare,
      perKmRate: v.perKmRate,
      perMinuteRate: v.perMinuteRate,
      status: v.status,
      visible: v.visible,
      coverImageUrl: v.coverImageUrl,
    });
  };

  const onSave = async () => {
    if (!form.name.trim() || !form.registrationNumber.trim()) {
      toast.error("Vehicle name and registration are required");
      return;
    }
    setSaving(true);
    try {
      if (editing) {
        await updateVehicle(operatorId, editing.id, form);
        toast.success("Vehicle updated");
      } else {
        await createVehicle(operatorId, form);
        toast.success("Vehicle added");
      }
      resetForm();
      await refetch();
      await qc.invalidateQueries({ queryKey: ["my-taxi", operatorId] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save vehicle"));
    } finally {
      setSaving(false);
    }
  };

  const onDelete = async (v: Vehicle) => {
    if (!confirm(`Remove "${v.name}" from the fleet?`)) return;
    try {
      await deleteVehicle(operatorId, v.id);
      toast.success("Vehicle removed");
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
        <h3 className="font-semibold text-text-primary">Fleet ({vehicles.length})</h3>
        <Button size="sm" onClick={startCreate}>
          <Plus className="h-4 w-4" /> Add vehicle
        </Button>
      </div>

      {(creating || editing) && (
        <div className="mt-4 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h4 className="font-medium text-text-primary">{editing ? "Edit vehicle" : "New vehicle"}</h4>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div>
              <label className={label}>Name *</label>
              <Input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Swift Dzire" />
            </div>
            <div>
              <label className={label}>Registration *</label>
              <Input
                value={form.registrationNumber}
                onChange={(e) => setForm({ ...form, registrationNumber: e.target.value })}
                placeholder="DL01AB1234"
              />
            </div>
            <div>
              <label className={label}>Category</label>
              <select
                className={selectCls}
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value as VehicleCategory })}
              >
                {VEHICLE_CATEGORIES.map((c) => (
                  <option key={c.value} value={c.value}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className={label}>Status</label>
              <select
                className={selectCls}
                value={form.status ?? "ACTIVE"}
                onChange={(e) => setForm({ ...form, status: e.target.value as VehicleStatus })}
              >
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
                <option value="MAINTENANCE">Maintenance</option>
              </select>
            </div>
            <div>
              <label className={label}>Fuel type</label>
              <select
                className={selectCls}
                value={form.fuelType ?? ""}
                onChange={(e) => setForm({ ...form, fuelType: (e.target.value || undefined) as FuelType })}
              >
                <option value="">—</option>
                {FUEL_TYPES.map((f) => (
                  <option key={f} value={f}>
                    {labelize(f)}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className={label}>Transmission</label>
              <select
                className={selectCls}
                value={form.transmission ?? ""}
                onChange={(e) => setForm({ ...form, transmission: (e.target.value || undefined) as TransmissionType })}
              >
                <option value="">—</option>
                {TRANSMISSION_TYPES.map((t) => (
                  <option key={t} value={t}>
                    {labelize(t)}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className={label}>Seats</label>
              <Input type="number" value={form.seats} onChange={(e) => setForm({ ...form, seats: Number(e.target.value) })} />
            </div>
            <div>
              <label className={label}>Luggage capacity</label>
              <Input
                type="number"
                value={form.luggageCapacity}
                onChange={(e) => setForm({ ...form, luggageCapacity: Number(e.target.value) })}
              />
            </div>
            <div>
              <label className={label}>Base fare</label>
              <Input type="number" value={form.baseFare} onChange={(e) => setForm({ ...form, baseFare: Number(e.target.value) })} />
            </div>
            <div>
              <label className={label}>Per km rate</label>
              <Input type="number" value={form.perKmRate} onChange={(e) => setForm({ ...form, perKmRate: Number(e.target.value) })} />
            </div>
            <div>
              <label className={label}>Per minute rate</label>
              <Input
                type="number"
                value={form.perMinuteRate ?? 0}
                onChange={(e) => setForm({ ...form, perMinuteRate: Number(e.target.value) })}
              />
            </div>
            <div>
              <label className={label}>Color</label>
              <Input value={form.color ?? ""} onChange={(e) => setForm({ ...form, color: e.target.value })} />
            </div>
          </div>
          <div className="mt-3 flex flex-wrap gap-4 text-sm text-text-secondary">
            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={form.airConditioning}
                onChange={(e) => setForm({ ...form, airConditioning: e.target.checked })}
              />
              Air conditioning
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={form.visible} onChange={(e) => setForm({ ...form, visible: e.target.checked })} />
              Visible to guests
            </label>
          </div>
          {editing && (
            <div className="mt-6 border-t border-white/10 pt-4">
              <ImageManager
                title="Vehicle photos"
                images={editing.images ?? []}
                onUpload={async (file) => {
                  await uploadVehicleImage(operatorId, editing.id, file);
                  await refetch();
                  const updated = (await listVehicles(operatorId)).data?.find((x) => x.id === editing.id);
                  if (updated) setEditing(updated);
                }}
                onDelete={async (imageId) => {
                  await deleteVehicleImage(operatorId, editing.id, imageId);
                  await refetch();
                  const updated = (await listVehicles(operatorId)).data?.find((x) => x.id === editing.id);
                  if (updated) setEditing(updated);
                }}
              />
            </div>
          )}
          <div className="mt-4 flex gap-2">
            <Button onClick={onSave} disabled={saving}>
              {saving ? "Saving…" : editing ? "Update vehicle" : "Add vehicle"}
            </Button>
            <Button variant="ghost" onClick={resetForm}>
              Cancel
            </Button>
          </div>
        </div>
      )}

      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading fleet…</p>
      ) : vehicles.length === 0 ? (
        <div className="mt-6 rounded-xl border border-dashed border-white/15 p-8 text-center">
          <Car className="mx-auto h-8 w-8 text-text-muted" />
          <p className="mt-2 text-sm text-text-secondary">No vehicles yet. Add your first cab to start taking rides.</p>
        </div>
      ) : (
        <div className="mt-4 space-y-3">
          {vehicles.map((v) => (
            <div key={v.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-white/10 bg-white/5 p-4">
              <div>
                <p className="font-medium text-text-primary">
                  {v.name}{" "}
                  <span className="text-xs font-normal text-text-secondary">({v.registrationNumber})</span>
                </p>
                <p className="mt-1 text-xs text-text-secondary">
                  {labelize(v.category)} · {v.seats} seats · {formatInr(v.baseFare)} base + {formatInr(v.perKmRate)}/km
                  {!v.visible && " · Hidden"}
                  {v.status !== "ACTIVE" && ` · ${labelize(v.status)}`}
                </p>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => startEdit(v)}>
                  <Pencil className="h-3.5 w-3.5" />
                </Button>
                <Button size="sm" variant="ghost" onClick={() => onDelete(v)}>
                  <Trash2 className="h-3.5 w-3.5" />
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
