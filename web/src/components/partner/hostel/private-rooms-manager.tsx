"use client";

import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import {
  createPrivateRoom,
  deletePrivateRoom,
  deletePrivateRoomImage,
  getPrivateRoomAvailability,
  listPrivateRoomImages,
  listPrivateRooms,
  setPrivateRoomThumbnail,
  setPrivateRoomVisibility,
  updatePrivateRoom,
  uploadPrivateRoomImage,
  type HostelPrivateRoom,
  type HostelRoomType,
  type PrivateRoomUpsertPayload,
} from "@/lib/api/hostels";
import type { AmenityCatalogItem, PropertyImage, RoomAvailability } from "@/lib/api/hotels";
import { CalendarRange, Eye, EyeOff, ImageIcon, Pencil, Plus, Trash2 } from "lucide-react";

const ROOM_TYPES: { value: HostelRoomType; label: string }[] = [
  { value: "SINGLE", label: "Single" },
  { value: "DOUBLE", label: "Double" },
  { value: "FAMILY", label: "Family" },
];

const EMPTY: PrivateRoomUpsertPayload = {
  name: "",
  description: "",
  roomType: "DOUBLE",
  maxGuests: 2,
  basePrice: 0,
  discountPercent: 0,
  currency: "INR",
  quantity: 1,
  minStayNights: 1,
  visible: true,
  amenities: [],
};

function isoDate(offset = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offset);
  return d.toISOString().slice(0, 10);
}

function RoomImages({ roomId }: { roomId: string }) {
  const [images, setImages] = useState<PropertyImage[]>([]);
  const load = async () => {
    try {
      const res = await listPrivateRoomImages(roomId);
      setImages(res.data);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not load images"));
    }
  };
  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [roomId]);

  return (
    <ImageManager
      title="Room photos"
      images={images}
      onUpload={async (file) => {
        await uploadPrivateRoomImage(roomId, file);
        await load();
      }}
      onDelete={async (imageId) => {
        await deletePrivateRoomImage(roomId, imageId);
        await load();
      }}
      onSetThumbnail={async (imageId) => {
        await setPrivateRoomThumbnail(roomId, imageId);
        await load();
      }}
    />
  );
}

