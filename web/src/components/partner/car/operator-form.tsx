"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import {
  FUEL_POLICIES,
  updateCarOperator,
  type CarOperator,
  type CarOperatorUpsertPayload,
} from "@/lib/api/cars";

interface Props {
  operator: CarOperator;
  mode: "profile" | "pricing";
  onSaved?: () => void;
}

function payloadFrom(o: CarOperator): CarOperatorUpsertPayload {
  return {
    name: o.name,
    description: o.description,
    operatingCities: o.operatingCities,
    baseCity: o.baseCity,
    country: o.country,
    businessHours: o.businessHours,
    contactNumber: o.contactNumber,
    contactEmail: o.contactEmail,
    gstNumber: o.gstNumber,
    licenseNumber: o.licenseNumber,
    insuranceNumber: o.insuranceNumber,
    currency: o.currency,
    hourlyRate: o.hourlyRate,
    dailyRate: o.dailyRate,
    weeklyRate: o.weeklyRate,
    monthlyRate: o.monthlyRate,
    weekendSurchargePercent: o.weekendSurchargePercent,
    seasonalMultiplier: o.seasonalMultiplier,
    airportPickupSurcharge: o.airportPickupSurcharge,
    airportReturnSurcharge: o.airportReturnSurcharge,
    insuranceFeeFlat: o.insuranceFeeFlat,
    depositAmount: o.depositAmount,
    depositPercent: o.depositPercent,
    lateFeePerHour: o.lateFeePerHour,
    damageFeeFlat: o.damageFeeFlat,
    fuelPolicy: o.fuelPolicy as CarOperatorUpsertPayload["fuelPolicy"],
    includedKmPerDay: o.includedKmPerDay,
    extraKmRate: o.extraKmRate,
    platformFeePercent: o.platformFeePercent,
    gstPercent: o.gstPercent,
    coverImageUrl: o.coverImageUrl,
  };
}

export function OperatorForm({ operator, mode, onSaved }: Props) {
  const [form, setForm] = useState<CarOperatorUpsertPayload>(payloadFrom(operator));
  const [locationsText, setLocationsText] = useState((operator.operatingCities ?? []).join(", "));
  const [saving, setSaving] = useState(false);

  const set = <K extends keyof CarOperatorUpsertPayload>(k: K, v: CarOperatorUpsertPayload[K]) =>
    setForm((f) => ({ ...f, [k]: v }));

  const num = (v: string): number | undefined => (v === "" ? undefined : Number(v));

  const onSubmit = async () => {
    if (!form.name?.trim() || !form.baseCity?.trim()) {
      toast.error("Business name and base city are required");
      return;
    }
    setSaving(true);
    try {
      const locations = locationsText
        .split(",")
        .map((c) => c.trim())
        .filter(Boolean);
      await updateCarOperator(operator.id, { ...form, operatingCities: locations });
      toast.success("Saved");
      onSaved?.();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not save"));
    } finally {
      setSaving(false);
    }
  };

  const label = "mb-1 block text-xs text-text-secondary";
  const selectCls = "h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary";

  return (
    <div className="space-y-6">
      {mode === "profile" ? (
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className={label}>Business name *</label>
            <Input value={form.name ?? ""} onChange={(e) => set("name", e.target.value)} />
          </div>
          <div>
            <label className={label}>Base city *</label>
            <Input value={form.baseCity ?? ""} onChange={(e) => set("baseCity", e.target.value)} placeholder="Goa" />
          </div>
          <div>
            <label className={label}>Country</label>
            <Input value={form.country ?? ""} onChange={(e) => set("country", e.target.value)} />
          </div>
          <div>
            <label className={label}>Business hours</label>
            <Input value={form.businessHours ?? ""} onChange={(e) => set("businessHours", e.target.value)} placeholder="9 AM – 8 PM" />
          </div>
          <div className="sm:col-span-2">
            <label className={label}>Operating locations (comma-separated)</label>
            <Input value={locationsText} onChange={(e) => setLocationsText(e.target.value)} placeholder="Panaji, Calangute, Anjuna" />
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
            <label className={label}>Rental license</label>
            <Input value={form.licenseNumber ?? ""} onChange={(e) => set("licenseNumber", e.target.value)} />
          </div>
          <div>
            <label className={label}>Insurance number</label>
            <Input value={form.insuranceNumber ?? ""} onChange={(e) => set("insuranceNumber", e.target.value)} />
          </div>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className={label}>Currency</label>
            <Input value={form.currency ?? "INR"} onChange={(e) => set("currency", e.target.value)} />
          </div>
          <div>
            <label className={label}>Fuel policy</label>
            <select
              className={selectCls}
              value={form.fuelPolicy ?? "FULL_TO_FULL"}
              onChange={(e) => set("fuelPolicy", e.target.value as CarOperatorUpsertPayload["fuelPolicy"])}
            >
              {FUEL_POLICIES.map((p) => (
                <option key={p.value} value={p.value}>{p.label}</option>
              ))}
            </select>
          </div>
          {(["hourlyRate", "dailyRate", "weeklyRate", "monthlyRate"] as const).map((k) => (
            <div key={k}>
              <label className={label}>{k.replace(/([A-Z])/g, " $1").replace(/^./, (s) => s.toUpperCase())}</label>
              <Input type="number" value={form[k] ?? ""} onChange={(e) => set(k, num(e.target.value))} />
            </div>
          ))}
          <div>
            <label className={label}>Airport pickup surcharge</label>
            <Input type="number" value={form.airportPickupSurcharge ?? ""} onChange={(e) => set("airportPickupSurcharge", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Airport return surcharge</label>
            <Input type="number" value={form.airportReturnSurcharge ?? ""} onChange={(e) => set("airportReturnSurcharge", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Insurance fee (flat)</label>
            <Input type="number" value={form.insuranceFeeFlat ?? ""} onChange={(e) => set("insuranceFeeFlat", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Weekend surcharge %</label>
            <Input type="number" value={form.weekendSurchargePercent ?? ""} onChange={(e) => set("weekendSurchargePercent", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Seasonal multiplier</label>
            <Input type="number" step="0.01" value={form.seasonalMultiplier ?? ""} onChange={(e) => set("seasonalMultiplier", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Deposit (flat)</label>
            <Input type="number" value={form.depositAmount ?? ""} onChange={(e) => set("depositAmount", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Deposit %</label>
            <Input type="number" value={form.depositPercent ?? ""} onChange={(e) => set("depositPercent", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Late fee / hour</label>
            <Input type="number" value={form.lateFeePerHour ?? ""} onChange={(e) => set("lateFeePerHour", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Damage fee (flat)</label>
            <Input type="number" value={form.damageFeeFlat ?? ""} onChange={(e) => set("damageFeeFlat", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Included km / day</label>
            <Input type="number" value={form.includedKmPerDay ?? ""} onChange={(e) => set("includedKmPerDay", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Extra km rate</label>
            <Input type="number" value={form.extraKmRate ?? ""} onChange={(e) => set("extraKmRate", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>Platform fee %</label>
            <Input type="number" value={form.platformFeePercent ?? ""} onChange={(e) => set("platformFeePercent", num(e.target.value))} />
          </div>
          <div>
            <label className={label}>GST %</label>
            <Input type="number" value={form.gstPercent ?? ""} onChange={(e) => set("gstPercent", num(e.target.value))} />
          </div>
        </div>
      )}
      <Button onClick={onSubmit} disabled={saving}>{saving ? "Saving…" : "Save changes"}</Button>
    </div>
  );
}
