"use client";

import { useMemo, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import {
  BUS_TYPES,
  SEAT_CLASSES,
  SEAT_LAYOUT_TYPES,
  createBus,
  defaultSeatLayout,
  deleteBus,
  deleteBusImage,
  listFleet,
  updateBus,
  uploadBusImage,
  labelize,
  type Bus,
  type BusFleetStatus,
  type BusType,
  type BusUpsertPayload,
  type SeatClass,
  type SeatDefinition,
  type SeatLayoutType,
} from "@/lib/api/buses";
import { Bus as BusIcon, Pencil, Plus, Trash2, Wand2 } from "lucide-react";
import { cn } from "@/lib/utils";

const EMPTY: BusUpsertPayload = {
  name: "",
  registrationNumber: "",
  busType: "AC",
  capacity: 40,
  amenities: [],
  layoutType: "TWO_BY_TWO",
  seats: [],
  visible: true,
};

const COMMON_AMENITIES = ["WiFi", "USB Charging", "Water Bottle", "Blanket", "Reading Light", "CCTV"];

interface Props {
  operatorId: string;
}

function SeatLayoutEditor({
  seats,
  layoutType,
  onChange,
}: {
  seats: Omit<SeatDefinition, "booked">[];
  layoutType: SeatLayoutType;
  onChange: (seats: Omit<SeatDefinition, "booked">[]) => void;
}) {
  const maxRow = Math.max(...seats.map((s) => s.row), 1);
  const maxCol = Math.max(...seats.map((s) => s.col), 1);

  const grid = useMemo(() => {
    const g: (Omit<SeatDefinition, "booked"> | null)[][] = Array.from({ length: maxRow }, () =>
      Array.from({ length: maxCol }, () => null)
    );
    for (const seat of seats) {
      if (seat.row >= 1 && seat.col >= 1) g[seat.row - 1][seat.col - 1] = seat;
    }
    return g;
  }, [seats, maxRow, maxCol]);

  const updateSeat = (number: string, patch: Partial<Omit<SeatDefinition, "booked">>) => {
    onChange(seats.map((s) => (s.number === number ? { ...s, ...patch } : s)));
  };

  return (
    <div className="mt-4 space-y-3">
      <p className="text-xs text-text-secondary">Click a seat to toggle window / ladies / reserved flags.</p>
      <div className="mx-auto max-w-md space-y-1.5">
        {grid.map((row, ri) => (
          <div key={ri} className="flex justify-center gap-1.5">
            {row.map((seat, ci) => {
              if (!seat) return <div key={ci} className="h-9 w-9" />;
              const flags = [seat.window && "W", seat.ladies && "♀", seat.reserved && "R"].filter(Boolean).join("");
              return (
                <button
                  key={seat.number}
                  type="button"
                  onClick={() => {
                    const cycle = !seat.window ? { window: true } : seat.ladies ? { ladies: false, reserved: true } : seat.reserved ? { reserved: false } : { window: false, ladies: true };
                    updateSeat(seat.number, cycle);
                  }}
                  className={cn(
                    "flex h-9 w-9 flex-col items-center justify-center rounded border text-[9px] font-medium transition",
                    seat.reserved
                      ? "border-amber-500/40 bg-amber-500/10 text-amber-300"
                      : seat.ladies
                        ? "border-pink-500/40 bg-pink-500/10 text-pink-300"
                        : "border-white/20 bg-white/10 text-text-primary hover:border-primary"
                  )}
                  title={`Seat ${seat.number}`}
                >
                  {seat.number}
                  {flags && <span className="text-[7px]">{flags}</span>}
                </button>
              );
            })}
          </div>
        ))}
      </div>
      <div className="flex flex-wrap gap-2">
        {seats.slice(0, 8).map((s) => (
          <select
            key={s.number}
            className="h-8 rounded-lg border border-white/10 bg-white/5 px-2 text-xs text-text-primary"
            value={s.seatClass}
            onChange={(e) => updateSeat(s.number, { seatClass: e.target.value as SeatClass })}
          >
            {SEAT_CLASSES.map((c) => (
              <option key={c.value} value={c.value}>
                {s.number}: {c.label}
              </option>
            ))}
          </select>
        ))}
        {seats.length > 8 && <span className="self-center text-xs text-text-muted">+{seats.length - 8} more seats</span>}
      </div>
      <p className="text-[10px] text-text-muted">Layout: {labelize(layoutType)} · {seats.length} seats</p>
    </div>
  );
}

export function FleetManager({ operatorId }: Props) {
  const qc = useQueryClient();
  const [editing, setEditing] = useState<Bus | null>(null);
  const [creating, setCreating] = useState(false);
  const [form, setForm] = useState<BusUpsertPayload>(EMPTY);
  const [amenitiesText, setAmenitiesText] = useState("");
  const [saving, setSaving] = useState(false);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["bus-fleet", operatorId],
    queryFn: () => listFleet(operatorId),
  });
  const buses = data?.data ?? [];

  const resetForm = () => {
    setForm(EMPTY);
    setAmenitiesText("");
    setEditing(null);
    setCreating(false);
  };

  const startCreate = () => {
    const layoutType: SeatLayoutType = "TWO_BY_TWO";
    const seats = defaultSeatLayout(40, layoutType);
    setForm({ ...EMPTY, layoutType, seats, capacity: 40 });
    setAmenitiesText("");
    setEditing(null);
    setCreating(true);
  };

  const startEdit = (b: Bus) => {
    setCreating(false);
    setEditing(b);
    setForm({
      name: b.name,
      registrationNumber: b.registrationNumber,
      busType: b.busType,
      capacity: b.capacity,
      amenities: b.amenities,
      layoutType: b.layoutType,
      seats: b.seats.map(({ booked: _, ...rest }) => rest),
      status: b.status,
      visible: b.visible,
      coverImageUrl: b.coverImageUrl,
    });
    setAmenitiesText((b.amenities ?? []).join(", "));
  };

  const generateLayout = () => {
    const layoutType = form.layoutType ?? "TWO_BY_TWO";
    const capacity = form.capacity || 40;
    setForm({ ...form, seats: defaultSeatLayout(capacity, layoutType) });
    toast.success("Seat layout generated");
  };

  const onSave = async () => {
    if (!form.name.trim() || !form.registrationNumber.trim()) {
      toast.error("Bus name and registration are required");
      return;
    }
    const amenities = amenitiesText
      .split(",")
      .map((a) => a.trim())
      .filter(Boolean);
    const payload = { ...form, amenities, seats: form.seats?.length ? form.seats : defaultSeatLayout(form.capacity, form.layoutType) };
    setSaving(true);
    try {
      if (editing) {
        await updateBus(operatorId, editing.id, payload);
        toast.success("Bus updated");
      } else {
        await createBus(operatorId, payload);
        toast.success("Bus added");
      }
      resetForm();
      await refetch();
      await qc.invalidateQueries({ queryKey: ["my-bus", operatorId] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save bus"));
    } finally {
      setSaving(false);
    }
  };

  const onDelete = async (b: Bus) => {
    if (!confirm(`Remove "${b.name}" from the fleet?`)) return;
    try {
      await deleteBus(operatorId, b.id);
      toast.success("Bus removed");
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
        <h3 className="font-semibold text-text-primary">Fleet ({buses.length})</h3>
        <Button size="sm" onClick={startCreate}>
          <Plus className="h-4 w-4" /> Add bus
        </Button>
      </div>

      {(creating || editing) && (
        <div className="mt-4 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h4 className="font-medium text-text-primary">{editing ? "Edit bus" : "New bus"}</h4>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div>
              <label className={label}>Name *</label>
              <Input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Volvo Multi-Axle" />
            </div>
            <div>
              <label className={label}>Registration *</label>
              <Input value={form.registrationNumber} onChange={(e) => setForm({ ...form, registrationNumber: e.target.value })} />
            </div>
            <div>
              <label className={label}>Bus type</label>
              <select className={selectCls} value={form.busType} onChange={(e) => setForm({ ...form, busType: e.target.value as BusType })}>
                {BUS_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>{t.label}</option>
                ))}
              </select>
            </div>
            <div>
              <label className={label}>Status</label>
              <select className={selectCls} value={form.status ?? "ACTIVE"} onChange={(e) => setForm({ ...form, status: e.target.value as BusFleetStatus })}>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
                <option value="MAINTENANCE">Maintenance</option>
              </select>
            </div>
            <div>
              <label className={label}>Capacity</label>
              <Input type="number" value={form.capacity} onChange={(e) => setForm({ ...form, capacity: Number(e.target.value) })} />
            </div>
            <div>
              <label className={label}>Seat layout</label>
              <select
                className={selectCls}
                value={form.layoutType}
                onChange={(e) => setForm({ ...form, layoutType: e.target.value as SeatLayoutType })}
              >
                {SEAT_LAYOUT_TYPES.map((l) => (
                  <option key={l.value} value={l.value}>{l.label}</option>
                ))}
              </select>
            </div>
            <div className="sm:col-span-2">
              <label className={label}>Amenities (comma-separated)</label>
              <Input value={amenitiesText} onChange={(e) => setAmenitiesText(e.target.value)} placeholder={COMMON_AMENITIES.join(", ")} />
              <div className="mt-2 flex flex-wrap gap-1">
                {COMMON_AMENITIES.map((a) => (
                  <button
                    key={a}
                    type="button"
                    className="rounded bg-white/10 px-2 py-0.5 text-[10px] text-text-secondary hover:bg-white/15"
                    onClick={() => setAmenitiesText((t) => (t ? `${t}, ${a}` : a))}
                  >
                    + {a}
                  </button>
                ))}
              </div>
            </div>
          </div>

          <div className="mt-4 flex flex-wrap items-center gap-3">
            <Button size="sm" variant="outline" onClick={generateLayout}>
              <Wand2 className="h-3.5 w-3.5" /> Generate layout
            </Button>
            <label className="flex items-center gap-2 text-sm text-text-secondary">
              <input type="checkbox" checked={!!form.visible} onChange={(e) => setForm({ ...form, visible: e.target.checked })} />
              Visible to guests
            </label>
          </div>

          {(form.seats?.length ?? 0) > 0 && (
            <SeatLayoutEditor
              seats={form.seats ?? []}
              layoutType={form.layoutType ?? "TWO_BY_TWO"}
              onChange={(seats) => setForm({ ...form, seats })}
            />
          )}

          {editing && (
            <div className="mt-6 border-t border-white/10 pt-4">
              <ImageManager
                title="Bus photos"
                images={editing.images ?? []}
                onUpload={async (file) => {
                  await uploadBusImage(operatorId, editing.id, file);
                  await refetch();
                  const updated = (await listFleet(operatorId)).data?.find((x) => x.id === editing.id);
                  if (updated) setEditing(updated);
                }}
                onDelete={async (imageId) => {
                  await deleteBusImage(operatorId, editing.id, imageId);
                  await refetch();
                  const updated = (await listFleet(operatorId)).data?.find((x) => x.id === editing.id);
                  if (updated) setEditing(updated);
                  toast.success("Photo removed");
                }}
              />
            </div>
          )}

          <div className="mt-4 flex gap-2">
            <Button onClick={onSave} disabled={saving}>
              {saving ? "Saving…" : editing ? "Update bus" : "Add bus"}
            </Button>
            <Button variant="ghost" onClick={resetForm}>Cancel</Button>
          </div>
        </div>
      )}

      {isLoading ? (
        <p className="mt-4 text-sm text-text-secondary">Loading fleet…</p>
      ) : buses.length === 0 ? (
        <div className="mt-6 rounded-xl border border-dashed border-white/15 p-8 text-center">
          <BusIcon className="mx-auto h-8 w-8 text-text-muted" />
          <p className="mt-2 text-sm text-text-secondary">No buses yet. Add your first coach to schedule trips.</p>
        </div>
      ) : (
        <div className="mt-4 space-y-3">
          {buses.map((b) => (
            <div key={b.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-white/10 bg-white/5 p-4">
              <div>
                <p className="font-medium text-text-primary">
                  {b.name}{" "}
                  <span className="text-xs font-normal text-text-secondary">({b.registrationNumber})</span>
                </p>
                <p className="mt-1 text-xs text-text-secondary">
                  {labelize(b.busType)} · {b.capacity} seats · {labelize(b.layoutType)}
                  {!b.visible && " · Hidden"}
                  {b.status !== "ACTIVE" && ` · ${labelize(b.status)}`}
                </p>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => startEdit(b)}>
                  <Pencil className="h-3.5 w-3.5" />
                </Button>
                <Button size="sm" variant="ghost" onClick={() => onDelete(b)}>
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
