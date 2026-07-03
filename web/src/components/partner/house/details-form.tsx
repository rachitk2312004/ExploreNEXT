"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  updateHouse,
  HOUSE_TYPES,
  type House,
  type HouseType,
  type HouseUpsertPayload,
} from "@/lib/api/houses";
import type { AmenityCatalogItem } from "@/lib/api/hotels";

interface Props {
  house: House;
  amenities: AmenityCatalogItem[];
  onSaved: (h: House) => void;
}

export function HouseDetailsForm({ house, amenities, onSaved }: Props) {
  const [saving, setSaving] = useState(false);
  const [f, setF] = useState<HouseUpsertPayload>({
    name: house.name,
    description: house.description ?? "",
    houseType: house.houseType,
    bedrooms: house.bedrooms,
    bathrooms: house.bathrooms,
    beds: house.beds,
    maxGuests: house.maxGuests,
    baseGuests: house.baseGuests,
    kitchen: house.kitchen,
    parking: house.parking,
    wifi: house.wifi,
    airConditioning: house.airConditioning,
    petFriendly: house.petFriendly,
    houseRules: house.houseRules ?? "",
    amenities: house.amenities ?? [],
    addressLine1: house.addressLine1 ?? "",
    city: house.city,
    state: house.state ?? "",
    country: house.country,
    pincode: house.pincode ?? "",
    latitude: house.latitude,
    longitude: house.longitude,
    mapsLink: house.mapsLink ?? "",
    contactNumber: house.contactNumber ?? "",
    contactEmail: house.contactEmail ?? "",
    checkInTime: house.checkInTime ?? "",
    checkOutTime: house.checkOutTime ?? "",
    cancellationPolicy: house.cancellationPolicy ?? "",
    basePrice: house.basePrice,
    weekendPrice: house.weekendPrice,
    cleaningFee: house.cleaningFee,
    securityDeposit: house.securityDeposit,
    extraGuestFee: house.extraGuestFee,
    discountPercent: house.discountPercent,
    currency: house.currency,
    minStayNights: house.minStayNights,
    maxStayNights: house.maxStayNights,
    instantBook: house.instantBook,
    coverImageUrl: house.coverImageUrl ?? "",
  });

  const set = <K extends keyof HouseUpsertPayload>(key: K, val: HouseUpsertPayload[K]) =>
    setF((prev) => ({ ...prev, [key]: val }));

  const num = (v: string) => (v === "" ? undefined : Number(v));

  const toggleAmenity = (key: string) => {
    const current = f.amenities ?? [];
    set("amenities", current.includes(key) ? current.filter((a) => a !== key) : [...current, key]);
  };

  const onSubmit = async () => {
    if (!f.name.trim() || !f.city.trim()) {
      toast.error("Name and city are required");
      return;
    }
    if (!f.basePrice || Number(f.basePrice) <= 0) {
      toast.error("Set a nightly base price");
      return;
    }
    setSaving(true);
    try {
      const res = await updateHouse(house.id, f);
      toast.success("Property saved");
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

  const toggle = (key: keyof HouseUpsertPayload, label: string) => (
    <label className="flex items-center gap-2 text-sm text-text-secondary">
      <input type="checkbox" checked={Boolean(f[key])} onChange={(e) => set(key, e.target.checked as never)} />
      {label}
    </label>
  );

  return (
    <div className="space-y-6">
      <section className="grid gap-4 sm:grid-cols-2">
        {field("Property name *", <Input value={f.name} onChange={(e) => set("name", e.target.value)} />)}
        {field(
          "Property type",
          <select
            className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
            value={f.houseType}
            onChange={(e) => set("houseType", e.target.value as HouseType)}
          >
            {HOUSE_TYPES.map((t) => (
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
              className="min-h-[90px] w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary"
              value={f.description}
              onChange={(e) => set("description", e.target.value)}
            />
          )}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Capacity &amp; layout</h4>
        <div className="grid gap-4 sm:grid-cols-3">
          {field("Bedrooms", <Input type="number" min={0} value={f.bedrooms} onChange={(e) => set("bedrooms", Number(e.target.value))} />)}
          {field("Bathrooms", <Input type="number" min={0} value={f.bathrooms} onChange={(e) => set("bathrooms", Number(e.target.value))} />)}
          {field("Beds", <Input type="number" min={0} value={f.beds} onChange={(e) => set("beds", Number(e.target.value))} />)}
          {field("Max guests", <Input type="number" min={1} value={f.maxGuests} onChange={(e) => set("maxGuests", Number(e.target.value))} />)}
          {field("Guests in base price", <Input type="number" min={1} value={f.baseGuests} onChange={(e) => set("baseGuests", Number(e.target.value))} />)}
        </div>
        <div className="mt-4 flex flex-wrap gap-4">
          {toggle("kitchen", "Kitchen")}
          {toggle("parking", "Parking")}
          {toggle("wifi", "WiFi")}
          {toggle("airConditioning", "Air conditioning")}
          {toggle("petFriendly", "Pet friendly")}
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
          {field("Latitude", <Input type="number" value={f.latitude ?? ""} onChange={(e) => set("latitude", num(e.target.value))} />)}
          {field("Longitude", <Input type="number" value={f.longitude ?? ""} onChange={(e) => set("longitude", num(e.target.value))} />)}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Contact</h4>
        <div className="grid gap-4 sm:grid-cols-2">
          {field("Contact number", <Input value={f.contactNumber} onChange={(e) => set("contactNumber", e.target.value)} />)}
          {field("Email", <Input value={f.contactEmail} onChange={(e) => set("contactEmail", e.target.value)} />)}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Pricing</h4>
        <div className="grid gap-4 sm:grid-cols-3">
          {field("Base price / night *", <Input type="number" min={0} value={f.basePrice ?? ""} onChange={(e) => set("basePrice", Number(e.target.value))} />)}
          {field("Weekend price", <Input type="number" min={0} value={f.weekendPrice ?? ""} onChange={(e) => set("weekendPrice", num(e.target.value))} />)}
          {field("Cleaning fee", <Input type="number" min={0} value={f.cleaningFee ?? ""} onChange={(e) => set("cleaningFee", num(e.target.value))} />)}
          {field("Security deposit", <Input type="number" min={0} value={f.securityDeposit ?? ""} onChange={(e) => set("securityDeposit", num(e.target.value))} />)}
          {field("Extra guest fee / night", <Input type="number" min={0} value={f.extraGuestFee ?? ""} onChange={(e) => set("extraGuestFee", num(e.target.value))} />)}
          {field("Discount %", <Input type="number" min={0} max={100} value={f.discountPercent ?? ""} onChange={(e) => set("discountPercent", num(e.target.value))} />)}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Stay rules &amp; policies</h4>
        <div className="grid gap-4 sm:grid-cols-3">
          {field("Min stay (nights)", <Input type="number" min={1} value={f.minStayNights} onChange={(e) => set("minStayNights", Math.max(1, Number(e.target.value)))} />)}
          {field("Max stay (nights)", <Input type="number" min={1} value={f.maxStayNights ?? ""} onChange={(e) => set("maxStayNights", num(e.target.value))} />)}
          <div className="flex items-end pb-2">{toggle("instantBook", "Instant book")}</div>
          {field("Check-in time", <Input value={f.checkInTime} onChange={(e) => set("checkInTime", e.target.value)} placeholder="From 14:00" />)}
          {field("Check-out time", <Input value={f.checkOutTime} onChange={(e) => set("checkOutTime", e.target.value)} placeholder="By 11:00" />)}
        </div>
        <div className="mt-4 grid gap-4 sm:grid-cols-2">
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
              "House rules",
              <textarea
                className="min-h-[70px] w-full rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary"
                value={f.houseRules}
                onChange={(e) => set("houseRules", e.target.value)}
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
