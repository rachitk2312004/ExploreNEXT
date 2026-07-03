"use client";

import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import {
  listAdminPartners,
  approvePartner,
  rejectPartner,
  suspendPartner,
  requestPartnerDocuments,
  type AdminPartnerTabStatus,
  type PartnerProfile,
} from "@/lib/api/bookings";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/admin/confirm-dialog";
import { partnerTypeLabel } from "@/lib/constants/partner";
import { cn } from "@/lib/utils";

type Tab = "PENDING" | "UNDER_REVIEW" | "ACTIVE" | "SUSPENDED";

const TAB_STATUS: Record<Tab, AdminPartnerTabStatus> = {
  PENDING: "PENDING",
  UNDER_REVIEW: "UNDER_REVIEW",
  ACTIVE: "APPROVED",
  SUSPENDED: "SUSPENDED",
};

const TAB_LABEL: Record<Tab, string> = {
  PENDING: "Applications",
  UNDER_REVIEW: "Under review",
  ACTIVE: "Active",
  SUSPENDED: "Suspended",
};

export default function AdminPartnersPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const qc = useQueryClient();
  const [tab, setTab] = useState<Tab>("PENDING");
  const [confirm, setConfirm] = useState<{ id: string; action: "approve" | "reject" | "suspend" | "request-docs" } | null>(null);
  const [rejectReason, setRejectReason] = useState("");
  const [suspendReason, setSuspendReason] = useState("");
  const [docsNote, setDocsNote] = useState("");
  const [actionError, setActionError] = useState<string | null>(null);

  const status = TAB_STATUS[tab];

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ["admin-partners", status],
    queryFn: () => listAdminPartners(status),
    enabled: isAdmin,
  });

  const partners = (data?.data?.content ?? []) as PartnerProfile[];

  const invalidatePartners = () => {
    qc.invalidateQueries({ queryKey: ["admin-partners"] });
  };

  const approve = useMutation({
    mutationFn: (id: string) => approvePartner(id),
    onSuccess: () => {
      invalidatePartners();
      setTab("ACTIVE");
      setActionError(null);
    },
    onError: () => setActionError("Could not approve partner. Is booking-service running?"),
  });

  const reject = useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => rejectPartner(id, reason),
    onSuccess: () => {
      invalidatePartners();
      setActionError(null);
    },
    onError: () => setActionError("Could not reject application."),
  });

  const suspend = useMutation({
    mutationFn: (id: string) => suspendPartner(id),
    onSuccess: () => {
      invalidatePartners();
      setTab("SUSPENDED");
      setActionError(null);
    },
    onError: () => setActionError("Could not suspend partner."),
  });

  const requestDocs = useMutation({
    mutationFn: ({ id, note }: { id: string; note: string }) => requestPartnerDocuments(id, note),
    onSuccess: () => {
      invalidatePartners();
      setActionError(null);
    },
    onError: () => setActionError("Could not send the document request."),
  });

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">Partner management</h1>
      {actionError && (
        <p className="mt-3 rounded-xl border border-danger/30 bg-danger/10 px-4 py-2 text-sm text-danger">
          {actionError}
        </p>
      )}
      {isError && (
        <p className="mt-3 rounded-xl border border-warning/30 bg-warning/10 px-4 py-2 text-sm text-primary">
          {(error as Error)?.message ?? "Could not load partners. Start booking-service on port 8083."}
        </p>
      )}
      <div className="mt-6 flex flex-wrap gap-2">
        {(["PENDING", "UNDER_REVIEW", "ACTIVE", "SUSPENDED"] as Tab[]).map((t) => (
          <button
            key={t}
            type="button"
            onClick={() => setTab(t)}
            className={cn(
              "rounded-full px-4 py-2 text-sm font-medium",
              tab === t ? "bg-primary text-white" : "bg-surface text-text-secondary"
            )}
          >
            {TAB_LABEL[t]}
          </button>
        ))}
      </div>
      {(tab === "PENDING" || tab === "UNDER_REVIEW") && (
        <ul className="mt-8 space-y-4">
          {partners.map((p) => (
            <li key={p.id} className="card-tactile p-5">
              <p className="font-semibold text-primary">{p.businessName}</p>
              <p className="text-sm text-text-secondary">
                {partnerTypeLabel(p.partnerType)} · {p.city ?? "—"}
                {p.state ? `, ${p.state}` : ""}
              </p>
              <p className="mt-1 text-xs text-text-secondary">{p.contactEmail}</p>
              {p.latestNote && (
                <p className="mt-2 text-xs text-text-secondary">
                  <span className="font-medium text-primary">Last note:</span> {p.latestNote}
                </p>
              )}
              <div className="mt-4 flex flex-wrap gap-2">
                <Button
                  size="sm"
                  disabled={approve.isPending}
                  onClick={() => setConfirm({ id: p.id, action: "approve" })}
                >
                  Approve
                </Button>
                <Button size="sm" variant="outline" onClick={() => setConfirm({ id: p.id, action: "reject" })}>
                  Reject
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => setConfirm({ id: p.id, action: "request-docs" })}
                >
                  Request documents
                </Button>
              </div>
            </li>
          ))}
        </ul>
      )}
      {tab !== "PENDING" && tab !== "UNDER_REVIEW" && (
        <div className="mt-8 overflow-x-auto rounded-[14px] border border-border">
          <table className="w-full text-sm">
            <thead className="bg-background text-left text-text-secondary">
              <tr>
                <th className="p-3">Business</th>
                <th className="p-3">Type</th>
                <th className="p-3">Location</th>
                <th className="p-3">Contact</th>
                <th className="p-3">Status</th>
                <th className="p-3">Actions</th>
              </tr>
            </thead>
            <tbody>
              {partners.map((p) => (
                <tr key={p.id} className="border-t border-border">
                  <td className="p-3 font-medium text-primary">{p.businessName}</td>
                  <td className="p-3">{partnerTypeLabel(p.partnerType)}</td>
                  <td className="p-3 text-text-secondary">
                    {[p.city, p.state].filter(Boolean).join(", ") || "—"}
                  </td>
                  <td className="p-3 text-text-secondary">{p.contactEmail ?? "—"}</td>
                  <td className="p-3 capitalize">{String(p.status).toLowerCase()}</td>
                  <td className="p-3">
                    {tab === "ACTIVE" && (
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => setConfirm({ id: p.id, action: "suspend" })}
                      >
                        Suspend
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {partners.length === 0 && !isLoading && (
        <p className="mt-8 text-text-secondary">No partners in this tab.</p>
      )}
      {isLoading && <p className="mt-8 text-text-secondary">Loading…</p>}

      <ConfirmDialog
        open={!!confirm && confirm.action === "approve"}
        title="Approve partner?"
        message="They can list inventory and receive bookings after approval."
        onCancel={() => setConfirm(null)}
        onConfirm={() => {
          if (confirm?.action === "approve") {
            approve.mutate(confirm.id);
          }
          setConfirm(null);
        }}
      />

      {confirm?.action === "reject" && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-dark/50 p-4">
          <div className="card-tactile max-w-md p-6">
            <h3 className="font-semibold text-primary">Reject application?</h3>
            <textarea
              className="mt-4 w-full rounded-[12px] border border-border bg-surface p-3 text-sm"
              placeholder="Reason (optional, shown to partner)"
              value={rejectReason}
              onChange={(e) => setRejectReason(e.target.value)}
            />
            <div className="mt-4 flex justify-end gap-2">
              <Button variant="outline" onClick={() => { setConfirm(null); setRejectReason(""); }}>
                Cancel
              </Button>
              <Button
                disabled={reject.isPending}
                onClick={() => {
                  if (confirm) {
                    reject.mutate({
                      id: confirm.id,
                      reason: rejectReason.trim() || "Application not approved at this time.",
                    });
                  }
                  setConfirm(null);
                  setRejectReason("");
                }}
              >
                Reject
              </Button>
            </div>
          </div>
        </div>
      )}

      {confirm?.action === "suspend" && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-dark/50 p-4">
          <div className="card-tactile max-w-md p-6">
            <h3 className="font-semibold text-primary">Suspend partner</h3>
            <textarea
              className="mt-4 w-full rounded-[12px] border border-border bg-surface p-3 text-sm"
              placeholder="Reason (for your records)"
              value={suspendReason}
              onChange={(e) => setSuspendReason(e.target.value)}
            />
            <div className="mt-4 flex justify-end gap-2">
              <Button variant="outline" onClick={() => { setConfirm(null); setSuspendReason(""); }}>
                Cancel
              </Button>
              <Button
                disabled={suspend.isPending}
                onClick={() => {
                  if (confirm) suspend.mutate(confirm.id);
                  setConfirm(null);
                  setSuspendReason("");
                }}
              >
                Suspend
              </Button>
            </div>
          </div>
        </div>
      )}

      {confirm?.action === "request-docs" && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-dark/50 p-4">
          <div className="card-tactile max-w-md p-6">
            <h3 className="font-semibold text-primary">Request additional documents</h3>
            <p className="mt-1 text-sm text-text-secondary">
              The partner is notified and asked to update their application.
            </p>
            <textarea
              className="mt-4 w-full rounded-[12px] border border-border bg-surface p-3 text-sm"
              placeholder="What's needed? (e.g. Upload a valid GST certificate)"
              value={docsNote}
              onChange={(e) => setDocsNote(e.target.value)}
            />
            <div className="mt-4 flex justify-end gap-2">
              <Button variant="outline" onClick={() => { setConfirm(null); setDocsNote(""); }}>
                Cancel
              </Button>
              <Button
                disabled={requestDocs.isPending || !docsNote.trim()}
                onClick={() => {
                  if (confirm && docsNote.trim()) {
                    requestDocs.mutate({ id: confirm.id, note: docsNote.trim() });
                  }
                  setConfirm(null);
                  setDocsNote("");
                }}
              >
                Send request
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
