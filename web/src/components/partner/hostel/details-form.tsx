"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  updateHostel,
  type GenderPolicy,
  type Hostel,
  type HostelUpsertPayload,
} from "@/lib/api/hostels";
import type { AmenityCatalogItem } from "@/lib/api/hotels";

interface Props {
  hostel: Hostel;
  amenities: AmenityCatalogItem[];
  onSaved: (h: Hostel) => void;
}

const GENDERS: { value: GenderPolicy; label: string }[] = [
  { value: "MIXED", label: "Mixed" },
  { value: "MALE", label: "Male only" },
  { value: "FEMALE", label: "Female only" },
];

export function HostelDetailsForm({ hostel, amenities, onSaved }: Props) {
  const [saving, setSaving] = useState(false);
  const [f, setF] = useState<HostelUpsertPayload>({
    name: hostel.name,
    description: hostel.description ?? "",
    genderPolicy: hostel.genderPolicy ?? "MIXED",
    addressLine1: hostel.addressLine1 ?? "",
    city: hostel.city,
    state: hostel.state ?? "",
    country: hostel.country,
    pincode: hostel.pincode ?? "",
    latitude: hostel.latitude,
    longitude: hostel.longitude,
    mapsLink: hostel.mapsLink ?? "",
    contactNumber: hostel.contactNumber ?? "",
    contactEmail: hostel.contactEmail ?? "",
    receptionHours: hostel.receptionHours ?? "",
    checkInTime: hostel.checkInTime ?? "",
    checkOutTime: hostel.checkOutTime ?? "",
    cancellationPolicy: hostel.cancellationPolicy ?? "",
    houseRules: hostel.houseRules ?? "",
    amenities: hostel.amenities ?? [],
    coverImageUrl: hostel.coverImageUrl ?? "",
  });

  const set = <K extends keyof HostelUpsertPayload>(key: K, val: HostelUpsertPayload[K]) =>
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
      const res = await updateHostel(hostel.id, f);
      toast.success("Hostel saved");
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
        {field("Hostel name *", <Input value={f.name} onChange={(e) => set("name", e.target.value)} />)}
        {field(
          "Gender policy",
          <select
            className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
            value={f.genderPolicy ?? "MIXED"}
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
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Contact</h4>
        <div className="grid gap-4 sm:grid-cols-2">
          {field("Contact number", <Input value={f.contactNumber} onChange={(e) => set("contactNumber", e.target.value)} />)}
          {field("Email", <Input value={f.contactEmail} onChange={(e) => set("contactEmail", e.target.value)} />)}
          {field("Reception hours", <Input value={f.receptionHours} onChange={(e) => set("receptionHours", e.target.value)} placeholder="24 hours / 7am–11pm" />)}
        </div>
      </section>

      <section>
        <h4 className="mb-3 text-sm font-semibold text-text-primary">Policies & house rules</h4>
        <div className="grid gap-4 sm:grid-cols-2">
          {field("Check-in time", <Input value={f.checkInTime} onChange={(e) => set("checkInTime", e.target.value)} placeholder="14:00" />)}
          {field("Check-out time", <Input value={f.checkOutTime} onChange={(e) => set("checkOutTime", e.target.value)} placeholder="10:00" />)}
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
