"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { updateTaxi, type TaxiOperator, type TaxiOperatorUpsertPayload } from "@/lib/api/taxis";

interface Props {
  operator: TaxiOperator;
  mode: "profile" | "pricing";
  onSaved?: () => void;
}

function payloadFrom(o: TaxiOperator): TaxiOperatorUpsertPayload {
  return {
    name: o.name,
    description: o.description,
    operatingCities: o.operatingCities,
    baseCity: o.baseCity,
    country: o.country,
    operatingHours: o.operatingHours,
    contactNumber: o.contactNumber,
    contactEmail: o.contactEmail,
    gstNumber: o.gstNumber,
    licenseNumber: o.licenseNumber,
    insuranceNumber: o.insuranceNumber,
    latitude: o.latitude,
    longitude: o.longitude,
    currency: o.currency,
    nightSurchargePercent: o.nightSurchargePercent,
    nightStartHour: o.nightStartHour,
    nightEndHour: o.nightEndHour,
    airportSurcharge: o.airportSurcharge,
    waitingChargePerMinute: o.waitingChargePerMinute,
    surgeMultiplier: o.surgeMultiplier,
    minimumFare: o.minimumFare,
    instantBook: o.instantBook,
    coverImageUrl: o.coverImageUrl,
  };
}

export function OperatorForm({ operator, mode, onSaved }: Props) {
  const [form, setForm] = useState<TaxiOperatorUpsertPayload>(payloadFrom(operator));
  const [citiesText, setCitiesText] = useState((operator.operatingCities ?? []).join(", "));
  const [saving, setSaving] = useState(false);

  const set = <K extends keyof TaxiOperatorUpsertPayload>(k: K, v: TaxiOperatorUpsertPayload[K]) =>
    setForm((f) => ({ ...f, [k]: v }));

  const num = (v: string): number | undefined => (v === "" ? undefined : Number(v));

  const onSubmit = async () => {
    if (!form.name?.trim() || !form.baseCity?.trim()) {
      toast.error("Operator name and base city are required");
      return;
    }
    setSaving(true);
    try {
      const cities = citiesText
        .split(",")
        .map((c) => c.trim())
        .filter(Boolean);
      await updateTaxi(operator.id, { ...form, operatingCities: cities });
      toast.success("Saved");
      onSaved?.();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save"));
    } finally {
      setSaving(false);
    }
  };

  const label = "mb-1 block text-xs text-text-secondary";

  return (
    <div className="space-y-6">
      {mode === "profile" ? (
        <>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className={label}>Business name *</label>
              <Input value={form.name ?? ""} onChange={(e) => set("name", e.target.value)} />
            </div>
            <div>
              <label className={label}>Base city *</label>
              <Input value={form.baseCity ?? ""} onChange={(e) => set("baseCity", e.target.value)} />
            </div>
            <div>
              <label className={label}>Country</label>
              <Input value={form.country ?? ""} onChange={(e) => set("country", e.target.value)} />
            </div>
            <div>
              <label className={label}>Operating hours</label>
              <Input
                value={form.operatingHours ?? ""}
                onChange={(e) => set("operatingHours", e.target.value)}
                placeholder="24x7"
              />
            </div>
            <div className="sm:col-span-2">
              <label className={label}>Operating cities (comma-separated)</label>
              <Input value={citiesText} onChange={(e) => setCitiesText(e.target.value)} placeholder="Delhi, Gurugram, Noida" />
            </div>
            <div className="sm:col-span-2">
              <label className={label}>Description</label>
              <textarea
                className="min-h-[90px] w-full rounded-xl border border-white/10 bg-white/5 p-3 text-sm text-text-primary"
                value={form.description ?? ""}
                onChange={(e) => set("description", e.target.value)}
              />
            </div>
            <div>
              <label className={label}>Contact number</label>
              <Input value={form.contactNumber ?? ""} onChange={(e) => set("contactNumber", e.target.value)} />
            </div>
            <div>
              <label className={label}>Contact email</label>
              <Input value={form.contactEmail ?? ""} onChange={(e) => set("contactEmail", e.target.value)} />
            </div>
            <div>
              <label className={label}>GST number</label>
              <Input value={form.gstNumber ?? ""} onChange={(e) => set("gstNumber", e.target.value)} />
            </div>
            <div>
              <label className={label}>Transport license number</label>
              <Input value={form.licenseNumber ?? ""} onChange={(e) => set("licenseNumber", e.target.value)} />
            </div>
            <div>
              <label className={label}>Insurance number</label>
              <Input value={form.insuranceNumber ?? ""} onChange={(e) => set("insuranceNumber", e.target.value)} />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className={label}>Latitude</label>
                <Input
                  type="number"
                  value={form.latitude ?? ""}
                  onChange={(e) => set("latitude", num(e.target.value))}
                />
              </div>
              <div>
                <label className={label}>Longitude</label>
                <Input
                  type="number"
                  value={form.longitude ?? ""}
                  onChange={(e) => set("longitude", num(e.target.value))}
                />
              </div>
            </div>
          </div>
        </>
      ) : (
        <>
          <p className="text-sm text-text-secondary">
            Operator-level surcharges apply on top of each vehicle&apos;s base + per-km + per-minute rates. Set vehicle
            rates in the Fleet tab.
          </p>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className={label}>Currency</label>
              <Input value={form.currency ?? ""} onChange={(e) => set("currency", e.target.value)} />
            </div>
            <div>
              <label className={label}>Minimum fare</label>
              <Input type="number" value={form.minimumFare ?? ""} onChange={(e) => set("minimumFare", num(e.target.value))} />
            </div>
            <div>
              <label className={label}>Surge multiplier (1 = none)</label>
              <Input
                type="number"
                step="0.1"
                value={form.surgeMultiplier ?? ""}
                onChange={(e) => set("surgeMultiplier", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>Airport surcharge (flat)</label>
              <Input
                type="number"
                value={form.airportSurcharge ?? ""}
                onChange={(e) => set("airportSurcharge", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>Waiting charge / minute</label>
              <Input
                type="number"
                value={form.waitingChargePerMinute ?? ""}
                onChange={(e) => set("waitingChargePerMinute", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>Night surcharge %</label>
              <Input
                type="number"
                value={form.nightSurchargePercent ?? ""}
                onChange={(e) => set("nightSurchargePercent", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>Night starts (hour 0-23)</label>
              <Input
                type="number"
                value={form.nightStartHour ?? ""}
                onChange={(e) => set("nightStartHour", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>Night ends (hour 0-23)</label>
              <Input
                type="number"
                value={form.nightEndHour ?? ""}
                onChange={(e) => set("nightEndHour", num(e.target.value))}
              />
            </div>
          </div>
          <label className="flex items-center gap-2 text-sm text-text-secondary">
            <input
              type="checkbox"
              checked={!!form.instantBook}
              onChange={(e) => set("instantBook", e.target.checked)}
            />
            Auto-accept ride requests (instant book)
          </label>
        </>
      )}

      <Button onClick={onSubmit} disabled={saving}>
        {saving ? "Saving…" : "Save changes"}
      </Button>
    </div>
  );
}
