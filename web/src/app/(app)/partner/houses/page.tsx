"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { useAuthStore } from "@/store/auth-store";
import {
  createHouse,
  deleteHouse,
  listMyHouses,
  setHouseStatus,
  houseTypeLabel,
  HOUSE_TYPES,
  type House,
  type HouseType,
} from "@/lib/api/houses";
import { formatInr } from "@/lib/trips/format";
import type { PropertyStatus } from "@/lib/api/hotels";
import { BarChart3, Home, MapPin, Plus, Star, Trash2 } from "lucide-react";

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-text-secondary",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function PartnerHousesPage() {
  const qc = useQueryClient();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState<{
    name: string;
    city: string;
    country: string;
    houseType: HouseType;
    basePrice: string;
    description: string;
  }>({
    name: "",
    city: "",
    country: "India",
    houseType: "ENTIRE_HOUSE",
    basePrice: "",
    description: "",
  });
  const [saving, setSaving] = useState(false);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["my-houses"],
    queryFn: () => listMyHouses(),
    enabled: isAuthenticated,
    retry: false,
  });

  const houses: House[] = data?.data ?? [];

  const onCreate = async () => {
    if (!form.name.trim() || !form.city.trim()) {
      toast.error("Property name and city are required");
      return;
    }
    if (!form.basePrice || Number(form.basePrice) <= 0) {
      toast.error("Enter a nightly base price");
      return;
    }
    setSaving(true);
    try {
      const res = await createHouse({
        name: form.name.trim(),
        city: form.city.trim(),
        country: form.country.trim() || "India",
        houseType: form.houseType,
        basePrice: Number(form.basePrice),
        bedrooms: 1,
        bathrooms: 1,
        beds: 1,
        maxGuests: 2,
        baseGuests: 1,
        minStayNights: 1,
        description: form.description.trim() || undefined,
      });
      toast.success("Property created");
      setShowCreate(false);
      setForm({ name: "", city: "", country: "India", houseType: "ENTIRE_HOUSE", basePrice: "", description: "" });
      await qc.invalidateQueries({ queryKey: ["my-houses"] });
      window.location.href = `/partner/houses/${res.data.id}`;
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not create property"));
    } finally {
      setSaving(false);
    }
  };

  const onSubmitForReview = async (h: House) => {
    try {
      await setHouseStatus(h.id, "PENDING");
      toast.success("Submitted for review");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not submit"));
    }
  };

  const onDelete = async (h: House) => {
    if (!confirm(`Delete "${h.name}"? This cannot be undone.`)) return;
    try {
      await deleteHouse(h.id);
      toast.success("Property deleted");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not delete"));
    }
  };

  return (
    <div className="mx-auto max-w-6xl pb-10">
      <div className="flex items-center justify-between">
        <div>
          <Link href="/partner/dashboard" className="text-sm link-accent">
            ← Dashboard
          </Link>
          <h1 className="mt-3 font-display text-2xl font-semibold text-primary">My Homestays</h1>
          <p className="text-text-secondary">Manage entire-property listings, availability, pricing, and bookings.</p>
        </div>
        <div className="flex gap-2">
          <Button asChild variant="outline">
            <Link href="/partner/houses/dashboard">
              <BarChart3 className="h-4 w-4" /> Performance
            </Link>
          </Button>
          <Button onClick={() => setShowCreate((v) => !v)}>
            <Plus className="h-4 w-4" /> New property
          </Button>
        </div>
      </div>

      {showCreate && (
        <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">List a property</h2>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Property name *</label>
              <Input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Riverside Cottage" />
            </div>
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Property type</label>
              <select
                className="h-11 w-full rounded-xl border border-white/10 bg-white/5 px-3 text-sm text-text-primary"
                value={form.houseType}
                onChange={(e) => setForm({ ...form, houseType: e.target.value as HouseType })}
              >
                {HOUSE_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>
                    {t.label}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs text-text-secondary">City *</label>
              <Input value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} placeholder="Manali" />
            </div>
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Country</label>
              <Input value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} />
            </div>
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Base price / night *</label>
              <Input type="number" value={form.basePrice} onChange={(e) => setForm({ ...form, basePrice: e.target.value })} placeholder="3500" />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs text-text-secondary">Short description</label>
              <Input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="A cozy 2BHK with mountain views…" />
            </div>
          </div>
          <div className="mt-4 flex gap-3">
            <Button onClick={onCreate} disabled={saving}>
              {saving ? "Creating…" : "Create & manage"}
            </Button>
            <Button variant="ghost" onClick={() => setShowCreate(false)}>
              Cancel
            </Button>
          </div>
        </div>
      )}

      {isError && (
        <div className="mt-6 rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">
          {getApiErrorMessage(error, "Could not load properties")}
        </div>
      )}

      {isLoading ? (
        <p className="mt-8 text-text-secondary">Loading properties…</p>
      ) : houses.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-dashed border-white/15 bg-white/5 p-10 text-center">
          <Home className="mx-auto h-10 w-10 text-text-muted" />
          <p className="mt-3 text-text-secondary">You haven&apos;t listed any properties yet.</p>
          <Button className="mt-4" onClick={() => setShowCreate(true)}>
            <Plus className="h-4 w-4" /> List your first property
          </Button>
        </div>
      ) : (
        <div className="mt-8 grid gap-4 md:grid-cols-2">
          {houses.map((h) => (
            <div key={h.id} className="rounded-2xl border border-white/10 bg-white/5 p-5">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <h3 className="truncate font-semibold text-text-primary">{h.name}</h3>
                  <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
                    <MapPin className="h-3.5 w-3.5" /> {h.city}, {h.country}
                  </p>
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[h.status]}`}>
                  {h.status}
                </span>
              </div>
              <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-text-secondary">
                <span className="rounded bg-white/10 px-2 py-0.5">{houseTypeLabel(h.houseType)}</span>
                <span>{h.bedrooms} BR · {h.bathrooms} BA · sleeps {h.maxGuests}</span>
                <span className="font-medium text-text-primary">{formatInr(Number(h.basePrice))}/night</span>
                {typeof h.averageRating === "number" && h.reviewCount > 0 && (
                  <span className="flex items-center gap-1">
                    <Star className="h-3.5 w-3.5 text-amber-300" /> {h.averageRating.toFixed(1)} ({h.reviewCount})
                  </span>
                )}
                {h.instantBook && <span className="rounded bg-emerald-500/15 px-2 py-0.5 text-emerald-300">Instant book</span>}
              </div>
              {h.moderationNote && h.status === "REJECTED" && (
                <p className="mt-3 rounded-lg bg-red-500/10 px-3 py-2 text-xs text-red-300">{h.moderationNote}</p>
              )}
              <div className="mt-4 flex flex-wrap gap-2">
                <Button asChild size="sm" variant="outline">
                  <Link href={`/partner/houses/${h.id}`}>Manage</Link>
                </Button>
                {(h.status === "DRAFT" || h.status === "REJECTED") && (
                  <Button size="sm" onClick={() => onSubmitForReview(h)}>
                    Submit for review
                  </Button>
                )}
                <Button size="sm" variant="ghost" onClick={() => onDelete(h)}>
                  <Trash2 className="h-4 w-4" />
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
