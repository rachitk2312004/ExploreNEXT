"use client";

import { use, useMemo, useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import {
  adminApproveTaxi,
  adminGetTaxi,
  adminRejectTaxi,
  adminRestoreTaxi,
  adminSuspendTaxi,
  adminTaxiBookings,
  adminTaxiReviews,
  labelize,
  type TaxiBooking,
  type TaxiOperator,
} from "@/lib/api/taxis";
import type { PropertyStatus } from "@/lib/api/hotels";
import { MapPin, Star } from "lucide-react";

type Action = "approve" | "reject" | "suspend" | "restore";

const ACTION_META: Record<Action, { label: string; danger: boolean; noteRequired: boolean; verb: string }> = {
  approve: { label: "Approve operator", danger: false, noteRequired: false, verb: "approve" },
  reject: { label: "Reject operator", danger: true, noteRequired: true, verb: "reject" },
  suspend: { label: "Suspend operator", danger: true, noteRequired: false, verb: "suspend" },
  restore: { label: "Restore operator", danger: false, noteRequired: false, verb: "restore" },
};

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-white/60",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-white/8 bg-white/5 p-4">
      <p className="text-xs text-white/40">{label}</p>
      <p className="mt-1 text-lg font-semibold text-white">{value}</p>
    </div>
  );
}

