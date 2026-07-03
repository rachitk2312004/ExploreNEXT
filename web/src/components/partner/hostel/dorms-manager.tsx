"use client";

import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import {
  blockDormDates,
  createBed,
  createDorm,
  deleteBed,
  deleteDorm,
  getDormAvailability,
  listBeds,
  listDorms,
  reopenDormDates,
  setBedStatus,
  setDormVisibility,
  updateBed,
  updateDorm,
  type BedCalendar,
  type BedStatus,
  type BedUpsertPayload,
  type DormUpsertPayload,
  type GenderPolicy,
  type HostelBed,
  type HostelDorm,
} from "@/lib/api/hostels";
import type { AmenityCatalogItem } from "@/lib/api/hotels";
import { BedDouble, CalendarRange, Eye, EyeOff, Pencil, Plus, Trash2 } from "lucide-react";

const GENDERS: { value: GenderPolicy; label: string }[] = [
  { value: "MIXED", label: "Mixed" },
  { value: "MALE", label: "Male only" },
  { value: "FEMALE", label: "Female only" },
];

const BED_STATUSES: BedStatus[] = ["AVAILABLE", "RESERVED", "OCCUPIED", "MAINTENANCE"];

const BED_STATUS_STYLES: Record<BedStatus, string> = {
  AVAILABLE: "bg-emerald-500/15 text-emerald-300",
  RESERVED: "bg-amber-500/15 text-amber-300",
  OCCUPIED: "bg-cyan-500/15 text-cyan-300",
  MAINTENANCE: "bg-red-500/15 text-red-300",
};

const EMPTY: DormUpsertPayload = {
  name: "",
  description: "",
  genderPolicy: "MIXED",
  capacity: 4,
  pricePerBed: 0,
  discountPercent: 0,
  currency: "INR",
  minStayNights: 1,
  autoGenerateBeds: true,
  visible: true,
  amenities: [],
};

function isoDate(offset = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offset);
  return d.toISOString().slice(0, 10);
}

