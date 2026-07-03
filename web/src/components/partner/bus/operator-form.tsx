"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { updateBusOperator, type BusOperator, type BusOperatorUpsertPayload } from "@/lib/api/buses";

interface Props {
  operator: BusOperator;
  mode: "profile" | "pricing";
  onSaved?: () => void;
}

function payloadFrom(o: BusOperator): BusOperatorUpsertPayload {
  return {
    name: o.name,
    description: o.description,
    operatingRegions: o.operatingRegions,
    baseRegion: o.baseRegion,
    country: o.country,
    contactNumber: o.contactNumber,
    contactEmail: o.contactEmail,
    gstNumber: o.gstNumber,
    licenseNumber: o.licenseNumber,
    insuranceNumber: o.insuranceNumber,
    currency: o.currency,
    baseFare: o.baseFare,
    perKmRate: o.perKmRate,
    weekendSurchargePercent: o.weekendSurchargePercent,
    seasonalMultiplier: o.seasonalMultiplier,
    platformFeePercent: o.platformFeePercent,
    gstPercent: o.gstPercent,
    coverImageUrl: o.coverImageUrl,
  };
}

export function OperatorForm({ operator, mode, onSaved }: Props) {
  const [form, setForm] = useState<BusOperatorUpsertPayload>(payloadFrom(operator));
  const [regionsText, setRegionsText] = useState((operator.operatingRegions ?? []).join(", "));
  const [saving, setSaving] = useState(false);

  const set = <K extends keyof BusOperatorUpsertPayload>(k: K, v: BusOperatorUpsertPayload[K]) =>
    setForm((f) => ({ ...f, [k]: v }));

  const num = (v: string): number | undefined => (v === "" ? undefined : Number(v));

  const onSubmit = async () => {
    if (!form.name?.trim() || !form.baseRegion?.trim()) {
      toast.error("Operator name and base region are required");
      return;
    }
    setSaving(true);
    try {
      const regions = regionsText
        .split(",")
        .map((c) => c.trim())
        .filter(Boolean);
      await updateBusOperator(operator.id, { ...form, operatingRegions: regions });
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
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className={label}>Business name *</label>
            <Input value={form.name ?? ""} onChange={(e) => set("name", e.target.value)} />
          </div>
          <div>
            <label className={label}>Base region *</label>
            <Input value={form.baseRegion ?? ""} onChange={(e) => set("baseRegion", e.target.value)} placeholder="Maharashtra" />
          </div>
          <div>
            <label className={label}>Country</label>
            <Input value={form.country ?? ""} onChange={(e) => set("country", e.target.value)} />
          </div>
          <div className="sm:col-span-2">
            <label className={label}>Operating regions (comma-separated)</label>
            <Input value={regionsText} onChange={(e) => setRegionsText(e.target.value)} placeholder="Mumbai, Pune, Nashik" />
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
        </div>
      ) : (
        <>
          <p className="text-sm text-text-secondary">
            Operator-level fares and surcharges apply on top of per-trip pricing. Set trip fares in the Trips tab.
          </p>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className={label}>Currency</label>
              <Input value={form.currency ?? ""} onChange={(e) => set("currency", e.target.value)} />
            </div>
            <div>
              <label className={label}>Base fare</label>
              <Input type="number" value={form.baseFare ?? ""} onChange={(e) => set("baseFare", num(e.target.value))} />
            </div>
            <div>
              <label className={label}>Per km rate</label>
              <Input type="number" value={form.perKmRate ?? ""} onChange={(e) => set("perKmRate", num(e.target.value))} />
            </div>
            <div>
              <label className={label}>Weekend surcharge %</label>
              <Input
                type="number"
                value={form.weekendSurchargePercent ?? ""}
                onChange={(e) => set("weekendSurchargePercent", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>Seasonal multiplier (1 = none)</label>
              <Input
                type="number"
                step="0.1"
                value={form.seasonalMultiplier ?? ""}
                onChange={(e) => set("seasonalMultiplier", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>Platform fee %</label>
              <Input
                type="number"
                value={form.platformFeePercent ?? ""}
                onChange={(e) => set("platformFeePercent", num(e.target.value))}
              />
            </div>
            <div>
              <label className={label}>GST %</label>
              <Input type="number" value={form.gstPercent ?? ""} onChange={(e) => set("gstPercent", num(e.target.value))} />
            </div>
          </div>
        </>
      )}

      <Button onClick={onSubmit} disabled={saving}>
        {saving ? "Saving…" : "Save changes"}
      </Button>
    </div>
  );
}
