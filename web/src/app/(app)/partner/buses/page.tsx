"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { useAuthStore } from "@/store/auth-store";
import { createBusOperator, deleteBusOperator, listMyBuses, setBusOperatorStatus, type BusOperator } from "@/lib/api/buses";
import type { PropertyStatus } from "@/lib/api/hotels";
import { formatInr } from "@/lib/trips/format";
import { BarChart3, Bus, MapPin, Plus, Star, Trash2 } from "lucide-react";

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-text-secondary",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function PartnerBusesPage() {
  const qc = useQueryClient();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState({ name: "", baseRegion: "", country: "India", description: "" });
  const [saving, setSaving] = useState(false);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["my-buses"],
    queryFn: () => listMyBuses(),
    enabled: isAuthenticated,
    retry: false,
  });

  const operators: BusOperator[] = data?.data ?? [];

  const onCreate = async () => {
    if (!form.name.trim() || !form.baseRegion.trim()) {
      toast.error("Operator name and base region are required");
      return;
    }
    setSaving(true);
    try {
      const res = await createBusOperator({
        name: form.name.trim(),
        baseRegion: form.baseRegion.trim(),
        country: form.country.trim() || "India",
        description: form.description.trim() || undefined,
      });
      toast.success("Bus operator created");
      setShowCreate(false);
      setForm({ name: "", baseRegion: "", country: "India", description: "" });
      await qc.invalidateQueries({ queryKey: ["my-buses"] });
      window.location.href = `/partner/buses/${res.data.id}`;
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not create operator"));
    } finally {
      setSaving(false);
    }
  };

  const onSubmitForReview = async (o: BusOperator) => {
    try {
      await setBusOperatorStatus(o.id, "PENDING");
      toast.success("Submitted for review");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not submit"));
    }
  };

  const onDelete = async (o: BusOperator) => {
    if (!confirm(`Delete "${o.name}"? This cannot be undone.`)) return;
    try {
      await deleteBusOperator(o.id);
      toast.success("Operator deleted");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not delete"));
    }
  };

  return (
    <div className="mx-auto max-w-6xl pb-10">
      <div className="flex items-center justify-between">
        <div>
          <Link href="/partner/dashboard" className="text-sm link-accent">← Dashboard</Link>
          <h1 className="mt-3 font-display text-2xl font-semibold text-primary">My Bus Operators</h1>
          <p className="text-text-secondary">Manage fleet, routes, trips, and seat bookings.</p>
        </div>
        <div className="flex gap-2">
          <Button asChild variant="outline">
            <Link href="/partner/buses/dashboard"><BarChart3 className="h-4 w-4" /> Performance</Link>
          </Button>
          <Button onClick={() => setShowCreate((v) => !v)}>
            <Plus className="h-4 w-4" /> New operator
          </Button>
        </div>
      </div>

      {showCreate && (
        <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Register bus operator</h2>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Business name *</label>
              <Input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="RedBus Express" />
            </div>
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Base region *</label>
              <Input value={form.baseRegion} onChange={(e) => setForm({ ...form, baseRegion: e.target.value })} placeholder="Maharashtra" />
            </div>
            <div>
              <label className="mb-1 block text-xs text-text-secondary">Country</label>
              <Input value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs text-text-secondary">Description</label>
              <Input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Intercity AC sleeper coaches…" />
            </div>
          </div>
          <div className="mt-4 flex gap-3">
            <Button onClick={onCreate} disabled={saving}>{saving ? "Creating…" : "Create & manage"}</Button>
            <Button variant="ghost" onClick={() => setShowCreate(false)}>Cancel</Button>
          </div>
        </div>
      )}

      {isError && (
        <div className="mt-6 rounded-xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">
          {getApiErrorMessage(error, "Could not load operators")}
        </div>
      )}

      {isLoading ? (
        <p className="mt-8 text-text-secondary">Loading operators…</p>
      ) : operators.length === 0 ? (
        <div className="mt-10 rounded-2xl border border-dashed border-white/15 bg-white/5 p-10 text-center">
          <Bus className="mx-auto h-10 w-10 text-text-muted" />
          <p className="mt-3 text-text-secondary">You haven&apos;t registered a bus operator yet.</p>
          <Button className="mt-4" onClick={() => setShowCreate(true)}>
            <Plus className="h-4 w-4" /> Register your fleet
          </Button>
        </div>
      ) : (
        <div className="mt-8 grid gap-4 md:grid-cols-2">
          {operators.map((o) => (
            <div key={o.id} className="rounded-2xl border border-white/10 bg-white/5 p-5">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <h3 className="truncate font-semibold text-text-primary">{o.name}</h3>
                  <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
                    <MapPin className="h-3.5 w-3.5" /> {o.baseRegion}, {o.country}
                  </p>
                </div>
                <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${STATUS_STYLES[o.status]}`}>{o.status}</span>
              </div>
              <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-text-secondary">
                <span>{o.busCount} buses · {o.routeCount} routes</span>
                {typeof o.averageRating === "number" && o.reviewCount > 0 && (
                  <span className="flex items-center gap-1">
                    <Star className="h-3.5 w-3.5 text-amber-300" /> {o.averageRating.toFixed(1)} ({o.reviewCount})
                  </span>
                )}
                {o.baseFare > 0 && <span className="font-medium text-text-primary">From {formatInr(o.baseFare)}</span>}
              </div>
              {o.moderationNote && o.status === "REJECTED" && (
                <p className="mt-3 rounded-lg bg-red-500/10 px-3 py-2 text-xs text-red-300">{o.moderationNote}</p>
              )}
              <div className="mt-4 flex flex-wrap gap-2">
                <Button asChild size="sm" variant="outline">
                  <Link href={`/partner/buses/${o.id}`}>Manage</Link>
                </Button>
                {(o.status === "DRAFT" || o.status === "REJECTED") && (
                  <Button size="sm" onClick={() => onSubmitForReview(o)}>Submit for review</Button>
                )}
                <Button size="sm" variant="ghost" onClick={() => onDelete(o)}>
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
