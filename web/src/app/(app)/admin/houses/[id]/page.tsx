"use client";

import { use, useMemo, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { cn } from "@/lib/utils";
import {
  adminApproveHouse,
  adminGetHouse,
  adminHouseBookings,
  adminHouseReviews,
  adminRejectHouse,
  adminRestoreHouse,
  adminSuspendHouse,
  houseTypeLabel,
  type House,
  type HouseBooking,
} from "@/lib/api/houses";
import type { PropertyStatus } from "@/lib/api/hotels";
import { MapPin, Star } from "lucide-react";

type Action = "approve" | "reject" | "suspend" | "restore";

const ACTION_META: Record<Action, { label: string; danger: boolean; noteRequired: boolean; verb: string }> = {
  approve: { label: "Approve property", danger: false, noteRequired: false, verb: "approve" },
  reject: { label: "Reject property", danger: true, noteRequired: true, verb: "reject" },
  suspend: { label: "Suspend property", danger: true, noteRequired: false, verb: "suspend" },
  restore: { label: "Restore property", danger: false, noteRequired: false, verb: "restore" },
};

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-white/60",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

const REVENUE_EXCLUDED = new Set(["CANCELLED", "EXPIRED", "REFUNDED"]);

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-white/8 bg-white/5 p-4">
      <p className="text-xs text-white/40">{label}</p>
      <p className="mt-1 text-lg font-semibold text-white">{value}</p>
    </div>
  );
}