function RoomCalendar({ roomId }: { roomId: string }) {
  const [from, setFrom] = useState(isoDate(0));
  const [to, setTo] = useState(isoDate(30));
  const [data, setData] = useState<RoomAvailability | null>(null);
  const [loading, setLoading] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const res = await getPrivateRoomAvailability(roomId, from, to);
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

  return (
    <div className="space-y-4">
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
            const tone = d.availableUnits <= 0 ? "border-red-500/30 bg-red-500/5" : "border-emerald-500/30 bg-emerald-500/5";
            return (
              <div key={d.date} className={`rounded-lg border p-2 text-center ${tone} ${d.past ? "opacity-40" : ""}`}>
                <div className="text-[11px] text-text-secondary">{d.date.slice(5)}</div>
                <div className="text-sm font-semibold text-text-primary">{d.availableUnits}</div>
                <div className="text-[10px] text-text-muted">{formatInr(Number(d.price))}</div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

function RoomForm({
  hostelId,
  amenities,
  initial,
  roomId,
  onDone,
  onCancel,
}: {
  hostelId: string;
  amenities: AmenityCatalogItem[];
  initial: PrivateRoomUpsertPayload;
  roomId?: string;
  onDone: () => void;
  onCancel: () => void;
}) {
  const [f, setF] = useState<PrivateRoomUpsertPayload>(initial);
  const [saving, setSaving] = useState(false);
  const set = <K extends keyof PrivateRoomUpsertPayload>(k: K, v: PrivateRoomUpsertPayload[K]) =>
    setF((p) => ({ ...p, [k]: v }));
  const num = (v: string) => (v === "" ? undefined : Number(v));

  const toggleAmenity = (key: string) => {
    const cur = f.amenities ?? [];
    set("amenities", cur.includes(key) ? cur.filter((a) => a !== key) : [...cur, key]);
  };

  const submit = async () => {
    if (!f.name.trim()) {
      toast.error("Room name is required");
      return;
    }
    if (!f.basePrice || f.basePrice <= 0) {
      toast.error("Base price must be greater than 0");
      return;
    }
    setSaving(true);
    try {
      if (roomId) {
        await updatePrivateRoom(roomId, f);
        toast.success("Room updated");
      } else {
        await createPrivateRoom(hostelId, f);
        toast.success("Room created");
      }
      onDone();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save room"));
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
        {field("Room name *", <Input value={f.name} onChange={(e) => set("name", e.target.value)} placeholder="Private Double" />)}
        {field(
          "Room type",
          <select
            className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
            value={f.roomType}
            onChange={(e) => set("roomType", e.target.value as HostelRoomType)}
          >
            {ROOM_TYPES.map((t) => (
              <option key={t.value} value={t.value}>
                {t.label}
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
        {field("Max guests", <Input type="number" min={1} value={f.maxGuests} onChange={(e) => set("maxGuests", Number(e.target.value))} />)}
        {field("Base price *", <Input type="number" value={f.basePrice} onChange={(e) => set("basePrice", Number(e.target.value))} />)}
        {field("Weekend price", <Input type="number" value={f.weekendPrice ?? ""} onChange={(e) => set("weekendPrice", num(e.target.value))} />)}
        {field("Seasonal price", <Input type="number" value={f.seasonalPrice ?? ""} onChange={(e) => set("seasonalPrice", num(e.target.value))} />)}
        {field("Discount %", <Input type="number" value={f.discountPercent ?? 0} onChange={(e) => set("discountPercent", num(e.target.value))} />)}
        {field("Quantity", <Input type="number" min={1} value={f.quantity} onChange={(e) => set("quantity", Number(e.target.value))} />)}
        {field("Currency", <Input value={f.currency ?? "INR"} onChange={(e) => set("currency", e.target.value)} />)}
        {field("Min stay (nights)", <Input type="number" value={f.minStayNights ?? 1} onChange={(e) => set("minStayNights", num(e.target.value))} />)}
        {field("Max stay (nights)", <Input type="number" value={f.maxStayNights ?? ""} onChange={(e) => set("maxStayNights", num(e.target.value))} />)}
        <label className="flex items-center gap-2 pt-6 text-xs text-text-secondary">
          <input type="checkbox" checked={f.visible !== false} onChange={(e) => set("visible", e.target.checked)} />
          Visible to guests
        </label>
      </div>

      <div className="mt-4">
        <p className="mb-2 text-xs text-text-secondary">Room amenities</p>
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
          {saving ? "Saving…" : roomId ? "Update room" : "Create room"}
        </Button>
        <Button size="sm" variant="ghost" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </div>
  );
}

export function PrivateRoomsManager({
  hostelId,
  amenities,
}: {
  hostelId: string;
  amenities: AmenityCatalogItem[];
}) {
  const { data, isLoading, refetch } = useQuery({
    queryKey: ["hostel-private-rooms", hostelId],
    queryFn: () => listPrivateRooms(hostelId),
  });
  const rooms = data?.data ?? [];
  const [creating, setCreating] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [panel, setPanel] = useState<{ roomId: string; tab: "images" | "calendar" } | null>(null);

  const toPayload = (r: HostelPrivateRoom): PrivateRoomUpsertPayload => ({
    name: r.name,
    description: r.description ?? "",
    roomType: r.roomType,
    maxGuests: r.maxGuests,
    basePrice: r.basePrice,
    weekendPrice: r.weekendPrice,
    seasonalPrice: r.seasonalPrice,
    discountPercent: r.discountPercent,
    currency: r.currency,
    quantity: r.quantity,
    minStayNights: r.minStayNights,
    maxStayNights: r.maxStayNights,
    amenities: r.amenities ?? [],
    visible: r.visible,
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
        <h3 className="font-semibold text-text-primary">Private rooms</h3>
        {!creating && (
          <Button size="sm" onClick={() => { setCreating(true); setEditingId(null); }}>
            <Plus className="h-4 w-4" /> Add room
          </Button>
        )}
      </div>

      {creating && (
        <RoomForm
          hostelId={hostelId}
          amenities={amenities}
          initial={EMPTY}
          onCancel={() => setCreating(false)}
          onDone={() => { setCreating(false); refetch(); }}
        />
      )}

      {isLoading ? (
        <p className="text-sm text-text-secondary">Loading rooms…</p>
      ) : rooms.length === 0 && !creating ? (
        <p className="text-sm text-text-secondary">No private rooms yet.</p>
      ) : (
        <div className="space-y-3">
          {rooms.map((r) => (
            <div key={r.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
              {editingId === r.id ? (
                <RoomForm
                  hostelId={hostelId}
                  amenities={amenities}
                  initial={toPayload(r)}
                  roomId={r.id}
                  onCancel={() => setEditingId(null)}
                  onDone={() => { setEditingId(null); refetch(); }}
                />
              ) : (
                <>
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <h4 className="font-semibold text-text-primary">{r.name}</h4>
                        <span className="rounded bg-white/10 px-2 py-0.5 text-[10px] text-text-secondary">{r.roomType}</span>
                        {!r.visible && <span className="rounded bg-amber-500/15 px-2 py-0.5 text-[10px] text-amber-300">Hidden</span>}
                      </div>
                      <p className="mt-1 text-xs text-text-secondary">
                        Sleeps {r.maxGuests} · {r.quantity} unit(s) · {formatInr(Number(r.basePrice))}/night
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-1">
                      <Button size="sm" variant="ghost" title="Edit" onClick={() => { setEditingId(r.id); setCreating(false); }}>
                        <Pencil className="h-4 w-4" />
                      </Button>
                      <Button size="sm" variant="ghost" title="Photos"
                        onClick={() => setPanel(panel?.roomId === r.id && panel.tab === "images" ? null : { roomId: r.id, tab: "images" })}>
                        <ImageIcon className="h-4 w-4" />
                      </Button>
                      <Button size="sm" variant="ghost" title="Calendar"
                        onClick={() => setPanel(panel?.roomId === r.id && panel.tab === "calendar" ? null : { roomId: r.id, tab: "calendar" })}>
                        <CalendarRange className="h-4 w-4" />
                      </Button>
                      <Button size="sm" variant="ghost" title={r.visible ? "Hide" : "Show"}
                        onClick={() => act(() => setPrivateRoomVisibility(r.id, !r.visible), "Visibility updated")}>
                        {r.visible ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                      </Button>
                      <Button size="sm" variant="ghost" title="Delete"
                        onClick={() => { if (confirm(`Delete room "${r.name}"?`)) act(() => deletePrivateRoom(r.id), "Room deleted"); }}>
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </div>
                  </div>

                  {panel?.roomId === r.id && (
                    <div className="mt-4 border-t border-white/10 pt-4">
                      {panel.tab === "images" ? <RoomImages roomId={r.id} /> : <RoomCalendar roomId={r.id} />}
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
