"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  CAR_CATEGORIES,
  createCar,
  deleteCar,
  labelize,
  listCarFleet,
  updateCar,
  type Car,
  type CarFleetStatus,
  type CarUpsertPayload,
} from "@/lib/api/cars";
import { Car as CarIcon, Pencil, Plus, Trash2 } from "lucide-react";

const EMPTY: CarUpsertPayload = {
  name: "",
  category: "SEDAN",
  seats: 5,
  doors: 4,
  airConditioning: true,
  visible: true,
  status: "ACTIVE",
};

interface Props {
  operatorId: string;
}

export function FleetManager({ operatorId }: Props) {
  const qc = useQueryClient();
  const [editing, setEditing] = useState<Car | null>(null);
  const [form, setForm] = useState<CarUpsertPayload>(EMPTY);
  const [showForm, setShowForm] = useState(false);
  const [saving, setSaving] = useState(false);

  const { data, isLoading } = useQuery({
    queryKey: ["car-fleet", operatorId],
    queryFn: () => listCarFleet(operatorId),
  });

  const fleet: Car[] = data?.data ?? [];
  const label = "mb-1 block text-xs text-text-secondary";
  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";
  const num = (v: string) => (v === "" ? undefined : Number(v));

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY);
    setShowForm(true);
  };

  const openEdit = (c: Car) => {
    setEditing(c);
    setForm({
      name: c.name,
      brand: c.brand,
      model: c.model,
      year: c.year,
      registrationNumber: c.registrationNumber,
      category: c.category,
      fuelType: c.fuelType,
      transmission: c.transmission,
      seats: c.seats,
      doors: c.doors,
      luggageCapacity: c.luggageCapacity,
      airConditioning: c.airConditioning,
      gps: c.gps,
      bluetooth: c.bluetooth,
      childSeat: c.childSeat,
      color: c.color,
      hourlyRate: c.hourlyRate,
      dailyRate: c.dailyRate,
      weeklyRate: c.weeklyRate,
      monthlyRate: c.monthlyRate,
      status: c.status,
      visible: c.visible,
      maintenanceUntil: c.maintenanceUntil,
    });
    setShowForm(true);
  };

  const onSave = async () => {
    if (!form.name?.trim()) {
      toast.error("Car name is required");
      return;
    }
    setSaving(true);
    try {
      if (editing) {
        await updateCar(operatorId, editing.id, form);
        toast.success("Car updated");
      } else {
        await createCar(operatorId, form);
        toast.success("Car added");
      }
      setShowForm(false);
      await qc.invalidateQueries({ queryKey: ["car-fleet", operatorId] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save car"));
    } finally {
      setSaving(false);
    }
  };

  const onDelete = async (c: Car) => {
    if (!confirm(`Remove "${c.name}" from fleet?`)) return;
    try {
      await deleteCar(operatorId, c.id);
      toast.success("Car removed");
      await qc.invalidateQueries({ queryKey: ["car-fleet", operatorId] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not delete"));
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between">
        <h3 className="font-semibold text-text-primary">Fleet ({fleet.length})</h3>
        <Button size="sm" onClick={openCreate}><Plus className="h-4 w-4" /> Add car</Button>
      </div>

      {showForm && (
        <div className="mt-4 rounded-xl border border-white/10 bg-white/5 p-4">
          <h4 className="font-medium text-text-primary">{editing ? "Edit car" : "New car"}</h4>
          <div className="mt-4 grid gap-3 sm:grid-cols-2">
            <div>
              <label className={label}>Name *</label>
              <Input value={form.name} onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))} />
            </div>
            <div>
              <label className={label}>Category</label>
              <select className={selectCls} value={form.category} onChange={(e) => setForm((f) => ({ ...f, category: e.target.value as CarUpsertPayload["category"] }))}>
                {CAR_CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
              </select>
            </div>
            <div>
              <label className={label}>Brand</label>
              <Input value={form.brand ?? ""} onChange={(e) => setForm((f) => ({ ...f, brand: e.target.value }))} />
            </div>
            <div>
              <label className={label}>Model</label>
              <Input value={form.model ?? ""} onChange={(e) => setForm((f) => ({ ...f, model: e.target.value }))} />
            </div>
            <div>
              <label className={label}>Seats</label>
              <Input type="number" value={form.seats ?? 5} onChange={(e) => setForm((f) => ({ ...f, seats: num(e.target.value) }))} />
            </div>
            <div>
              <label className={label}>Daily rate override</label>
              <Input type="number" value={form.dailyRate ?? ""} onChange={(e) => setForm((f) => ({ ...f, dailyRate: num(e.target.value) }))} />
            </div>
            <div>
              <label className={label}>Status</label>
              <select className={selectCls} value={form.status} onChange={(e) => setForm((f) => ({ ...f, status: e.target.value as CarFleetStatus }))}>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
                <option value="MAINTENANCE">Maintenance</option>
              </select>
            </div>
            <div>
              <label className={label}>Maintenance until</label>
              <Input type="datetime-local" value={form.maintenanceUntil?.slice(0, 16) ?? ""} onChange={(e) => setForm((f) => ({ ...f, maintenanceUntil: e.target.value ? new Date(e.target.value).toISOString() : undefined }))} />
            </div>
          </div>
          <div className="mt-4 flex gap-2">
            <Button size="sm" onClick={onSave} disabled={saving}>{saving ? "Saving…" : "Save"}</Button>
            <Button size="sm" variant="outline" onClick={() => setShowForm(false)}>Cancel</Button>
          </div>
        </div>
      )}

      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading fleet…</p>
      ) : fleet.length === 0 ? (
        <p className="mt-4 text-sm text-text-secondary">No cars yet. Add your first vehicle.</p>
      ) : (
        <div className="mt-4 space-y-3">
          {fleet.map((c) => (
            <div key={c.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-white/10 bg-white/5 p-4">
              <div className="flex items-start gap-3">
                <CarIcon className="mt-0.5 h-5 w-5 text-text-muted" />
                <div>
                  <p className="font-medium text-text-primary">{c.name}</p>
                  <p className="text-sm text-text-secondary">
                    {labelize(c.category)}
                    {c.brand && ` · ${c.brand}`}
                    {c.model && ` ${c.model}`}
                    · {c.seats} seats
                  </p>
                  <p className="mt-1 text-xs text-text-muted">
                    {c.status}{c.maintenanceUntil && ` · maintenance until ${new Date(c.maintenanceUntil).toLocaleString()}`}
                  </p>
                </div>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => openEdit(c)}><Pencil className="h-3.5 w-3.5" /></Button>
                <Button size="sm" variant="outline" onClick={() => onDelete(c)}><Trash2 className="h-3.5 w-3.5" /></Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
