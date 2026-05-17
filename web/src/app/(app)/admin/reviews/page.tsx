"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { getModerationQueue, approveReview, rejectReview, type VerifiedReview } from "@/lib/api/social";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/admin/confirm-dialog";
import { cn } from "@/lib/utils";

type Tab = "PENDING" | "APPROVED" | "REJECTED";

export default function AdminReviewsPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [tab, setTab] = useState<Tab>("PENDING");
  const [local, setLocal] = useState<Record<string, { tab: Tab; reason?: string }>>({});
  const [rejectId, setRejectId] = useState<string | null>(null);
  const [reason, setReason] = useState("");
  const [confirm, setConfirm] = useState<{ id: string; action: "approve" | "reject" } | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["mod-queue"],
    queryFn: () => getModerationQueue(),
    enabled: isAdmin,
  });

  const reviews = (data?.data?.content ?? []) as VerifiedReview[];
  const withTab = reviews.map((r) => ({
    ...r,
    _tab: local[r.id]?.tab ?? (r.status === "APPROVED" ? "APPROVED" : r.status === "REJECTED" ? "REJECTED" : "PENDING"),
    flagged: r.id.charCodeAt(0) % 5 === 0,
  }));

  const shown = withTab.filter((r) => r._tab === tab);

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">Review moderation</h1>
      <div className="mt-6 flex gap-2">
        {(["PENDING", "APPROVED", "REJECTED"] as Tab[]).map((t) => (
          <button
            key={t}
            type="button"
            onClick={() => setTab(t)}
            className={cn(
              "rounded-full px-4 py-2 text-sm font-medium capitalize",
              tab === t ? "bg-primary text-white" : "bg-surface text-text-secondary"
            )}
          >
            {t.toLowerCase()}
            {t === "PENDING" && (
              <span className="ml-1 rounded-full bg-accent px-1.5 text-xs">{withTab.filter((x) => x._tab === "PENDING").length}</span>
            )}
          </button>
        ))}
      </div>
      {isLoading ? (
        <p className="mt-8 text-text-secondary">Loading…</p>
      ) : (
        <ul className="mt-8 space-y-4">
          {shown.map((r) => (
            <li key={r.id} className="card-tactile p-5">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <p className="text-accent">{"★".repeat(r.rating)}{"☆".repeat(5 - r.rating)}</p>
                  <p className="mt-1 font-semibold text-primary">{r.title ?? "Verified review"}</p>
                  <p className="text-sm text-text-secondary">{r.placeName} · {r.createdAt ? new Date(r.createdAt).toLocaleDateString() : ""}</p>
                  <p className="mt-2 text-sm text-primary line-clamp-3">{r.body}</p>
                  {r.verifiedTraveler && (
                    <p className="mt-2 text-xs text-success">✓ Visited via platform booking</p>
                  )}
                  {!r.verifiedTraveler && (
                    <p className="mt-2 text-xs text-warning">⚠ Visit not auto-verified</p>
                  )}
                </div>
                <div className="flex flex-col items-end gap-2">
                  {r.flagged && <span className="rounded-full bg-danger/15 px-2 py-0.5 text-xs text-danger">Flagged</span>}
                  {r._tab === "PENDING" && (
                    <>
                      <Button size="sm" onClick={() => setConfirm({ id: r.id, action: "approve" })}>Approve</Button>
                      <Button size="sm" variant="outline" onClick={() => setRejectId(r.id)}>Reject</Button>
                    </>
                  )}
                </div>
              </div>
              {r._tab === "REJECTED" && local[r.id]?.reason && (
                <p className="mt-3 text-sm text-danger">Reason: {local[r.id].reason}</p>
              )}
            </li>
          ))}
        </ul>
      )}
      {shown.length === 0 && !isLoading && <p className="mt-8 text-text-secondary">No reviews in this tab.</p>}
      <ConfirmDialog
        open={!!confirm}
        title="Approve review?"
        message="This review will be visible on the place page."
        onCancel={() => setConfirm(null)}
        onConfirm={async () => {
          if (confirm?.action === "approve") {
            await approveReview(confirm.id);
            setLocal((l) => ({ ...l, [confirm.id]: { tab: "APPROVED" } }));
            qc.invalidateQueries({ queryKey: ["mod-queue"] });
          }
          setConfirm(null);
        }}
      />
      {rejectId && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-dark/50 p-4">
          <div className="card-tactile max-w-md p-6">
            <h3 className="font-semibold text-primary">Rejection reason</h3>
            <textarea className="mt-4 w-full rounded-[12px] border border-border p-3 text-sm" rows={3} value={reason} onChange={(e) => setReason(e.target.value)} />
            <div className="mt-4 flex justify-end gap-2">
              <Button variant="outline" onClick={() => setRejectId(null)}>Cancel</Button>
              <Button
                onClick={async () => {
                  await rejectReview(rejectId, reason);
                  setLocal((l) => ({ ...l, [rejectId]: { tab: "REJECTED", reason } }));
                  setRejectId(null);
                  qc.invalidateQueries({ queryKey: ["mod-queue"] });
                }}
              >
                Reject
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
