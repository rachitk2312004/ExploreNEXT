"use client";

import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { ImageManager } from "@/components/partner/hotel/image-manager";
import { AvailabilityManager } from "@/components/partner/hotel/availability-manager";
import {
  archiveRoom,
  createRoom,
  deleteRoom,
  duplicateRoom,
  listRoomImages,
  listRooms,
  restoreRoom,
  setRoomVisibility,
  updateRoom,
  uploadRoomImage,
  deleteRoomImage,
  type AmenityCatalogItem,
  type HotelRoom,
  type PropertyImage,
  type RoomUpsertPayload,
} from "@/lib/api/hotels";
import {
  CalendarRange,
  Copy,
  Eye,
  EyeOff,
  ImageIcon,
  Pencil,
  Plus,
  RotateCcw,
  Trash2,
} from "lucide-react";

const EMPTY: RoomUpsertPayload = {
  name: "",
  category: "",
  description: "",
  adults: 2,
  children: 0,
  maxGuests: 2,
  beds: 1,
  bathrooms: 1,
  smokingAllowed: false,
  currency: "INR",
  basePrice: 0,
  discountPercent: 0,
  quantity: 1,
  minStayNights: 1,
  visible: true,
  amenities: [],
};

function RoomImages({ roomId }: { roomId: string }) {
  const [images, setImages] = useState<PropertyImage[]>([]);
  const load = async () => {
    try {
      const res = await listRoomImages(roomId);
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
        await uploadRoomImage(roomId, file);
        await load();
      }}
      onDelete={async (imageId) => {
        await deleteRoomImage(roomId, imageId);
        await load();
      }}
    />
  );
}

