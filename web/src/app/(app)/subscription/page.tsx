"use client";

import { useCallback, useEffect, useState } from "react";
import {
  cancelSubscription,
  getSubscriptionDetail,
  type SubscriptionDetail,
} from "@/lib/api/users";
import { payForPremiumSubscription } from "@/lib/pay-subscription";
import { refreshAuthSession } from "@/lib/api/session";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";
import { PREMIUM_PRICE } from "@/lib/constants/subscription";
import { FeatureComparison } from "@/components/subscription/feature-comparison";
import { StickyUpgradeBar } from "@/components/subscription/sticky-upgrade-bar";
import { Button } from "@/components/ui/button";
import { toast } from "sonner";
import { cn } from "@/lib/utils";
import type { SubscriptionCheckoutState } from "@/lib/pay-subscription";

function formatDate(iso?: string) {
  if (!iso) return "—";
  try {
    return new Date(iso).toLocaleDateString(undefined, {
      year: "numeric",
      month: "short",
      day: "numeric",
    });
  } catch {
    return "—";
  }
}

function statusLabel(detail: SubscriptionDetail | null, premium: boolean): string {
  if (!detail) return premium ? "Premium active" : "Free";
  switch (detail.status) {
    case "ACTIVE":
      return "Premium active";
    case "CANCEL_AT_PERIOD_END":
      return "Cancellation scheduled";
    case "PENDING":
      return "Payment processing";
    case "PAST_DUE":
      return "Payment issue";
    case "CANCELLED":
    case "EXPIRED":
      return "Subscription ended";
    default:
      return premium ? "Premium active" : "Free";
  }
}

export default function SubscriptionPage() {
  const user = useAuthStore((s) => s.user);
  const setUser = useAuthStore((s) => s.setUser);
  const [detail, setDetail] = useState<SubscriptionDetail | null>(null);
  const premium = isPremiumUser(user, detail);
  const [checkoutState, setCheckoutState] = useState<SubscriptionCheckoutState>("idle");
  const [cancelling, setCancelling] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadDetail = useCallback(async () => {
    try {
      const res = await getSubscriptionDetail();
      if (res.data) setDetail(res.data);
    } catch {
      /* optional */
    }
  }, []);

  useEffect(() => {
    void loadDetail();
  }, [loadDetail, premium]);

  const upgrade = async () => {
    if (checkoutState === "creating" || checkoutState === "checkout" || checkoutState === "verifying") {
      return;
    }
    setError(null);
    setCheckoutState("creating");
    try {
      setCheckoutState("checkout");
      const refreshed = await payForPremiumSubscription();
      setCheckoutState("verifying");
      setUser(refreshed);
      setCheckoutState("success");
      toast.success("Welcome to Premium!");
      await loadDetail();
    } catch (e) {
      setCheckoutState("failed");
      const msg = e instanceof Error ? e.message : "Payment failed";
      if (!msg.toLowerCase().includes("cancel")) {
        setError(msg);
        toast.error(msg);
      }
    } finally {
      setTimeout(() => setCheckoutState("idle"), 500);
    }
  };

  const cancel = async () => {
    setCancelling(true);
    setError(null);
    try {
      const res = await cancelSubscription();
      if (res.data) setUser(res.data);
      const refreshed = await refreshAuthSession();
      if (refreshed) setUser(refreshed);
      toast.success("Premium will end at the close of your billing period");
      await loadDetail();
    } catch {
      toast.error("Could not cancel subscription. Try again or contact support.");
    } finally {
      setCancelling(false);
    }
  };

  const busy =
    checkoutState === "creating" ||
    checkoutState === "checkout" ||
    checkoutState === "verifying";

  return (
    <div className="pb-28">
      <p className="font-mono-data text-xs uppercase tracking-widest text-text-secondary">Plans</p>
      <h1 className="mt-1 font-display text-3xl font-semibold text-primary">Choose your journey</h1>
      <p className="mt-2 max-w-xl text-text-secondary">
        Magazine-clear comparison—no fine print. Upgrade when you&apos;re ready for the full AI travel stack.
      </p>

      <section className="mt-8 rounded-[14px] border border-border bg-surface p-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-xs uppercase tracking-wide text-text-secondary">Current plan</p>
            <p className="mt-1 font-display text-xl font-semibold text-primary">
              {premium || detail?.entitled ? "ExploreNEXT Premium" : "Free"}
            </p>
            <p className={cn("mt-1 text-sm", premium ? "text-success" : "text-text-secondary")}>
              {statusLabel(detail, premium)}
            </p>
          </div>
          <div className="text-right text-sm text-text-secondary">
            <p>
              <span className="font-mono-data font-semibold text-primary">₹{PREMIUM_PRICE}</span>/month
            </p>
            {(premium || detail?.entitled) && (
              <>
                <p className="mt-2">Period ends: {formatDate(detail?.currentPeriodEnd)}</p>
                {detail?.cancelAtPeriodEnd && (
                  <p className="mt-1 text-accent">Access until period end</p>
                )}
              </>
            )}
          </div>
        </div>

        {error && (
          <p className="mt-4 rounded-lg border border-danger/30 bg-danger/5 px-3 py-2 text-sm text-danger">
            {error}
          </p>
        )}

        {busy && (
          <p className="mt-4 text-sm text-text-secondary">
            {checkoutState === "creating" && "Preparing checkout…"}
            {checkoutState === "checkout" && "Complete payment in Razorpay…"}
            {checkoutState === "verifying" && "Verifying payment…"}
          </p>
        )}

        <div className="mt-4 flex flex-wrap gap-3">
          {!premium && !detail?.entitled && (
            <Button onClick={upgrade} disabled={busy}>
              {busy ? "Processing…" : `Go Premium — ₹${PREMIUM_PRICE}/mo`}
            </Button>
          )}
          {(premium || detail?.entitled) && detail?.cancelAtPeriodEnd !== true && detail?.razorpaySubscriptionId && (
            <Button variant="outline" onClick={cancel} disabled={cancelling}>
              {cancelling ? "Cancelling…" : "Cancel at period end"}
            </Button>
          )}
        </div>
      </section>

      <div className="mt-10">
        <FeatureComparison />
      </div>

      <section className="mt-12 rounded-[14px] border border-border bg-surface p-6">
        <div className="flex items-center gap-4">
          <div className="flex h-12 w-12 items-center justify-center rounded-full bg-accent/20 font-display text-lg font-semibold text-accent">
            R
          </div>
          <div>
            <p className="font-display text-lg italic text-primary">
              &ldquo;Saved ₹4,200 on my Manali trip&rdquo;
            </p>
            <p className="mt-1 text-sm text-text-secondary">Riya K. · Premium member</p>
          </div>
        </div>
      </section>

      {premium && (
        <p className="mt-8 text-center text-sm text-success">
          You&apos;re on Premium — all features unlocked.
        </p>
      )}

      <StickyUpgradeBar
        onUpgrade={upgrade}
        loading={busy}
        hidden={premium || detail?.entitled === true}
        label={busy ? "Processing…" : `Go Premium — ₹${PREMIUM_PRICE}/mo`}
      />
    </div>
  );
}
