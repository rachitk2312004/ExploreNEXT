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
  adminApproveHostel,
  adminGetHostel,
  adminHostelBookings,
  adminHostelReviews,
  adminRejectHostel,
  adminRestoreHostel,
  adminSuspendHostel,
  type Hostel,
  type HostelBooking,
} from "@/lib/api/hostels";
import type { PropertyStatus } from "@/lib/api/hotels";
import { MapPin, Star } from "lucide-react";

type Action = "approve" | "reject" | "suspend" | "restore";

const ACTION_META: Record<Action, { label: string; danger: boolean; noteRequired: boolean; verb: string }> = {
  approve: { label: "Approve hostel", danger: false, noteRequired: false, verb: "approve" },
  reject: { label: "Reject hostel", danger: true, noteRequired: true, verb: "reject" },
  suspend: { label: "Suspend hostel", danger: true, noteRequired: false, verb: "suspend" },
  restore: { label: "Restore hostel", danger: false, noteRequired: false, verb: "restore" },
};

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-white/60",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

const REVENUE_EXCLUDED = new Set(["CANCELLED", "EXPIRED", "REFUNDED"]);

function unitLabel(b: HostelBooking) {
  if (b.bookingType === "PRIVATE_ROOM") return `${b.privateRoomName ?? "Private room"} · ${b.roomsCount} room(s)`;
  return `${b.dormName ?? "Dorm"} · ${b.bedsCount} bed(s)`;
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-white/8 bg-white/5 p-4">
      <p className="text-xs text-white/40">{label}</p>
      <p className="mt-1 text-lg font-semibold text-white">{value}</p>
    </div>
  );
}