export default function AdminTaxiDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [action, setAction] = useState<Action | null>(null);
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const { data: opRes, isLoading, isError, error } = useQuery({
    queryKey: ["admin-taxi", id],
    queryFn: () => adminGetTaxi(id),
    enabled: isAdmin,
    retry: false,
  });

  const { data: bookingsRes } = useQuery({
    queryKey: ["admin-taxi-bookings", id],
    queryFn: () => adminTaxiBookings(id, 0, 100),
    enabled: isAdmin,
  });

  const { data: reviewsRes } = useQuery({
    queryKey: ["admin-taxi-reviews", id],
    queryFn: () => adminTaxiReviews(id, 0, 20),
    enabled: isAdmin,
  });

  const operator: TaxiOperator | undefined = opRes?.data;
  const bookings: TaxiBooking[] = bookingsRes?.data?.content ?? [];
  const reviews = reviewsRes?.data?.content ?? [];

  const stats = useMemo(() => {
    const revenue = bookings
      .filter((b) => b.status === "RIDE_COMPLETED")
      .reduce((sum, b) => sum + Number(b.totalAmount ?? 0), 0);
    const cancelled = bookings.filter((b) => b.status === "CANCELLED" || b.status === "REFUNDED").length;
    return {
      total: bookings.length,
      revenue,
      cancelled,
      active: bookings.filter((b) => ["ACCEPTED", "DRIVER_ASSIGNED", "DRIVER_ARRIVING", "RIDE_STARTED"].includes(b.status)).length,
    };
  }, [bookings]);

  const runAction = async () => {
    if (!action) return;
    const meta = ACTION_META[action];
    if (meta.noteRequired && !note.trim()) {
      toast.error("A note is required for this action");
      return;
    }
    setSubmitting(true);
    try {
      if (action === "approve") await adminApproveTaxi(id, note.trim() || undefined);
      else if (action === "reject") await adminRejectTaxi(id, note.trim());
      else if (action === "suspend") await adminSuspendTaxi(id, note.trim() || undefined);
      else await adminRestoreTaxi(id, note.trim() || undefined);
      toast.success(`Operator ${meta.verb}d`);
      setAction(null);
      await qc.invalidateQueries({ queryKey: ["admin-taxi", id] });
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Action failed"));
    } finally {
      setSubmitting(false);
    }
  };

  if (isLoading) return <p className="p-6 text-white/50">Loading…</p>;
  if (isError || !operator)
    return (
      <div className="p-6">
        <p className="text-red-300">{getApiErrorMessage(error, "Operator not found")}</p>
        <Link href="/admin/taxis" className="mt-3 inline-block text-sm text-red-300">
          ← Back
        </Link>
      </div>
    );

  return (
    <div className="mx-auto max-w-5xl pb-12">
      <Link href="/admin/taxis" className="text-sm text-white/50 hover:text-white">
        ← Taxi moderation
      </Link>

      <div className="mt-4 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <h1 className="font-display text-2xl font-bold text-white">{operator.name}</h1>
            <span className={`rounded-full px-2.5 py-1 text-xs ${STATUS_STYLES[operator.status]}`}>{operator.status}</span>
          </div>
          <p className="mt-1 flex items-center gap-1 text-sm text-white/50">
            <MapPin className="h-3.5 w-3.5" /> {operator.baseCity}, {operator.country}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {operator.status === "PENDING" && (
            <>
              <Button size="sm" onClick={() => { setAction("approve"); setNote(""); }}>
                Approve
              </Button>
              <Button size="sm" className="bg-danger hover:bg-danger/90" onClick={() => { setAction("reject"); setNote(""); }}>
                Reject
              </Button>
            </>
          )}
          {operator.status === "APPROVED" && (
            <Button size="sm" className="bg-danger hover:bg-danger/90" onClick={() => { setAction("suspend"); setNote(""); }}>
              Suspend
            </Button>
          )}
          {operator.status === "SUSPENDED" && (
            <Button size="sm" onClick={() => { setAction("restore"); setNote(""); }}>
              Restore
            </Button>
          )}
        </div>
      </div>

      {operator.moderationNote && (
        <p className="mt-4 rounded-xl border border-white/10 bg-white/5 px-4 py-3 text-sm text-white/70">
          Moderation note: {operator.moderationNote}
        </p>
      )}

      <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Stat label="Vehicles" value={String(operator.vehicleCount)} />
        <Stat label="Drivers" value={String(operator.driverCount)} />
        <Stat label="Total rides" value={String(stats.total)} />
        <Stat label="Revenue" value={formatInr(stats.revenue)} />
        <Stat label="Active rides" value={String(stats.active)} />
        <Stat label="Cancelled" value={String(stats.cancelled)} />
        <Stat
          label="Rating"
          value={
            typeof operator.averageRating === "number" ? (
              `${operator.averageRating.toFixed(1)} (${operator.reviewCount})`
            ) : (
              "—"
            )
          }
        />
        <Stat label="Min fare" value={operator.minimumFare ? formatInr(operator.minimumFare) : "—"} />
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-2">
        <div className="rounded-xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-white">Business profile</h2>
          <dl className="mt-4 space-y-2 text-sm">
            {operator.gstNumber && (
              <div>
                <dt className="text-white/40">GST</dt>
                <dd className="text-white/80">{operator.gstNumber}</dd>
              </div>
            )}
            {operator.licenseNumber && (
              <div>
                <dt className="text-white/40">License</dt>
                <dd className="text-white/80">{operator.licenseNumber}</dd>
              </div>
            )}
            {operator.insuranceNumber && (
              <div>
                <dt className="text-white/40">Insurance</dt>
                <dd className="text-white/80">{operator.insuranceNumber}</dd>
              </div>
            )}
            {operator.operatingHours && (
              <div>
                <dt className="text-white/40">Hours</dt>
                <dd className="text-white/80">{operator.operatingHours}</dd>
              </div>
            )}
            {operator.operatingCities?.length > 0 && (
              <div>
                <dt className="text-white/40">Cities</dt>
                <dd className="text-white/80">{operator.operatingCities.join(", ")}</dd>
              </div>
            )}
          </dl>
        </div>

        <div className="rounded-xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-white">Recent reviews</h2>
          {reviews.length === 0 ? (
            <p className="mt-4 text-sm text-white/50">No reviews yet.</p>
          ) : (
            <ul className="mt-4 space-y-3">
              {reviews.slice(0, 5).map((r) => (
                <li key={r.id} className="text-sm">
                  <span className="flex items-center gap-1 font-medium text-amber-300">
                    <Star className="h-3.5 w-3.5" /> {r.rating}
                  </span>
                  {r.comment && <p className="mt-0.5 text-white/60">{r.comment}</p>}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>

      <div className="mt-8 rounded-xl border border-white/10 bg-white/5 p-5">
        <h2 className="font-semibold text-white">Recent rides</h2>
        {bookings.length === 0 ? (
          <p className="mt-4 text-sm text-white/50">No rides yet.</p>
        ) : (
          <div className="mt-4 space-y-2">
            {bookings.slice(0, 10).map((b) => (
              <div key={b.id} className="flex justify-between gap-2 rounded-lg bg-black/20 px-3 py-2 text-sm">
                <span className="text-white/80">
                  {labelize(b.serviceType)} · {b.pickupAddress}
                </span>
                <span className="text-white/50">{labelize(b.status)} · {formatInr(b.totalAmount)}</span>
              </div>
            ))}
          </div>
        )}
      </div>

      {action && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl border border-white/10 bg-[#1a1a1a] p-6">
            <h3 className="font-semibold text-white">{ACTION_META[action].label}</h3>
            <p className="mt-1 text-sm text-white/50">
              Confirm you want to {ACTION_META[action].verb} <strong>{operator.name}</strong>.
            </p>
            <textarea
              className="mt-4 min-h-[80px] w-full rounded-xl border border-white/10 bg-white/5 p-3 text-sm text-white"
              placeholder={ACTION_META[action].noteRequired ? "Reason (required)" : "Optional note"}
              value={note}
              onChange={(e) => setNote(e.target.value)}
            />
            <div className="mt-4 flex justify-end gap-2">
              <Button variant="ghost" onClick={() => setAction(null)}>
                Cancel
              </Button>
              <Button
                className={ACTION_META[action].danger ? "bg-danger hover:bg-danger/90" : ""}
                disabled={submitting}
                onClick={runAction}
              >
                {submitting ? "Working…" : "Confirm"}
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
