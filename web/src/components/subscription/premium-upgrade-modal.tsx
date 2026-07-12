"use client";

import Link from "next/link";
import { motion, AnimatePresence } from "framer-motion";
import { Lock, Sparkles, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { PREMIUM_INCLUDES, PREMIUM_PRICE } from "@/lib/constants/subscription";

interface PremiumUpgradeModalProps {
  open: boolean;
  onClose: () => void;
  title?: string;
  description?: string;
}

export function PremiumUpgradeModal({
  open,
  onClose,
  title = "Unlock AI Travel Planner",
  description = "Premium unlocks the smart trip planner (AI-assisted intent), day-by-day itineraries, budget breakdowns, and inventory-ranked recommendations.",
}: PremiumUpgradeModalProps) {
  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.button
            type="button"
            aria-label="Close"
            className="fixed inset-0 z-50 bg-primary-dark/50 backdrop-blur-sm"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
          />
          <motion.div
            role="dialog"
            aria-modal="true"
            className="fixed inset-x-4 top-[12%] z-50 mx-auto max-h-[80vh] max-w-lg overflow-y-auto rounded-[16px] border border-border bg-surface p-6 shadow-[var(--shadow-elevated)] sm:inset-x-auto"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 20 }}
          >
            <div className="flex items-start justify-between gap-4">
              <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-accent/15">
                <Sparkles className="h-6 w-6 text-accent" />
              </div>
              <button type="button" onClick={onClose} className="rounded-full p-2 hover:bg-background">
                <X className="h-5 w-5 text-text-secondary" />
              </button>
            </div>
            <h2 className="mt-4 font-display text-2xl font-semibold text-primary">{title}</h2>
            <p className="mt-2 text-sm text-text-secondary">{description}</p>
            <ul className="mt-5 space-y-2 text-sm text-text-secondary">
              {PREMIUM_INCLUDES.slice(0, 6).map((feature) => (
                <li key={feature} className="flex items-start gap-2">
                  <Lock className="mt-0.5 h-3.5 w-3.5 shrink-0 text-accent" />
                  <span>{feature}</span>
                </li>
              ))}
            </ul>
            <div className="mt-6 flex flex-col gap-3 sm:flex-row">
              <Button asChild className="flex-1">
                <Link href="/subscription">Upgrade to Premium — ₹{PREMIUM_PRICE}/month</Link>
              </Button>
              <Button type="button" variant="outline" onClick={onClose}>
                Not now
              </Button>
            </div>
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
