"use client";

import { useState } from "react";
import { Plus, Pencil, Trash2 } from "lucide-react";
import type { InventoryCard } from "@/lib/api/bookings";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { AMENITY_CHIPS, ROOM_TYPES } from "@/lib/constants/partner";
import { PartnerScheduleCalendar } from "@/components/partner/availability-calendar";
import { cn } from "@/lib/utils";

export function RoomInventoryPanel({
  items,
  onToggleStatus,
  onCreate,
  onDelete,
}: {
  items: InventoryCard[];
  onToggleStatus: (id: string, active: boolean) => void;
  onCreate: (payload: Record<string, unknown>) => void;
  onDelete: (id: string) => void;
}) {
  const [panelOpen, setPanelOpen] = useState(false);
  const [roomType, setRoomType] = useState<string>("Double");
  const [beds, setBeds] = useState("2");
  const [occupancy, setOccupancy] = useState("2");
  const [price, setPrice] = useState("3000");
  const [amenities, setAmenities] = useState<string[]>(["WiFi", "AC"]);
  const [name, setName] = useState("");

  const submit = () => {
    onCreate({
      name: name || `${roomType} Room`,
      basePrice: parseFloat(price),
      capacity: parseInt(occupancy, 10),
      amenities: amenities.join(","),
      description: `${roomType} · ${beds} beds`,
    });
    setPanelOpen(false);
  };

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-display text-lg font-semibold text-primary">Rooms</h2>
        <Button className="gap-2" onClick={() => setPanelOpen(true)}>
          <Plus className="h-4 w-4" /> Add room
        </Button>
      </div>
      <div className="mt-4 overflow-x-auto rounded-[14px] border border-border">
        <table className="w-full min-w-[600px] text-sm">
          <thead className="bg-background text-left text-text-secondary">
            <tr>
              <th className="p-3 font-medium">Room type</th>
              <th className="p-3 font-medium">Beds</th>
              <th className="p-3 font-medium">Price/night</th>
              <th className="p-3 font-medium">Status</th>
              <th className="p-3 font-medium">Actions</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => {
              const available = item.status === "ACTIVE";
              return (
                <tr key={item.id} className="border-t border-border">
                  <td className="p-3 font-medium text-primary">{item.name}</td>
                  <td className="p-3 text-text-secondary">{item.capacity}</td>
                  <td className="p-3 font-mono-data">{formatInr(item.basePrice)}</td>
                  <td className="p-3">
                    <button
                      type="button"
                      onClick={() => onToggleStatus(item.id, !available)}
                      className={cn(
                        "rounded-full px-2.5 py-0.5 text-xs font-medium",
                        available ? "bg-success/15 text-success" : "bg-border text-text-secondary"
                      )}
                    >
                      {available ? "Available" : "Unavailable"}
                    </button>
                  </td>
                  <td className="p-3">
                    <div className="flex gap-1">
                      <Button variant="ghost" size="sm">
                        <Pencil className="h-4 w-4" />
                      </Button>
                      <Button variant="ghost" size="sm" className="text-danger" onClick={() => onDelete(item.id)}>
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {items.length === 0 && (
        <p className="mt-6 text-center text-text-secondary">No rooms yet. Add your first listing.</p>
      )}
      <PartnerScheduleCalendar className="mt-8" />
      {panelOpen && (
        <div className="fixed inset-y-0 right-0 z-50 w-full max-w-md overflow-y-auto border-l border-border bg-surface p-6 shadow-[var(--shadow-elevated)]">
          <h3 className="font-display text-xl font-semibold text-primary">Add room</h3>
          <div className="mt-6 space-y-4">
            <div>
              <Label>Room name</Label>
              <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="Deluxe Double" />
            </div>
            <div>
              <Label>Room type</Label>
              <select
                className="mt-1 w-full rounded-[12px] border border-border bg-surface px-3 py-2 text-sm"
                value={roomType}
                onChange={(e) => setRoomType(e.target.value)}
              >
                {ROOM_TYPES.map((r) => (
                  <option key={r} value={r}>{r}</option>
                ))}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div>
                <Label>Beds</Label>
                <Input type="number" value={beds} onChange={(e) => setBeds(e.target.value)} />
              </div>
              <div>
                <Label>Max occupancy</Label>
                <Input type="number" value={occupancy} onChange={(e) => setOccupancy(e.target.value)} />
              </div>
            </div>
            <div>
              <Label>Price per night (₹)</Label>
              <Input type="number" value={price} onChange={(e) => setPrice(e.target.value)} />
            </div>
            <div>
              <Label>Amenities</Label>
              <div className="mt-2 flex flex-wrap gap-2">
                {AMENITY_CHIPS.map((a) => (
                  <button
                    key={a}
                    type="button"
                    onClick={() =>
                      setAmenities((prev) =>
                        prev.includes(a) ? prev.filter((x) => x !== a) : [...prev, a]
                      )
                    }
                    className={cn(
                      "rounded-full px-3 py-1 text-xs",
                      amenities.includes(a) ? "bg-accent text-white" : "bg-background text-text-secondary"
                    )}
                  >
                    {a}
                  </button>
                ))}
              </div>
            </div>
            <div className="rounded-[12px] border border-dashed border-border p-6 text-center text-sm text-text-secondary">
              Photos: upload 1–5 images after creating the room
            </div>
            <Button className="w-full" onClick={submit}>Save room</Button>
            <Button variant="ghost" className="w-full" onClick={() => setPanelOpen(false)}>Cancel</Button>
          </div>
        </div>
      )}
    </>
  );
}
