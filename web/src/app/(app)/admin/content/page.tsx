"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { getReportsQueue, removePost } from "@/lib/api/social";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/admin/confirm-dialog";

export default function AdminContentPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [confirm, setConfirm] = useState<{ action: string; entityId: string } | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["reports-queue"],
    queryFn: () => getReportsQueue(),
    enabled: isAdmin,
  });

  const reports = data?.data?.content ?? [];

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">Social content moderation</h1>
      <p className="mt-1 text-text-secondary">Reported posts queue</p>
      {isLoading ? (
        <p className="mt-8 text-text-secondary">Loading…</p>
      ) : (
        <ul className="mt-8 space-y-4">
          {reports.map((r) => (
            <li key={r.id} className="card-tactile flex flex-wrap gap-4 p-5">
              <div className="flex h-24 w-24 shrink-0 items-center justify-center rounded-[12px] bg-border text-2xl">
                📷
              </div>
              <div className="min-w-0 flex-1">
                <p className="text-xs font-medium uppercase text-warning">{r.priority ?? "NORMAL"} report</p>
                <p className="mt-1 font-medium text-primary">{r.entityType} · {r.entityId.slice(0, 8)}</p>
                <p className="mt-2 text-sm text-text-secondary">{r.reason}</p>
                <p className="mt-1 text-xs text-text-secondary">
                  {r.createdAt ? new Date(r.createdAt).toLocaleString() : ""}
                </p>
              </div>
              <div className="flex flex-col gap-2">
                <Button size="sm" variant="outline" onClick={() => setConfirm({ action: "keep", entityId: r.entityId })}>
                  Keep post
                </Button>
                <Button size="sm" onClick={() => setConfirm({ action: "remove", entityId: r.entityId })}>
                  Remove post
                </Button>
                <Button size="sm" variant="outline" disabled title="Coming soon">
                  Warn user
                </Button>
                <Button size="sm" variant="outline" disabled title="Coming soon">
                  Suspend user
                </Button>
              </div>
            </li>
          ))}
        </ul>
      )}
      {reports.length === 0 && !isLoading && (
        <p className="mt-12 text-center text-text-secondary">No reported posts.</p>
      )}
      <ConfirmDialog
        open={!!confirm}
        title={confirm?.action === "remove" ? "Remove post?" : "Dismiss report?"}
        message={
          confirm?.action === "remove"
            ? "The post will be permanently removed from the feed."
            : "The report will be closed and the post stays live."
        }
        danger={confirm?.action === "remove"}
        onCancel={() => setConfirm(null)}
        onConfirm={async () => {
          if (confirm?.action === "remove") {
            await removePost(confirm.entityId);
          }
          qc.invalidateQueries({ queryKey: ["reports-queue"] });
          setConfirm(null);
        }}
      />
    </div>
  );
}
