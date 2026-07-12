"use client";

import { Button } from "@/components/ui/button";
import { PREMIUM_PRICE } from "@/lib/constants/subscription";

interface StickyUpgradeBarProps {
  onUpgrade: () => void;
  loading?: boolean;
  hidden?: boolean;
  label?: string;
}

export function StickyUpgradeBar({ onUpgrade, loading, hidden, label }: StickyUpgradeBarProps) {
  if (hidden) return null;

  return (
    <div className="fixed inset-x-0 bottom-0 z-40 border-t border-border bg-surface/95 px-4 py-4 backdrop-blur-md">
      <div className="mx-auto flex max-w-3xl items-center justify-between gap-4">
        <div>
          <p className="font-display text-sm font-semibold text-primary">Upgrade Now</p>
          <p className="text-xs text-text-secondary">Unlock all features — ₹{PREMIUM_PRICE}/month</p>
        </div>
        <Button onClick={onUpgrade} disabled={loading} className="shrink-0">
          {label ?? (loading ? "Upgrading…" : "Upgrade Now")}
        </Button>
      </div>
    </div>
  );
}