function RoomForm({
  hotelId,
  amenities,
  initial,
  roomId,
  onDone,
  onCancel,
}: {
  hotelId: string;
  amenities: AmenityCatalogItem[];
  initial: RoomUpsertPayload;
  roomId?: string;
  onDone: () => void;
  onCancel: () => void;
}) {
  const [f, setF] = useState<RoomUpsertPayload>(initial);
  const [saving, setSaving] = useState(false);
  const set = <K extends keyof RoomUpsertPayload>(k: K, v: RoomUpsertPayload[K]) =>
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
        await updateRoom(roomId, f);
        toast.success("Room updated");
      } else {
        await createRoom(hotelId, f);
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
        {field("Room name *", <Input value={f.name} onChange={(e) => set("name", e.target.value)} />)}
        {field("Category", <Input value={f.category ?? ""} onChange={(e) => set("category", e.target.value)} placeholder="Deluxe, Suite…" />)}
        <div className="sm:col-span-2">
          {field(
            "Description",
            <textarea
              className="min-h-[70px] w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary"
              value={f.description ?? ""}
              onChange={(e) => set("description", e.target.value)}
            />
          )}
        </div>
        {field("Adults", <Input type="number" value={f.adults} onChange={(e) => set("adults", Number(e.target.value))} />)}
        {field("Children", <Input type="number" value={f.children} onChange={(e) => set("children", Number(e.target.value))} />)}
        {field("Max guests", <Input type="number" value={f.maxGuests} onChange={(e) => set("maxGuests", Number(e.target.value))} />)}
        {field("Beds", <Input type="number" value={f.beds} onChange={(e) => set("beds", Number(e.target.value))} />)}
        {field("Bathrooms", <Input type="number" value={f.bathrooms} onChange={(e) => set("bathrooms", Number(e.target.value))} />)}
        {field("Area (sqft)", <Input type="number" value={f.areaSqft ?? ""} onChange={(e) => set("areaSqft", num(e.target.value))} />)}
        {field("Base price *", <Input type="number" value={f.basePrice} onChange={(e) => set("basePrice", Number(e.target.value))} />)}
        {field("Weekend price", <Input type="number" value={f.weekendPrice ?? ""} onChange={(e) => set("weekendPrice", num(e.target.value))} />)}
        {field("Seasonal price", <Input type="number" value={f.seasonalPrice ?? ""} onChange={(e) => set("seasonalPrice", num(e.target.value))} />)}
        {field("Extra bed price", <Input type="number" value={f.extraBedPrice ?? ""} onChange={(e) => set("extraBedPrice", num(e.target.value))} />)}
        {field("Extra guest price", <Input type="number" value={f.extraGuestPrice ?? ""} onChange={(e) => set("extraGuestPrice", num(e.target.value))} />)}
        {field("Security deposit", <Input type="number" value={f.securityDeposit ?? ""} onChange={(e) => set("securityDeposit", num(e.target.value))} />)}
        {field("Discount %", <Input type="number" value={f.discountPercent ?? 0} onChange={(e) => set("discountPercent", num(e.target.value))} />)}
        {field("Quantity", <Input type="number" value={f.quantity} onChange={(e) => set("quantity", Number(e.target.value))} />)}
        {field("Min stay (nights)", <Input type="number" value={f.minStayNights} onChange={(e) => set("minStayNights", Number(e.target.value))} />)}
        {field("Max stay (nights)", <Input type="number" value={f.maxStayNights ?? ""} onChange={(e) => set("maxStayNights", num(e.target.value))} />)}
        {field("Currency", <Input value={f.currency ?? "INR"} onChange={(e) => set("currency", e.target.value)} />)}
        <label className="flex items-center gap-2 pt-6 text-xs text-text-secondary">
          <input type="checkbox" checked={!!f.smokingAllowed} onChange={(e) => set("smokingAllowed", e.target.checked)} />
          Smoking allowed
        </label>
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

export function RoomsManager({ hotelId, amenities }: { hotelId: string; amenities: AmenityCatalogItem[] }) {
  const { data, isLoading, refetch } = useQuery({
    queryKey: ["hotel-rooms", hotelId],
    queryFn: () => listRooms(hotelId),
  });
  const rooms = data?.data ?? [];
  const [creating, setCreating] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [panel, setPanel] = useState<{ roomId: string; tab: "images" | "calendar" } | null>(null);

  const toPayload = (r: HotelRoom): RoomUpsertPayload => ({
    name: r.name,
    category: r.category ?? "",
    description: r.description ?? "",
    adults: r.adults,
    children: r.children,
    maxGuests: r.maxGuests,
    beds: r.beds,
    bathrooms: r.bathrooms,
    areaSqft: r.areaSqft,
    smokingAllowed: r.smokingAllowed,
    currency: r.currency,
    basePrice: r.basePrice,
    weekendPrice: r.weekendPrice,
    seasonalPrice: r.seasonalPrice,
    extraBedPrice: r.extraBedPrice,
    extraGuestPrice: r.extraGuestPrice,
    securityDeposit: r.securityDeposit,
    discountPercent: r.discountPercent,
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
        <h3 className="font-semibold text-text-primary">Room types</h3>
        {!creating && (
          <Button size="sm" onClick={() => { setCreating(true); setEditingId(null); }}>
            <Plus className="h-4 w-4" /> Add room
          </Button>
        )}
      </div>

      {creating && (
        <RoomForm
          hotelId={hotelId}
          amenities={amenities}
          initial={EMPTY}
          onCancel={() => setCreating(false)}
          onDone={() => { setCreating(false); refetch(); }}
        />
      )}

      {isLoading ? (
        <p className="text-sm text-text-secondary">Loading rooms…</p>
      ) : rooms.length === 0 && !creating ? (
        <p className="text-sm text-text-secondary">No room types yet. Add one to start accepting bookings.</p>
      ) : (
        <div className="space-y-3">
          {rooms.map((r) => (
            <div key={r.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
              {editingId === r.id ? (
                <RoomForm
                  hotelId={hotelId}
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
                        {!r.active && <span className="rounded bg-white/10 px-2 py-0.5 text-[10px] text-text-secondary">Archived</span>}
                        {!r.visible && <span className="rounded bg-amber-500/15 px-2 py-0.5 text-[10px] text-amber-300">Hidden</span>}
                      </div>
                      <p className="mt-1 text-xs text-text-secondary">
                        {r.category ? `${r.category} · ` : ""}Sleeps {r.maxGuests} · {r.quantity} unit(s) ·{" "}
                        {formatInr(Number(r.basePrice))}/night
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
                      <Button size="sm" variant="ghost" title="Duplicate" onClick={() => act(() => duplicateRoom(r.id), "Room duplicated")}>
                        <Copy className="h-4 w-4" />
                      </Button>
                      <Button size="sm" variant="ghost" title={r.visible ? "Hide" : "Show"}
                        onClick={() => act(() => setRoomVisibility(r.id, !r.visible), "Visibility updated")}>
                        {r.visible ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                      </Button>
                      {r.active ? (
                        <Button size="sm" variant="ghost" title="Archive" onClick={() => act(() => archiveRoom(r.id), "Room archived")}>
                          <RotateCcw className="h-4 w-4" />
                        </Button>
                      ) : (
                        <Button size="sm" variant="ghost" title="Restore" onClick={() => act(() => restoreRoom(r.id), "Room restored")}>
                          <RotateCcw className="h-4 w-4 rotate-180" />
                        </Button>
                      )}
                      <Button size="sm" variant="ghost" title="Delete"
                        onClick={() => { if (confirm(`Delete room "${r.name}"?`)) act(() => deleteRoom(r.id), "Room deleted"); }}>
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </div>
                  </div>

                  {panel?.roomId === r.id && (
                    <div className="mt-4 border-t border-white/10 pt-4">
                      {panel.tab === "images" ? <RoomImages roomId={r.id} /> : <AvailabilityManager roomId={r.id} />}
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