export default function AdminHostelDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [action, setAction] = useState<Action | null>(null);
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const { data: hostelRes, isLoading, isError, error } = useQuery({
    queryKey: ["admin-hostel", id],
    queryFn: () => adminGetHostel(id),
    enabled: isAdmin,
    retry: false,
  });

  const { data: bookingsRes } = useQuery({
    queryKey: ["admin-hostel-bookings", id],
    queryFn: () => adminHostelBookings(id, 0, 100),
    enabled: isAdmin,
  });

  const { data: reviewsRes } = useQuery({
    queryKey: ["admin-hostel-reviews", id],
    queryFn: () => adminHostelReviews(id, 0, 20),
    enabled: isAdmin,
  });

  const hostel: Hostel | undefined = hostelRes?.data;
  const bookings: HostelBooking[] = bookingsRes?.data?.content ?? [];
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
      if (action === "approve") await adminApproveHostel(id, note.trim() || undefined);
      else if (action === "reject") await adminRejectHostel(id, note.trim());
      else if (action === "suspend") await adminSuspendHostel(id, note.trim() || undefined);
      else await adminRestoreHostel(id, note.trim() || undefined);
      toast.success(`Hostel ${meta.verb}d`);
      setAction(null);
      await qc.invalidateQueries({ queryKey: ["admin-hostel", id] });
      await qc.invalidateQueries({ queryKey: ["admin-hostels"] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Action failed"));
    } finally {
      setSubmitting(false);
    }
  };

  if (isLoading) return <p className="p-6 text-white/50">Loading hostel…</p>;
  if (isError || !hostel)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Hostel not found")}</p>
        <Button asChild variant="outline" className="mt-4">
          <Link href="/admin/hostels">Back</Link>
        </Button>
      </div>
    );

  const availableActions: Action[] =
    hostel.status === "PENDING"
      ? ["approve", "reject"]
      : hostel.status === "APPROVED"
      ? ["suspend"]
      : hostel.status === "SUSPENDED"
      ? ["restore", "approve"]
      : hostel.status === "REJECTED"
      ? ["approve"]
      : ["approve", "reject"];

  return (
    <div className="mx-auto max-w-5xl">
      <Link href="/admin/hostels" className="text-sm text-white/40 hover:text-white">
        ← Hostel moderation
      </Link>

      <div className="mt-3 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="font-display text-2xl font-bold text-white">{hostel.name}</h1>
            <span className={cn("rounded-full px-2.5 py-1 text-xs font-medium", STATUS_STYLES[hostel.status])}>
              {hostel.status}
            </span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-white/50">
            <MapPin className="h-3.5 w-3.5" /> {hostel.addressLine1 ? `${hostel.addressLine1}, ` : ""}
            {hostel.city}, {hostel.country} · {hostel.genderPolicy}
          </p>
          <p className="mt-1 text-xs text-white/35">Partner ID: {hostel.partnerId}</p>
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

      {hostel.moderationNote && (
        <div className="mt-4 rounded-xl border border-white/10 bg-white/5 px-4 py-3 text-sm text-white/70">
          <span className="font-medium text-white/90">Latest moderation note: </span>
          {hostel.moderationNote}
        </div>
      )}

      <div className="mt-6 grid gap-4 sm:grid-cols-4">
        <Stat label="Total bookings" value={String(stats.total)} />
        <Stat label="Active stays" value={String(stats.active)} />
        <Stat label="Revenue" value={formatInr(stats.revenue)} />
        <Stat label="Cancellations" value={String(stats.cancelled)} />
      </div>

      {hostel.images.length > 0 && (
        <section className="mt-8">
          <h2 className="text-sm font-semibold text-white">Images</h2>
          <div className="mt-3 grid grid-cols-3 gap-2 sm:grid-cols-5">
            {hostel.images.map((img) => (
              <div key={img.id} className="relative h-24 overflow-hidden rounded-lg border border-white/10">
                <Image src={img.url} alt={hostel.name} fill className="object-cover" unoptimized />
              </div>
            ))}
          </div>
        </section>
      )}

      {hostel.amenities.length > 0 && (
        <section className="mt-8">
          <h2 className="text-sm font-semibold text-white">Amenities</h2>
          <div className="mt-2 flex flex-wrap gap-2">
            {hostel.amenities.map((a) => (
              <span key={a} className="rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs text-white/60">
                {a}
              </span>
            ))}
          </div>
        </section>
      )}

      {(hostel.checkInTime || hostel.cancellationPolicy || hostel.houseRules) && (
        <section className="mt-8 rounded-xl border border-white/8 bg-white/5 p-4 text-sm text-white/60">
          <h2 className="mb-2 text-sm font-semibold text-white">Policies</h2>
          {(hostel.checkInTime || hostel.checkOutTime) && (
            <p>Check-in {hostel.checkInTime ?? "—"} · Check-out {hostel.checkOutTime ?? "—"}</p>
          )}
          {hostel.cancellationPolicy && <p className="mt-1">Cancellation: {hostel.cancellationPolicy}</p>}
          {hostel.houseRules && <p className="mt-1">House rules: {hostel.houseRules}</p>}
        </section>
      )}

      <section className="mt-8">
        <h2 className="text-sm font-semibold text-white">Dorm inventory ({hostel.dorms.length})</h2>
        <div className="mt-3 overflow-x-auto rounded-xl border border-white/8">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-white/8 text-left text-xs uppercase tracking-wide text-white/40">
                <th className="px-3 py-2">Dorm</th>
                <th className="px-3 py-2">Gender</th>
                <th className="px-3 py-2">Beds</th>
                <th className="px-3 py-2">Price/bed</th>
                <th className="px-3 py-2">Visible</th>
              </tr>
            </thead>
            <tbody>
              {hostel.dorms.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-3 py-4 text-center text-white/40">No dorms.</td>
                </tr>
              ) : (
                hostel.dorms.map((d) => (
                  <tr key={d.id} className="border-b border-white/5 text-white/75">
                    <td className="px-3 py-2">{d.name}</td>
                    <td className="px-3 py-2">{d.genderPolicy}</td>
                    <td className="px-3 py-2">{d.bedCount}</td>
                    <td className="px-3 py-2">{formatInr(Number(d.pricePerBed))}</td>
                    <td className="px-3 py-2">{d.visible ? "Yes" : "No"}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="mt-8">
        <h2 className="text-sm font-semibold text-white">Private rooms ({hostel.privateRooms.length})</h2>
        <div className="mt-3 overflow-x-auto rounded-xl border border-white/8">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-white/8 text-left text-xs uppercase tracking-wide text-white/40">
                <th className="px-3 py-2">Room</th>
                <th className="px-3 py-2">Type</th>
                <th className="px-3 py-2">Qty</th>
                <th className="px-3 py-2">Base price</th>
                <th className="px-3 py-2">Visible</th>
              </tr>
            </thead>
            <tbody>
              {hostel.privateRooms.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-3 py-4 text-center text-white/40">No private rooms.</td>
                </tr>
              ) : (
                hostel.privateRooms.map((r) => (
                  <tr key={r.id} className="border-b border-white/5 text-white/75">
                    <td className="px-3 py-2">{r.name}</td>
                    <td className="px-3 py-2">{r.roomType}</td>
                    <td className="px-3 py-2">{r.quantity}</td>
                    <td className="px-3 py-2">{formatInr(Number(r.basePrice))}</td>
                    <td className="px-3 py-2">{r.visible ? "Yes" : "No"}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="mt-8">
        <h2 className="text-sm font-semibold text-white">Recent bookings ({bookings.length})</h2>
        {bookings.length === 0 ? (
          <p className="mt-2 text-sm text-white/40">No bookings yet.</p>
        ) : (
          <div className="mt-3 space-y-2">
            {bookings.slice(0, 8).map((b) => (
              <div key={b.id} className="flex items-center justify-between rounded-lg border border-white/8 bg-white/5 px-3 py-2 text-sm text-white/70">
                <span>
                  {unitLabel(b)} · {b.checkIn} → {b.checkOut}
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
              Are you sure you want to {ACTION_META[action].verb} <span className="text-white">{hostel.name}</span>?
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
