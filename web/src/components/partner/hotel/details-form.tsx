"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  updateHotel,
  type AmenityCatalogItem,
  type Hotel,
  type HotelUpsertPayload,
} from "@/lib/api/hotels";

interface Props {
  hotel: Hotel;
  amenities: AmenityCatalogItem[];
  onSaved: (h: Hotel) => void;
}

export function HotelDetailsForm({ hotel, amenities, onSaved }: Props) {
  const [saving, setSaving] = useState(false);
  const [f, setF] = useState<HotelUpsertPayload>({
    name: hotel.name,
    description: hotel.description ?? "",
    starRating: hotel.starRating,
    addressLine1: hotel.addressLine1 ?? "",
    city: hotel.city,
    state: hotel.state ?? "",
    country: hotel.country,
    pincode: hotel.pincode ?? "",
    latitude: hotel.latitude,
    longitude: hotel.longitude,
    mapsLink: hotel.mapsLink ?? "",
    contactNumber: hotel.contactNumber ?? "",
    contactEmail: hotel.contactEmail ?? "",
    website: hotel.website ?? "",
    gstNumber: hotel.gstNumber ?? "",
    panNumber: hotel.panNumber ?? "",
    checkInTime: hotel.checkInTime ?? "",
    checkOutTime: hotel.checkOutTime ?? "",
    cancellationPolicy: hotel.cancellationPolicy ?? "",
    propertyRules: hotel.propertyRules ?? "",
    amenities: hotel.amenities ?? [],
    languages: hotel.languages ?? [],
    logoUrl: hotel.logoUrl ?? "",
    coverImageUrl: hotel.coverImageUrl ?? "",
  });
  const [languagesText, setLanguagesText] = useState((hotel.languages ?? []).join(", "));

  const set = <K extends keyof HotelUpsertPayload>(key: K, val: HotelUpsertPayload[K]) =>
    setF((prev) => ({ ...prev, [key]: val }));

  const toggleAmenity = (key: string) => {
    const current = f.amenities ?? [];
    set("amenities", current.includes(key) ? current.filter((a) => a !== key) : [...current, key]);
  };

  const onSubmit = async () => {
    if (!f.name.trim() || !f.city.trim()) {
      toast.error("Name and city are required");
      return;
    }
    setSaving(true);
    try {
      const payload: HotelUpsertPayload = {
        ...f,
        languages: languagesText
          .split(",")
          .map((s) => s.trim())
          .filter(Boolean),
      };
      const res = await updateHotel(hotel.id, payload);
      toast.success("Hotel saved");
      onSaved(res.data);
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save"));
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
    <div className="space-y-6">
      <section className="grid gap-4 sm:grid-cols-2">
        {field("Hotel name *", <Input value={f.name} onChange={(e) => set("name", e.target.value)} />)}
        {field(
          "Star rating",
          <select
            className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
            value={f.starRating ?? ""}
            onChange={(e) => set("starRating", e.target.value ? Number(e.target.value) : undefined)}
          >
            <option value="">Unrated</option>
            {[1, 2, 3, 4, 5].map((n) => (
              <option key={n} value={n}>
                {n} star
              </option>
            ))}
          </select>
        )}
        <div className="sm:col-span-2">
          {field(
            "Description",
            <textarea
              className="min-h-[90px] w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary"
              value={f.description}
              onChange={(e) => set("description", e.target.value)}
            />
          )}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Location</h4>
        <div className="grid gap-4 sm:grid-cols-2">
          {field("Address", <Input value={f.addressLine1} onChange={(e) => set("addressLine1", e.target.value)} />)}
          {field("City *", <Input value={f.city} onChange={(e) => set("city", e.target.value)} />)}
          {field("State", <Input value={f.state} onChange={(e) => set("state", e.target.value)} />)}
          {field("Country", <Input value={f.country} onChange={(e) => set("country", e.target.value)} />)}
          {field("Pincode", <Input value={f.pincode} onChange={(e) => set("pincode", e.target.value)} />)}
          {field("Google Maps URL", <Input value={f.mapsLink} onChange={(e) => set("mapsLink", e.target.value)} />)}
          {field(
            "Latitude",
            <Input
              type="number"
              value={f.latitude ?? ""}
              onChange={(e) => set("latitude", e.target.value ? Number(e.target.value) : undefined)}
            />
          )}
          {field(
            "Longitude",
            <Input
              type="number"
              value={f.longitude ?? ""}
              onChange={(e) => set("longitude", e.target.value ? Number(e.target.value) : undefined)}
            />
          )}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Contact & legal</h4>
        <div className="grid gap-4 sm:grid-cols-2">
          {field("Contact number", <Input value={f.contactNumber} onChange={(e) => set("contactNumber", e.target.value)} />)}
          {field("Email", <Input value={f.contactEmail} onChange={(e) => set("contactEmail", e.target.value)} />)}
          {field("Website", <Input value={f.website} onChange={(e) => set("website", e.target.value)} />)}
          {field("GST number", <Input value={f.gstNumber} onChange={(e) => set("gstNumber", e.target.value)} />)}
          {field("PAN", <Input value={f.panNumber} onChange={(e) => set("panNumber", e.target.value)} />)}
          {field("Languages (comma separated)", <Input value={languagesText} onChange={(e) => setLanguagesText(e.target.value)} />)}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Policies</h4>
        <div className="grid gap-4 sm:grid-cols-2">
          {field("Check-in time", <Input value={f.checkInTime} onChange={(e) => set("checkInTime", e.target.value)} placeholder="14:00" />)}
          {field("Check-out time", <Input value={f.checkOutTime} onChange={(e) => set("checkOutTime", e.target.value)} placeholder="11:00" />)}
          <div className="sm:col-span-2">
            {field(
              "Cancellation policy",
              <textarea
                className="min-h-[70px] w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary"
                value={f.cancellationPolicy}
                onChange={(e) => set("cancellationPolicy", e.target.value)}
              />
            )}
          </div>
          <div className="sm:col-span-2">
            {field(
              "Property rules",
              <textarea
                className="min-h-[70px] w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary"
                value={f.propertyRules}
                onChange={(e) => set("propertyRules", e.target.value)}
              />
            )}
          </div>
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Amenities</h4>
        <div className="flex flex-wrap gap-2">
          {amenities.map((a) => {
            const active = (f.amenities ?? []).includes(a.key);
            return (
              <button
                key={a.key}
                type="button"
                onClick={() => toggleAmenity(a.key)}
                className={`rounded-full px-3 py-1.5 text-xs font-medium transition ${
                  active
                    ? "bg-primary text-white"
                    : "border border-white/10 bg-white/5 text-text-secondary hover:bg-white/10"
                }`}
              >
                {a.label}
              </button>
            );
          })}
        </div>
      </section>

      <Button onClick={onSubmit} disabled={saving}>
        {saving ? "Saving…" : "Save changes"}
      </Button>
    </div>
  );
}
