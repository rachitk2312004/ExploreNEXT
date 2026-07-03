"use client";

import { use, useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import {
  adminApproveBike,
  adminGetBike,
  adminListBikeReviews,
  adminRejectBike,
  adminRestoreBike,
  adminSuspendBike,
  type BikeOperator,
} from "@/lib/api/bikes";
import type { PropertyStatus } from "@/lib/api/hotels";
import { MapPin } from "lucide-react";

type Action = "approve" | "reject" | "suspend" | "restore";

const ACTION_META: Record<Action, { label: string; noteRequired: boolean; verb: string }> = {
  approve: { label: "Approve", noteRequired: false, verb: "approve" },
  reject: { label: "Reject", noteRequired: true, verb: "reject" },
  suspend: { label: "Suspend", noteRequired: false, verb: "suspend" },
  restore: { label: "Restore", noteRequired: false, verb: "restore" },
};

const STATUS_STYLES: Record<PropertyStatus, string> = {
  DRAFT: "bg-white/10 text-white/60",
  PENDING: "bg-amber-500/15 text-amber-300",
  APPROVED: "bg-emerald-500/15 text-emerald-300",
  REJECTED: "bg-red-500/15 text-red-300",
  SUSPENDED: "bg-red-500/15 text-red-300",
};

export default function AdminBikeDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [action, setAction] = useState<Action | null>(null);
  const [note, setNote] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const { data: opRes, isLoading, isError, error } = useQuery({
    queryKey: ["admin-bike", id],
    queryFn: () => adminGetBike(id),
    enabled: isAdmin,
    retry: false,
  });

  const { data: reviewsRes } = useQuery({
    queryKey: ["admin-bike-reviews", id],
    queryFn: () => adminListBikeReviews(id, 0, 20),
    enabled: isAdmin,
  });

  const operator: BikeOperator | undefined = opRes?.data;
  const reviews = reviewsRes?.data?.content ?? [];

  const runAction = async () => {
    if (!action) return;
    const meta = ACTION_META[action];
    if (meta.noteRequired && !note.trim()) {
      toast.error("A note is required");
      return;
    }
    setSubmitting(true);
    try {
      if (action === "approve") await adminApproveBike(id, note.trim() || undefined);
      else if (action === "reject") await adminRejectBike(id, note.trim());
      else if (action === "suspend") await adminSuspendBike(id, note.trim() || undefined);
      else await adminRestoreBike(id, note.trim() || undefined);
      toast.success(`Operator ${meta.verb}d`);
      setAction(null);
      await qc.invalidateQueries({ queryKey: ["admin-bike", id] });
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
        <p className="text-red-300">{getApiErrorMessage(error, "Not found")}</p>
        <Link href="/admin/bikes" className="mt-3 inline-block text-sm text-red-300">← Back</Link>
      </div>
    );

  return (
    <div className="mx-auto max-w-5xl pb-12">
      <Link href="/admin/bikes" className="text-sm text-white/50 hover:text-white">← Bike moderation</Link>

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
              <Button size="sm" onClick={() => setAction("approve")}>Approve</Button>
              <Button size="sm" variant="outline" onClick={() => setAction("reject")}>Reject</Button>
            </>
          )}
          {operator.status === "APPROVED" && (
            <Button size="sm" variant="outline" onClick={() => setAction("suspend")}>Suspend</Button>
          )}
          {operator.status === "SUSPENDED" && (
            <Button size="sm" onClick={() => setAction("restore")}>Restore</Button>
          )}
        </div>
      </div>

      <div className="mt-6 grid gap-3 sm:grid-cols-3">
        <div className="rounded-xl border border-white/8 bg-white/5 p-4">
          <p className="text-xs text-white/40">Fleet</p>
          <p className="mt-1 text-lg font-semibold text-white">{operator.bikeCount} bikes</p>
        </div>
        <div className="rounded-xl border border-white/8 bg-white/5 p-4">
          <p className="text-xs text-white/40">Full day rate</p>
          <p className="mt-1 text-lg font-semibold text-white">{formatInr(operator.fullDayRate)}</p>
        </div>
        <div className="rounded-xl border border-white/8 bg-white/5 p-4">
          <p className="text-xs text-white/40">Deposit</p>
          <p className="mt-1 text-lg font-semibold text-white">{formatInr(operator.depositAmount)}</p>
        </div>
      </div>

      {operator.description && (
        <p className="mt-6 rounded-xl border border-white/10 bg-white/5 p-4 text-sm text-white/70">{operator.description}</p>
      )}

      {reviews.length > 0 && (
        <div className="mt-6">
          <h2 className="font-semibold text-white">Reviews ({reviews.length})</h2>
          <div className="mt-3 space-y-2">
            {reviews.map((r) => (
              <div key={r.id} className="rounded-lg border border-white/10 bg-white/5 p-3 text-sm text-white/70">
                {r.rating}★ — {r.comment}
              </div>
            ))}
          </div>
        </div>
      )}

      {action && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl border border-white/10 bg-[#1a1a2e] p-6">
            <h3 className="font-semibold text-white">{ACTION_META[action].label}</h3>
            <textarea
              className="mt-4 min-h-[80px] w-full rounded-xl border border-white/10 bg-white/5 p-3 text-sm text-white"
              placeholder={ACTION_META[action].noteRequired ? "Note (required)" : "Note (optional)"}
              value={note}
              onChange={(e) => setNote(e.target.value)}
            />
            <div className="mt-4 flex gap-2">
              <Button onClick={runAction} disabled={submitting}>{submitting ? "…" : "Confirm"}</Button>
              <Button variant="outline" onClick={() => setAction(null)}>Cancel</Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
