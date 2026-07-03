"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  BIKE_CATEGORIES,
  createBike,
  deleteBike,
  labelize,
  listBikeFleet,
  updateBike,
  type Bike,
  type BikeFleetStatus,
  type BikeUpsertPayload,
} from "@/lib/api/bikes";
import { Bike as BikeIcon, Pencil, Plus, Trash2 } from "lucide-react";

const EMPTY: BikeUpsertPayload = {
  name: "",
  category: "SCOOTER",
  helmetIncluded: true,
  visible: true,
  status: "ACTIVE",
};

interface Props {
  operatorId: string;
}

export function FleetManager({ operatorId }: Props) {
  const qc = useQueryClient();
  const [editing, setEditing] = useState<Bike | null>(null);
  const [form, setForm] = useState<BikeUpsertPayload>(EMPTY);
  const [showForm, setShowForm] = useState(false);
  const [saving, setSaving] = useState(false);

  const { data, isLoading } = useQuery({
    queryKey: ["bike-fleet", operatorId],
    queryFn: () => listBikeFleet(operatorId),
  });

  const fleet: Bike[] = data?.data ?? [];

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY);
    setShowForm(true);
  };

  const openEdit = (b: Bike) => {
    setEditing(b);
    setForm({
      name: b.name,
      brand: b.brand,
      model: b.model,
      year: b.year,
      registrationNumber: b.registrationNumber,
      category: b.category,
      engineCc: b.engineCc,
      fuelType: b.fuelType,
      transmission: b.transmission,
      helmetIncluded: b.helmetIncluded,
      topBox: b.topBox,
      mobileHolder: b.mobileHolder,
      abs: b.abs,
      mileage: b.mileage,
      color: b.color,
      hourlyRate: b.hourlyRate,
      halfDayRate: b.halfDayRate,
      fullDayRate: b.fullDayRate,
      weeklyRate: b.weeklyRate,
      monthlyRate: b.monthlyRate,
      status: b.status,
      visible: b.visible,
      maintenanceUntil: b.maintenanceUntil,
    });
    setShowForm(true);
  };

  const onSave = async () => {
    if (!form.name?.trim()) {
      toast.error("Bike name is required");
      return;
    }
    setSaving(true);
    try {
      if (editing) {
        await updateBike(operatorId, editing.id, form);
        toast.success("Bike updated");
      } else {
        await createBike(operatorId, form);
        toast.success("Bike added");
      }
      setShowForm(false);
      await qc.invalidateQueries({ queryKey: ["bike-fleet", operatorId] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save bike"));
    } finally {
      setSaving(false);
    }
  };

  const onDelete = async (b: Bike) => {
    if (!confirm(`Remove "${b.name}" from fleet?`)) return;
    try {
      await deleteBike(operatorId, b.id);
      toast.success("Bike removed");
      await qc.invalidateQueries({ queryKey: ["bike-fleet", operatorId] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not delete"));
    }
  };

  const label = "mb-1 block text-xs text-text-secondary";
  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";
  const num = (v: string) => (v === "" ? undefined : Number(v));

  return (
    <div>
      <div className="flex items-center justify-between">
        <h3 className="font-semibold text-text-primary">Fleet ({fleet.length})</h3>
        <Button size="sm" onClick={openCreate}><Plus className="h-4 w-4" /> Add bike</Button>
      </div>

      {showForm && (
        <div className="mt-4 rounded-xl border border-white/10 bg-white/5 p-4">
          <h4 className="font-medium text-text-primary">{editing ? "Edit bike" : "New bike"}</h4>
          <div className="mt-4 grid gap-3 sm:grid-cols-2">
            <div>
              <label className={label}>Name *</label>
              <Input value={form.name} onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))} />
            </div>
            <div>
              <label className={label}>Category</label>
              <select className={selectCls} value={form.category} onChange={(e) => setForm((f) => ({ ...f, category: e.target.value as BikeUpsertPayload["category"] }))}>
                {BIKE_CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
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
              <label className={label}>Registration</label>
              <Input value={form.registrationNumber ?? ""} onChange={(e) => setForm((f) => ({ ...f, registrationNumber: e.target.value }))} />
            </div>
            <div>
              <label className={label}>Full day rate override</label>
              <Input type="number" value={form.fullDayRate ?? ""} onChange={(e) => setForm((f) => ({ ...f, fullDayRate: num(e.target.value) }))} />
            </div>
            <div>
              <label className={label}>Status</label>
              <select className={selectCls} value={form.status} onChange={(e) => setForm((f) => ({ ...f, status: e.target.value as BikeFleetStatus }))}>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
                <option value="MAINTENANCE">Maintenance</option>
              </select>
            </div>
            <div>
              <label className={label}>Maintenance until</label>
              <Input type="datetime-local" value={form.maintenanceUntil?.slice(0, 16) ?? ""} onChange={(e) => setForm((f) => ({ ...f, maintenanceUntil: e.target.value ? new Date(e.target.value).toISOString() : undefined }))} />
            </div>
            <label className="flex items-center gap-2 text-sm text-text-secondary sm:col-span-2">
              <input type="checkbox" checked={form.helmetIncluded ?? true} onChange={(e) => setForm((f) => ({ ...f, helmetIncluded: e.target.checked }))} />
              Helmet included
            </label>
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
        <p className="mt-4 text-sm text-text-secondary">No bikes yet. Add your first two-wheeler.</p>
      ) : (
        <div className="mt-4 space-y-3">
          {fleet.map((b) => (
            <div key={b.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-white/10 bg-white/5 p-4">
              <div className="flex items-start gap-3">
                <BikeIcon className="mt-0.5 h-5 w-5 text-text-muted" />
                <div>
                  <p className="font-medium text-text-primary">{b.name}</p>
                  <p className="text-sm text-text-secondary">
                    {labelize(b.category)}
                    {b.brand && ` · ${b.brand}`}
                    {b.model && ` ${b.model}`}
                    {b.registrationNumber && ` · ${b.registrationNumber}`}
                  </p>
                  <p className="mt-1 text-xs text-text-muted">
                    {b.status}{b.maintenanceUntil && ` · maintenance until ${new Date(b.maintenanceUntil).toLocaleString()}`}
                  </p>
                </div>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => openEdit(b)}><Pencil className="h-3.5 w-3.5" /></Button>
                <Button size="sm" variant="outline" onClick={() => onDelete(b)}><Trash2 className="h-3.5 w-3.5" /></Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
