"use client";

import { useState } from "react";
import { Plus, Loader2 } from "lucide-react";
import { toast } from "sonner";
import type { InventoryCard } from "@/lib/api/bookings";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import type { VehicleUiStatus } from "@/lib/constants/partner";
import { cn } from "@/lib/utils";

const STATUS_LABEL: Record<VehicleUiStatus, { label: string; className: string }> = {
  AVAILABLE: { label: "Available", className: "bg-success/15 text-success" },
  ON_TRIP: { label: "On trip", className: "bg-warning/15 text-warning" },
  MAINTENANCE: { label: "Maintenance", className: "bg-danger/15 text-danger" },
};

export function VehicleInventoryPanel({
  items,
  vehicleStatuses,
  onStatusChange,
  onCreate,
}: {
  items: InventoryCard[];
  vehicleStatuses: Record<string, VehicleUiStatus>;
  onStatusChange: (id: string, status: VehicleUiStatus) => void;
  onCreate: (payload: Record<string, unknown>) => Promise<void>;
}) {
  const [open, setOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [brand, setBrand] = useState("");
  const [model, setModel] = useState("");
  const [plate, setPlate] = useState("");
  const [price, setPrice] = useState("1200");

  const resetForm = () => {
    setBrand("");
    setModel("");
    setPlate("");
    setPrice("1200");
  };

  const closePanel = () => {
    if (saving) return;
    setOpen(false);
  };

  const handleSave = async () => {
    const name = `${brand} ${model}`.trim();
    if (!name && !plate.trim()) {
      toast.error("Enter brand & model or a plate number");
      return;
    }
    const basePrice = parseFloat(price);
    if (!Number.isFinite(basePrice) || basePrice <= 0) {
      toast.error("Enter a valid price per day");
      return;
    }
    setSaving(true);
    try {
      await onCreate({
        name: name || plate.trim(),
        basePrice,
        capacity: 4,
        description: plate.trim() || undefined,
        status: "ACTIVE",
      });
      toast.success("Vehicle added to your fleet");
      resetForm();
      setOpen(false);
    } catch {
      // Parent surfaces API error via toast
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <div className="flex justify-between">
        <h2 className="font-display text-lg font-semibold text-primary">Fleet</h2>
        <Button type="button" className="gap-2" onClick={() => setOpen(true)}>
          <Plus className="h-4 w-4" /> Add vehicle
        </Button>
      </div>

      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {items.map((v) => {
          const uiStatus = vehicleStatuses[v.id] ?? "AVAILABLE";
          const st = STATUS_LABEL[uiStatus];
          return (
            <article key={v.id} className="card-tactile overflow-hidden">
              <div className="flex aspect-video items-center justify-center bg-border text-4xl">🚗</div>
              <div className="p-4">
                <p className="font-semibold text-primary">{v.name}</p>
                <p className="text-sm text-text-secondary">{v.inventoryType.replace(/_/g, " ")}</p>
                <p className="mt-1 font-mono-data text-primary">{formatInr(v.basePrice)}/day</p>
                <select
                  className="mt-3 w-full rounded-[10px] border border-border bg-surface px-2 py-1.5 text-xs"
                  value={uiStatus}
                  onChange={(e) => onStatusChange(v.id, e.target.value as VehicleUiStatus)}
                >
                  {Object.keys(STATUS_LABEL).map((k) => (
                    <option key={k} value={k}>
                      {STATUS_LABEL[k as VehicleUiStatus].label}
                    </option>
                  ))}
                </select>
                <span className={cn("mt-2 inline-block rounded-full px-2 py-0.5 text-xs font-medium", st.className)}>
                  {st.label}
                </span>
              </div>
            </article>
          );
        })}
      </div>

      {items.length === 0 && (
        <p className="mt-6 text-center text-text-secondary">No vehicles yet. Add your first vehicle to the fleet.</p>
      )}

      {open && (
        <div
          className="fixed inset-0 z-[100] flex justify-end bg-black/50 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-labelledby="add-vehicle-title"
          onClick={closePanel}
        >
          <div
            className="h-full w-full max-w-md overflow-y-auto border-l border-border bg-surface p-6 shadow-[var(--shadow-elevated)]"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 id="add-vehicle-title" className="font-display text-xl font-semibold text-primary">
              Add vehicle
            </h3>
            <div className="mt-6 space-y-4">
              <div>
                <Label>Brand</Label>
                <Input className="mt-1" value={brand} onChange={(e) => setBrand(e.target.value)} placeholder="Royal Enfield" />
              </div>
              <div>
                <Label>Model</Label>
                <Input className="mt-1" value={model} onChange={(e) => setModel(e.target.value)} placeholder="Himalayan" />
              </div>
              <div>
                <Label>Plate number</Label>
                <Input className="mt-1" value={plate} onChange={(e) => setPlate(e.target.value)} placeholder="HP-12-AB-1234" />
              </div>
              <div>
                <Label>Price per day (₹)</Label>
                <Input type="number" min={1} className="mt-1" value={price} onChange={(e) => setPrice(e.target.value)} />
              </div>
              <div className="rounded-[12px] border border-dashed border-border p-4 text-center text-sm text-text-secondary">
                Insurance documents — upload after save
              </div>
              <Button type="button" className="w-full" disabled={saving} onClick={() => void handleSave()}>
                {saving ? (
                  <>
                    <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    Saving…
                  </>
                ) : (
                  "Save vehicle"
                )}
              </Button>
              <Button type="button" variant="ghost" className="w-full" disabled={saving} onClick={closePanel}>
                Cancel
              </Button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