function DormForm({
  hostelId,
  amenities,
  initial,
  dormId,
  onDone,
  onCancel,
}: {
  hostelId: string;
  amenities: AmenityCatalogItem[];
  initial: DormUpsertPayload;
  dormId?: string;
  onDone: () => void;
  onCancel: () => void;
}) {
  const [f, setF] = useState<DormUpsertPayload>(initial);
  const [saving, setSaving] = useState(false);
  const set = <K extends keyof DormUpsertPayload>(k: K, v: DormUpsertPayload[K]) => setF((p) => ({ ...p, [k]: v }));
  const num = (v: string) => (v === "" ? undefined : Number(v));

  const toggleAmenity = (key: string) => {
    const cur = f.amenities ?? [];
    set("amenities", cur.includes(key) ? cur.filter((a) => a !== key) : [...cur, key]);
  };

  const submit = async () => {
    if (!f.name.trim()) {
      toast.error("Dorm name is required");
      return;
    }
    if (!f.pricePerBed || f.pricePerBed <= 0) {
      toast.error("Price per bed must be greater than 0");
      return;
    }
    setSaving(true);
    try {
      if (dormId) {
        await updateDorm(dormId, f);
        toast.success("Dorm updated");
      } else {
        await createDorm(hostelId, f);
        toast.success("Dorm created");
      }
      onDone();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save dorm"));
    } finally {
      setSaving(false);
    }
  };

  const field = (label: string, node: React.ReactNode) => (
    <div>
      <label className="mb-1 block text-xs text-text-secondary">{label}</label>
      {node}
    </div>
  );

  return (
    <div className="rounded-xl border border-white/10 bg-background/40 p-4">
      <div className="grid gap-3 sm:grid-cols-2">
        {field("Dorm name *", <Input value={f.name} onChange={(e) => set("name", e.target.value)} placeholder="6-Bed Mixed Dorm" />)}
        {field(
          "Gender policy",
          <select
            className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
            value={f.genderPolicy}
            onChange={(e) => set("genderPolicy", e.target.value as GenderPolicy)}
          >
            {GENDERS.map((g) => (
              <option key={g.value} value={g.value}>
                {g.label}
              </option>
            ))}
          </select>
        )}
        <div className="sm:col-span-2">
          {field(
            "Description",
            <textarea
              className="min-h-[60px] w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary"
              value={f.description ?? ""}
              onChange={(e) => set("description", e.target.value)}
            />
          )}
        </div>
        {field("Capacity (beds) *", <Input type="number" min={1} value={f.capacity} onChange={(e) => set("capacity", Number(e.target.value))} />)}
        {field("Price per bed *", <Input type="number" value={f.pricePerBed} onChange={(e) => set("pricePerBed", Number(e.target.value))} />)}
        {field("Weekend price", <Input type="number" value={f.weekendPrice ?? ""} onChange={(e) => set("weekendPrice", num(e.target.value))} />)}
        {field("Seasonal price", <Input type="number" value={f.seasonalPrice ?? ""} onChange={(e) => set("seasonalPrice", num(e.target.value))} />)}
        {field("Discount %", <Input type="number" value={f.discountPercent ?? 0} onChange={(e) => set("discountPercent", num(e.target.value))} />)}
        {field("Currency", <Input value={f.currency ?? "INR"} onChange={(e) => set("currency", e.target.value)} />)}
        {field("Min stay (nights)", <Input type="number" value={f.minStayNights ?? 1} onChange={(e) => set("minStayNights", num(e.target.value))} />)}
        {field("Max stay (nights)", <Input type="number" value={f.maxStayNights ?? ""} onChange={(e) => set("maxStayNights", num(e.target.value))} />)}
        {!dormId && (
          <label className="flex items-center gap-2 pt-6 text-xs text-text-secondary">
            <input type="checkbox" checked={f.autoGenerateBeds !== false} onChange={(e) => set("autoGenerateBeds", e.target.checked)} />
            Auto-generate beds up to capacity
          </label>
        )}
        <label className="flex items-center gap-2 pt-6 text-xs text-text-secondary">
          <input type="checkbox" checked={f.visible !== false} onChange={(e) => set("visible", e.target.checked)} />
          Visible to guests
        </label>
      </div>

      <div className="mt-4">
        <p className="mb-2 text-xs text-text-secondary">Dorm amenities</p>
        <div className="flex flex-wrap gap-2">
          {amenities.map((a) => {
            const active = (f.amenities ?? []).includes(a.key);
            return (
              <button
                key={a.key}
                type="button"
                onClick={() => toggleAmenity(a.key)}
                className={`rounded-full px-3 py-1.5 text-xs font-medium transition ${
                  active ? "bg-primary text-white" : "border border-white/10 bg-white/5 text-text-secondary hover:bg-white/10"
                }`}
              >
                {a.label}
              </button>
            );
          })}
        </div>
      </div>

      <div className="mt-4 flex gap-2">
        <Button size="sm" onClick={submit} disabled={saving}>
          {saving ? "Saving…" : dormId ? "Update dorm" : "Create dorm"}
        </Button>
        <Button size="sm" variant="ghost" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </div>
  );
}

