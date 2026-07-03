"use client";

import Link from "next/link";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { getPartnerProfile, resubmitPartner } from "@/lib/api/bookings";
import { getCurrentUser } from "@/lib/api/users";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";

const STATUS_COPY: Record<string, { label: string; tone: string; message: string }> = {
  PENDING: {
    label: "Pending review",
    tone: "text-warning",
    message: "Your application has been submitted and is waiting for our team to review it.",
  },
  UNDER_REVIEW: {
    label: "Under review",
    tone: "text-warning",
    message: "Our team is actively reviewing your partner application. We'll notify you once a decision is made.",
  },
  APPROVED: {
    label: "Approved",
    tone: "text-success",
    message: "Your partner account is approved. You can now manage listings and bookings.",
  },
  REJECTED: {
    label: "Rejected",
    tone: "text-danger",
    message: "Your application was not approved. Review the note below, update your details, and resubmit.",
  },
  SUSPENDED: {
    label: "Suspended",
    tone: "text-danger",
    message: "Your partner account is suspended. Contact support for more information.",
  },
};

export default function PartnerPage() {
  const user = useAuthStore((s) => s.user);
  const setUser = useAuthStore((s) => s.setUser);
  const qc = useQueryClient();

  const hasOnboarded = Boolean(user?.bookingPartnerId);

  const { data, isLoading } = useQuery({
    queryKey: ["partner-profile"],
    queryFn: () => getPartnerProfile().then((r) => r.data),
    enabled: hasOnboarded,
  });

  const resubmit = useMutation({
    mutationFn: () => resubmitPartner(),
    onSuccess: async () => {
      qc.invalidateQueries({ queryKey: ["partner-profile"] });
      await getCurrentUser().then((me) => setUser(me.data)).catch(() => undefined);
    },
  });

  // PARTNER user who hasn't completed booking-service onboarding yet
  if (!hasOnboarded) {
    return (
      <div className="mx-auto max-w-lg">
        <h1 className="font-display text-2xl font-semibold text-primary">Complete your partner setup</h1>
        <p className="mt-2 text-text-secondary">
          Your account is ready. Complete the business onboarding to list your properties on Explore Next.
        </p>
        <Button asChild className="mt-6">
          <Link href="/partner/onboard">Start partner onboarding</Link>
        </Button>
      </div>
    );
  }

  const status = (data?.status as string) ?? user?.bookingPartnerStatus ?? "PENDING";
  const copy = STATUS_COPY[status] ?? STATUS_COPY.PENDING;
  const note = data?.latestNote ?? data?.rejectionReason;
  const canResubmit = status === "REJECTED" || status === "PENDING";

  return (
    <div className="mx-auto max-w-xl">
      <h1 className="font-display text-2xl font-semibold text-primary">Partner application</h1>
      <Card className="mt-6 space-y-3">
        <p className="text-text-secondary">
          Status: <span className={`font-semibold ${copy.tone}`}>{copy.label}</span>
        </p>
        <p className="text-sm text-text-secondary">{copy.message}</p>

        {note && (
          <div className="rounded-xl border border-border bg-surface px-4 py-3 text-sm">
            <p className="font-medium text-primary">Note from our team</p>
            <p className="mt-1 text-text-secondary">{note}</p>
          </div>
        )}

        {status === "APPROVED" && (
          <Link href="/partner/dashboard" className="inline-block link-accent hover:text-accent">
            Open partner dashboard →
          </Link>
        )}

        {canResubmit && (
          <div className="flex flex-wrap gap-2 pt-1">
            <Button asChild variant="outline">
              <Link href="/partner/onboard">Edit application</Link>
            </Button>
            <Button onClick={() => resubmit.mutate()} disabled={resubmit.isPending}>
              {resubmit.isPending ? "Resubmitting…" : "Resubmit for review"}
            </Button>
          </div>
        )}

        {resubmit.isError && (
          <p className="text-sm text-danger">Could not resubmit. Please try again.</p>
        )}
        {isLoading && <p className="text-sm text-text-secondary">Loading latest status…</p>}
      </Card>
    </div>
  );
}
