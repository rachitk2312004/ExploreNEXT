"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  createDriver,
  deleteDriver,
  listDrivers,
  listVehicles,
  setDriverAvailability,
  updateDriver,
  labelize,
  type Driver,
  type DriverUpsertPayload,
  type DriverVerificationStatus,
} from "@/lib/api/taxis";
import { Pencil, Plus, Trash2, User } from "lucide-react";

const EMPTY: DriverUpsertPayload = {
  name: "",
  licenseNumber: "",
  experienceYears: 0,
  available: true,
  active: true,
};

interface Props {
  operatorId: string;
}

export function DriversManager({ operatorId }: Props) {
  const [editing, setEditing] = useState<Driver | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<DriverUpsertPayload>(EMPTY);
  const [langsText, setLangsText] = useState("");
  const [saving, setSaving] = useState(false);

  const { data, refetch } = useQuery({
    queryKey: ["drivers", operatorId],
    queryFn: () => listDrivers(operatorId),
  });
  const { data: vehiclesRes } = useQuery({
    queryKey: ["vehicles", operatorId],
    queryFn: () => listVehicles(operatorId),
  });
  const drivers = data?.data ?? [];
  const vehicles = vehiclesRes?.data ?? [];

  const reset = () => {
    setForm(EMPTY);
    setLangsText("");
    setEditing(null);
    setCreating(false);
  };

  const startEdit = (d: Driver) => {
    setCreating(false);
    setEditing(d);
    setLangsText((d.languages ?? []).join(", "));
    setForm({
      name: d.name,
      licenseNumber: d.licenseNumber,
      phone: d.phone,
      languages: d.languages,
      experienceYears: d.experienceYears,
      rating: d.rating,
      assignedVehicleId: d.assignedVehicleId,
      verificationStatus: d.verificationStatus,
      available: d.available,
      active: d.active,
      photoUrl: d.photoUrl,
    });
  };

  const onSave = async () => {
    if (!form.name.trim() || !form.licenseNumber.trim()) {
      toast.error("Driver name and license are required");
      return;
    }
    setSaving(true);
    try {
      const languages = langsText
        .split(",")
        .map((l) => l.trim())
        .filter(Boolean);
      const payload = { ...form, languages };
      if (editing) {
        await updateDriver(operatorId, editing.id, payload);
        toast.success("Driver updated");
      } else {
        await createDriver(operatorId, payload);
        toast.success("Driver added");
      }
      reset();
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save driver"));
    } finally {
      setSaving(false);
    }
  };

  const onToggleAvail = async (d: Driver) => {
    try {
      await setDriverAvailability(operatorId, d.id, !d.available);
      toast.success(d.available ? "Marked unavailable" : "Marked available");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not update availability"));
    }
  };

  const onDelete = async (d: Driver) => {
    if (!confirm(`Remove driver "${d.name}"?`)) return;
    try {
      await deleteDriver(operatorId, d.id);
      toast.success("Driver removed");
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
        <h3 className="font-semibold text-text-primary">Drivers ({drivers.length})</h3>
        <Button
          size="sm"
          onClick={() => {
            reset();
            setCreating(true);
          }}
        >
          <Plus className="h-4 w-4" /> Add driver
        </Button>
      </div>

      {(creating || editing) && (
        <div className="mt-4 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h4 className="font-medium text-text-primary">{editing ? "Edit driver" : "New driver"}</h4>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div>
              <label className={label}>Name *</label>
              <Input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </div>
            <div>
              <label className={label}>License number *</label>
              <Input value={form.licenseNumber} onChange={(e) => setForm({ ...form, licenseNumber: e.target.value })} />
            </div>
            <div>
              <label className={label}>Phone</label>
              <Input value={form.phone ?? ""} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            </div>
            <div>
              <label className={label}>Experience (years)</label>
              <Input
                type="number"
                value={form.experienceYears}
                onChange={(e) => setForm({ ...form, experienceYears: Number(e.target.value) })}
              />
            </div>
            <div>
              <label className={label}>Assigned vehicle</label>
              <select
                className={selectCls}
                value={form.assignedVehicleId ?? ""}
                onChange={(e) => setForm({ ...form, assignedVehicleId: e.target.value || undefined })}
              >
                <option value="">— None —</option>
                {vehicles.map((v) => (
                  <option key={v.id} value={v.id}>
                    {v.name} ({v.registrationNumber})
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className={label}>Verification status</label>
              <select
                className={selectCls}
                value={form.verificationStatus ?? "PENDING"}
                onChange={(e) =>
                  setForm({ ...form, verificationStatus: e.target.value as DriverVerificationStatus })
                }
              >
                <option value="PENDING">Pending</option>
                <option value="VERIFIED">Verified</option>
                <option value="REJECTED">Rejected</option>
              </select>
            </div>
            <div className="sm:col-span-2">
              <label className={label}>Languages (comma-separated)</label>
              <Input value={langsText} onChange={(e) => setLangsText(e.target.value)} placeholder="Hindi, English" />
            </div>
          </div>
          <div className="mt-3 flex flex-wrap gap-4 text-sm text-text-secondary">
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={form.available} onChange={(e) => setForm({ ...form, available: e.target.checked })} />
              Available for rides
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
              Active
            </label>
          </div>
          <div className="mt-4 flex gap-2">
            <Button onClick={onSave} disabled={saving}>
              {saving ? "Saving…" : editing ? "Update driver" : "Add driver"}
            </Button>
            <Button variant="ghost" onClick={reset}>
              Cancel
            </Button>
          </div>
        </div>
      )}

      {drivers.length === 0 ? (
        <div className="mt-6 rounded-xl border border-dashed border-white/15 p-8 text-center">
          <User className="mx-auto h-8 w-8 text-text-muted" />
          <p className="mt-2 text-sm text-text-secondary">No drivers yet.</p>
        </div>
      ) : (
        <div className="mt-4 space-y-3">
          {drivers.map((d) => (
            <div key={d.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-white/10 bg-white/5 p-4">
              <div>
                <p className="font-medium text-text-primary">
                  {d.name}
                  {!d.available && <span className="ml-2 text-xs text-amber-300">Unavailable</span>}
                  {!d.active && <span className="ml-2 text-xs text-red-300">Inactive</span>}
                </p>
                <p className="mt-1 text-xs text-text-secondary">
                  {d.licenseNumber} · {labelize(d.verificationStatus)}
                  {d.assignedVehicleName && ` · ${d.assignedVehicleName}`}
                  {d.phone && ` · ${d.phone}`}
                </p>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => onToggleAvail(d)}>
                  {d.available ? "Mark busy" : "Mark available"}
                </Button>
                <Button size="sm" variant="outline" onClick={() => startEdit(d)}>
                  <Pencil className="h-3.5 w-3.5" />
                </Button>
                <Button size="sm" variant="ghost" onClick={() => onDelete(d)}>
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