function BedsPanel({ dorm }: { dorm: HostelDorm }) {
  const [beds, setBeds] = useState<HostelBed[]>([]);
  const [loading, setLoading] = useState(false);
  const [label, setLabel] = useState("");
  const [price, setPrice] = useState("");

  const load = async () => {
    setLoading(true);
    try {
      const res = await listBeds(dorm.id);
      setBeds(res.data);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not load beds"));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [dorm.id]);

  const add = async () => {
    if (!label.trim()) {
      toast.error("Bed label is required");
      return;
    }
    try {
      const payload: BedUpsertPayload = { label: label.trim(), price: price ? Number(price) : undefined };
      await createBed(dorm.id, payload);
      toast.success("Bed added");
      setLabel("");
      setPrice("");
      await load();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not add bed"));
    }
  };

  const changeStatus = async (bed: HostelBed, status: BedStatus) => {
    try {
      await setBedStatus(bed.id, status);
      await load();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not update bed"));
    }
  };

  const editPrice = async (bed: HostelBed) => {
    const next = prompt(`Price for ${bed.label} (blank = use dorm price)`, bed.price != null ? String(bed.price) : "");
    if (next === null) return;
    try {
      await updateBed(bed.id, { label: bed.label, status: bed.status, price: next.trim() ? Number(next) : undefined });
      toast.success("Bed updated");
      await load();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not update bed"));
    }
  };

  const remove = async (bed: HostelBed) => {
    if (!confirm(`Delete bed "${bed.label}"?`)) return;
    try {
      await deleteBed(bed.id);
      toast.success("Bed deleted");
      await load();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not delete bed"));
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end gap-2">
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Bed label</label>
          <Input value={label} onChange={(e) => setLabel(e.target.value)} placeholder="Bed 7" className="w-32" />
        </div>
        <div>
          <label className="mb-1 block text-xs text-text-secondary">Price override</label>
          <Input type="number" value={price} onChange={(e) => setPrice(e.target.value)} placeholder="optional" className="w-32" />
        </div>
        <Button size="sm" onClick={add}>
          <Plus className="h-4 w-4" /> Add bed
        </Button>
      </div>

      {loading ? (
        <p className="text-sm text-text-secondary">Loading beds…</p>
      ) : beds.length === 0 ? (
        <p className="text-sm text-text-secondary">No beds yet.</p>
      ) : (
        <div className="grid gap-2 sm:grid-cols-2">
          {beds.map((b) => (
            <div key={b.id} className="flex items-center justify-between rounded-lg border border-white/10 bg-white/5 px-3 py-2">
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-sm font-medium text-text-primary">{b.label}</span>
                  <span className={`rounded-full px-2 py-0.5 text-[10px] font-medium ${BED_STATUS_STYLES[b.status]}`}>
                    {b.status}
                  </span>
                </div>
                <p className="text-[11px] text-text-muted">{formatInr(Number(b.price ?? dorm.pricePerBed))}/night</p>
              </div>
              <div className="flex items-center gap-1">
                <select
                  className="h-8 rounded-lg border border-white/10 bg-white/5 px-2 text-xs text-text-primary"
                  value={b.status}
                  onChange={(e) => changeStatus(b, e.target.value as BedStatus)}
                >
                  {BED_STATUSES.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
                <Button size="sm" variant="ghost" title="Edit price" onClick={() => editPrice(b)}>
                  <Pencil className="h-3.5 w-3.5" />
                </Button>
                <Button size="sm" variant="ghost" title="Delete" onClick={() => remove(b)}>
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

function DormCalendar({ dormId }: { dormId: string }) {
  const [from, setFrom] = useState(isoDate(0));
  const [to, setTo] = useState(isoDate(30));
  const [data, setData] = useState<BedCalendar | null>(null);
  const [loading, setLoading] = useState(false);
  const [blockFrom, setBlockFrom] = useState(isoDate(0));
  const [blockTo, setBlockTo] = useState(isoDate(0));
  const [reason, setReason] = useState("");
  const [maintenance, setMaintenance] = useState(false);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const res = await getDormAvailability(dormId, from, to);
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
  }, [dormId]);

  const doBlock = async () => {
    setBusy(true);
    try {
      await blockDormDates(dormId, { from: blockFrom, to: blockTo, reason: reason || undefined, maintenance });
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
      await reopenDormDates(dormId, { from: blockFrom, to: blockTo });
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
            const tone =
              d.maintenanceBeds > 0 && d.availableBeds <= 0
                ? "border-amber-500/40 bg-amber-500/10"
                : d.availableBeds <= 0
                ? "border-red-500/30 bg-red-500/5"
                : "border-emerald-500/30 bg-emerald-500/5";
            return (
              <div key={d.date} className={`rounded-lg border p-2 text-center ${tone} ${d.past ? "opacity-40" : ""}`}>
                <div className="text-[11px] text-text-secondary">{d.date.slice(5)}</div>
                <div className="text-sm font-semibold text-text-primary">{d.availableBeds}</div>
                <div className="text-[10px] text-text-muted">{formatInr(Number(d.price))}</div>
                {d.maintenanceBeds > 0 && <div className="text-[9px] uppercase text-amber-300">maint {d.maintenanceBeds}</div>}
              </div>
            );
          })}
        </div>
      )}

      <div className="rounded-xl border border-white/10 bg-white/5 p-4">
        <h4 className="text-sm font-semibold text-text-primary">Block / reopen (maintenance or cleaning)</h4>
        <div className="mt-3 flex flex-wrap items-end gap-3">
          <div>
            <label className="mb-1 block text-xs text-text-secondary">From</label>
            <Input type="date" value={blockFrom} onChange={(e) => setBlockFrom(e.target.value)} className="w-40" />
          </div>
          <div>
            <label className="mb-1 block text-xs text-text-secondary">To</label>
            <Input type="date" value={blockTo} onChange={(e) => setBlockTo(e.target.value)} className="w-40" />
          </div>
          <div className="min-w-[160px] flex-1">
            <label className="mb-1 block text-xs text-text-secondary">Reason</label>
            <Input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Cleaning / maintenance" />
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

export function DormsManager({
  hostelId,
  amenities,
}: {
  hostelId: string;
  amenities: AmenityCatalogItem[];
}) {
  const { data, isLoading, refetch } = useQuery({
    queryKey: ["hostel-dorms", hostelId],
    queryFn: () => listDorms(hostelId),
  });
  const dorms = data?.data ?? [];
  const [creating, setCreating] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [panel, setPanel] = useState<{ dormId: string; tab: "beds" | "calendar" } | null>(null);

  const toPayload = (d: HostelDorm): DormUpsertPayload => ({
    name: d.name,
    description: d.description ?? "",
    genderPolicy: d.genderPolicy,
    capacity: d.capacity,
    pricePerBed: d.pricePerBed,
    weekendPrice: d.weekendPrice,
    seasonalPrice: d.seasonalPrice,
    discountPercent: d.discountPercent,
    currency: d.currency,
    minStayNights: d.minStayNights,
    maxStayNights: d.maxStayNights,
    amenities: d.amenities ?? [],
    visible: d.visible,
  });

  const act = async (fn: () => Promise<unknown>, msg: string) => {
    try {
      await fn();
      toast.success(msg);
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Action failed"));
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="font-semibold text-text-primary">Dormitories</h3>
        {!creating && (
          <Button size="sm" onClick={() => { setCreating(true); setEditingId(null); }}>
            <Plus className="h-4 w-4" /> Add dorm
          </Button>
        )}
      </div>

      {creating && (
        <DormForm
          hostelId={hostelId}
          amenities={amenities}
          initial={EMPTY}
          onCancel={() => setCreating(false)}
          onDone={() => { setCreating(false); refetch(); }}
        />
      )}

      {isLoading ? (
        <p className="text-sm text-text-secondary">Loading dorms…</p>
      ) : dorms.length === 0 && !creating ? (
        <p className="text-sm text-text-secondary">No dorms yet. Add one to start accepting bed bookings.</p>
      ) : (
        <div className="space-y-3">
          {dorms.map((d) => (
            <div key={d.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
              {editingId === d.id ? (
                <DormForm
                  hostelId={hostelId}
                  amenities={amenities}
                  initial={toPayload(d)}
                  dormId={d.id}
                  onCancel={() => setEditingId(null)}
                  onDone={() => { setEditingId(null); refetch(); }}
                />
              ) : (
                <>
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <h4 className="font-semibold text-text-primary">{d.name}</h4>
                        <span className="rounded bg-white/10 px-2 py-0.5 text-[10px] text-text-secondary">{d.genderPolicy}</span>
                        {!d.visible && <span className="rounded bg-amber-500/15 px-2 py-0.5 text-[10px] text-amber-300">Hidden</span>}
                      </div>
                      <p className="mt-1 text-xs text-text-secondary">
                        {d.bedCount} bed(s) · capacity {d.capacity} · {formatInr(Number(d.pricePerBed))}/bed/night
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-1">
                      <Button size="sm" variant="ghost" title="Edit" onClick={() => { setEditingId(d.id); setCreating(false); }}>
                        <Pencil className="h-4 w-4" />
                      </Button>
                      <Button size="sm" variant="ghost" title="Beds"
                        onClick={() => setPanel(panel?.dormId === d.id && panel.tab === "beds" ? null : { dormId: d.id, tab: "beds" })}>
                        <BedDouble className="h-4 w-4" />
                      </Button>
                      <Button size="sm" variant="ghost" title="Calendar"
                        onClick={() => setPanel(panel?.dormId === d.id && panel.tab === "calendar" ? null : { dormId: d.id, tab: "calendar" })}>
                        <CalendarRange className="h-4 w-4" />
                      </Button>
                      <Button size="sm" variant="ghost" title={d.visible ? "Hide" : "Show"}
                        onClick={() => act(() => setDormVisibility(d.id, !d.visible), "Visibility updated")}>
                        {d.visible ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                      </Button>
                      <Button size="sm" variant="ghost" title="Delete"
                        onClick={() => { if (confirm(`Delete dorm "${d.name}" and its beds?`)) act(() => deleteDorm(d.id), "Dorm deleted"); }}>
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </div>
                  </div>

                  {panel?.dormId === d.id && (
                    <div className="mt-4 border-t border-white/10 pt-4">
                      {panel.tab === "beds" ? <BedsPanel dorm={d} /> : <DormCalendar dormId={d.id} />}
                    </div>
                  )}
                </>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