export default function AdminHouseDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [action, setAction] = useState<Action | null>(null);
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const { data: houseRes, isLoading, isError, error } = useQuery({
    queryKey: ["admin-house", id],
    queryFn: () => adminGetHouse(id),
    enabled: isAdmin,
    retry: false,
  });

  const { data: bookingsRes } = useQuery({
    queryKey: ["admin-house-bookings", id],
    queryFn: () => adminHouseBookings(id, 0, 100),
    enabled: isAdmin,
  });

  const { data: reviewsRes } = useQuery({
    queryKey: ["admin-house-reviews", id],
    queryFn: () => adminHouseReviews(id, 0, 20),
    enabled: isAdmin,
  });

  const house: House | undefined = houseRes?.data;
  const bookings: HouseBooking[] = bookingsRes?.data?.content ?? [];
  const reviews = reviewsRes?.data?.content ?? [];

  const stats = useMemo(() => {
    const revenue = bookings
      .filter((b) => !REVENUE_EXCLUDED.has(b.status))
      .reduce((sum, b) => sum + Number(b.pricing?.total ?? 0), 0);
    const cancelled = bookings.filter((b) => b.status === "CANCELLED").length;
    return {
      total: bookings.length,
      revenue,
      cancelled,
      active: bookings.filter((b) => ["CONFIRMED", "CHECKED_IN"].includes(b.status)).length,
    };
  }, [bookings]);

  const openAction = (a: Action) => {
    setAction(a);
    setNote("");
  };

  const runAction = async () => {
    if (!action) return;
    const meta = ACTION_META[action];
    if (meta.noteRequired && !note.trim()) {
      toast.error("A note is required for this action");
      return;
    }
    setSubmitting(true);
    try {
      if (action === "approve") await adminApproveHouse(id, note.trim() || undefined);
      else if (action === "reject") await adminRejectHouse(id, note.trim());
      else if (action === "suspend") await adminSuspendHouse(id, note.trim() || undefined);
      else await adminRestoreHouse(id, note.trim() || undefined);
      toast.success(`Property ${meta.verb}d`);
      setAction(null);
      await qc.invalidateQueries({ queryKey: ["admin-house", id] });
      await qc.invalidateQueries({ queryKey: ["admin-houses"] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Action failed"));
    } finally {
      setSubmitting(false);
    }
  };

  if (isLoading) return <p className="p-6 text-white/50">Loading property…</p>;
  if (isError || !house)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Property not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/admin/houses">Back</Link>
        </Button>
      </div>
    );

  const availableActions: Action[] =
    house.status === "PENDING"
      ? ["approve", "reject"]
      : house.status === "APPROVED"
      ? ["suspend"]
      : house.status === "SUSPENDED"
      ? ["restore", "approve"]
      : house.status === "REJECTED"
      ? ["approve"]
      : ["approve", "reject"];

  return (
    <div className="mx-auto max-w-5xl">
      <Link href="/admin/houses" className="text-sm text-white/40 hover:text-white">
        ← Homestay moderation
      </Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="font-display text-2xl font-bold text-white">{house.name}</h1>
            <span className={cn("rounded-full px-2.5 py-1 text-xs font-medium", STATUS_STYLES[house.status])}>
              {house.status}
            </span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-white/50">
            <MapPin className="h-3.5 w-3.5" /> {house.addressLine1 ? `${house.addressLine1}, ` : ""}
            {house.city}, {house.country} · {houseTypeLabel(house.houseType)}
          </p>
          <p className="mt-1 text-xs text-white/35">Partner ID: {house.partnerId}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          {availableActions.map((a) => (
            <Button
              key={a}
              size="sm"
              variant={ACTION_META[a].danger ? "outline" : "default"}
              className={ACTION_META[a].danger ? "border-red-500/40 text-red-300" : ""}
              onClick={() => openAction(a)}
            >
              {ACTION_META[a].label}
            </Button>
          ))}
        </div>
      </div>

      {house.moderationNote && (
        <div className="mt-4 rounded-xl border border-white/10 bg-white/5 px-4 py-3 text-sm text-white/70">
          <span className="font-medium text-white/90">Latest moderation note: </span>
          {house.moderationNote}
        </div>
      )}

      <div className="mt-6 grid gap-4 sm:grid-cols-4">
        <Stat label="Total bookings" value={String(stats.total)} />
        <Stat label="Active stays" value={String(stats.active)} />
        <Stat label="Revenue" value={formatInr(stats.revenue)} />
        <Stat label="Cancellations" value={String(stats.cancelled)} />
      </div>

      {house.images.length > 0 && (
        <section className="mt-8">
          <h2 className="text-sm font-semibold text-white">Images</h2>
          <div className="mt-3 grid grid-cols-3 gap-2 sm:grid-cols-5">
            {house.images.map((img) => (
              <div key={img.id} className="relative h-24 overflow-hidden rounded-lg border border-white/10">
                <Image src={img.url} alt={house.name} fill className="object-cover" unoptimized />
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="mt-8 grid gap-4 sm:grid-cols-4">
        <Stat label="Bedrooms" value={String(house.bedrooms)} />
        <Stat label="Bathrooms" value={String(house.bathrooms)} />
        <Stat label="Sleeps" value={String(house.maxGuests)} />
        <Stat label="Base / night" value={formatInr(Number(house.basePrice))} />
      </section>

      {house.amenities.length > 0 && (
        <section className="mt-8">
          <h2 className="text-sm font-semibold text-white">Amenities</h2>
          <div className="mt-2 flex flex-wrap gap-2">
            {house.amenities.map((a) => (
              <span key={a} className="rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs text-white/60">
                {a}
              </span>
            ))}
          </div>
        </section>
      )}

      {(house.checkInTime || house.cancellationPolicy || house.houseRules) && (
        <section className="mt-8 rounded-xl border border-white/8 bg-white/5 p-4 text-sm text-white/60">
          <h2 className="mb-2 text-sm font-semibold text-white">Policies</h2>
          {(house.checkInTime || house.checkOutTime) && (
            <p>Check-in {house.checkInTime ?? "—"} · Check-out {house.checkOutTime ?? "—"}</p>
          )}
          {Number(house.cleaningFee) > 0 && <p className="mt-1">Cleaning fee: {formatInr(Number(house.cleaningFee))}</p>}
          {Number(house.securityDeposit) > 0 && <p className="mt-1">Security deposit: {formatInr(Number(house.securityDeposit))}</p>}
          {house.cancellationPolicy && <p className="mt-1">Cancellation: {house.cancellationPolicy}</p>}
          {house.houseRules && <p className="mt-1">House rules: {house.houseRules}</p>}
        </section>
      )}

      <section className="mt-8">
        <h2 className="text-sm font-semibold text-white">Recent bookings ({bookings.length})</h2>
        {bookings.length === 0 ? (
          <p className="mt-2 text-sm text-white/40">No bookings yet.</p>
        ) : (
          <div className="mt-3 space-y-2">
            {bookings.slice(0, 8).map((b) => (
              <div key={b.id} className="flex items-center justify-between rounded-lg border border-white/8 bg-white/5 px-3 py-2 text-sm text-white/70">
                <span>
                  {b.checkIn} → {b.checkOut} · {b.guestCount} guest(s)
                </span>
                <span className="text-white/50">{b.status.replace("_", " ")} · {formatInr(Number(b.pricing?.total))}</span>
              </div>
            ))}
          </div>
        )}
      </section>

      <section className="mt-8">
        <h2 className="text-sm font-semibold text-white">Reviews ({reviews.length})</h2>
        {reviews.length === 0 ? (
          <p className="mt-2 text-sm text-white/40">No reviews yet.</p>
        ) : (
          <div className="mt-3 space-y-2">
            {reviews.map((rev) => (
              <div key={rev.id} className="rounded-xl border border-white/8 bg-white/5 p-3 text-sm">
                <div className="flex items-center gap-2">
                  <span className="flex items-center gap-1 font-medium text-white">
                    <Star className="h-3.5 w-3.5 text-amber-300" /> {rev.rating}
                  </span>
                  {rev.guestName && <span className="text-xs text-white/40">{rev.guestName}</span>}
                </div>
                {rev.comment && <p className="mt-1 text-white/60">{rev.comment}</p>}
              </div>
            ))}
          </div>
        )}
      </section>

      {action && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl border border-white/10 bg-[#111827] p-6">
            <h3 className="font-display text-lg font-semibold text-white">{ACTION_META[action].label}</h3>
            <p className="mt-2 text-sm text-white/50">
              Are you sure you want to {ACTION_META[action].verb} <span className="text-white">{house.name}</span>?
            </p>
            <label className="mt-4 block text-xs text-white/50">
              Note {ACTION_META[action].noteRequired ? "(required)" : "(optional)"}
            </label>
            <textarea
              className="mt-1 min-h-[80px] w-full rounded-xl border border-white/10 bg-white/5 px-3 py-2 text-sm text-white"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Visible to the partner"
            />
            <div className="mt-5 flex justify-end gap-3">
              <Button variant="outline" onClick={() => setAction(null)} disabled={submitting}>
                Cancel
              </Button>
              <Button
                className={ACTION_META[action].danger ? "bg-danger hover:bg-danger/90" : ""}
                onClick={runAction}
                disabled={submitting}
              >
                {submitting ? "Working…" : ACTION_META[action].label}
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
