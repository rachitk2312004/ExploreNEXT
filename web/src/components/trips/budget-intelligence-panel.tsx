"use client";

import { useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { AlertTriangle, TrendingDown } from "lucide-react";
import type { BudgetAnalysis } from "@/lib/api/trips";
import { AnimatedInr } from "@/components/trips/animated-inr";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";

interface BudgetIntelligencePanelProps {
  budget: BudgetAnalysis;
  onApplyOptimization?: (code: string) => void;
}

const CATEGORIES = [
  { key: "transportCost" as const, label: "Transport", emoji: "🚗" },
  { key: "stayCost" as const, label: "Stay", emoji: "🏨" },
  { key: "foodCost" as const, label: "Food", emoji: "🍽️" },
  { key: "entryFees" as const, label: "Activities", emoji: "🎟️" },
];

export function BudgetIntelligencePanel({ budget, onApplyOptimization }: BudgetIntelligencePanelProps) {
  const [applied, setApplied] = useState<string | null>(null);
  const buffer = budget.emergencyBuffer ?? Math.round(budget.budgetAmount * 0.1);
  const travelers = budget.travelerCount ?? 1;
  const over = !budget.withinBudget;
  const overAmount = Math.max(0, budget.totalCost - budget.budgetAmount);

  const displayBudget = applied
    ? {
        ...budget,
        totalCost: budget.totalCost - (budget.optimizationOptions?.find((o) => o.code === applied)?.estimatedSavings ?? 0),
        withinBudget: true,
        budgetRemaining: budget.budgetAmount - budget.totalCost,
      }
    : budget;

  const pct = Math.min(100, Math.round((displayBudget.totalCost / displayBudget.budgetAmount) * 100));

  return (
    <div className="card-tactile space-y-6 p-6">
      <h2 className="font-display text-xl font-semibold text-primary">Budget intelligence</h2>

      <p className="text-xs text-text-secondary leading-relaxed">
        Estimates use your travel style, ages (for rooms), and transport mode. Partner hotel & cab
        prices will replace these defaults when available.
      </p>

      {budget.perPersonCost != null && budget.perPersonCost > 0 && (
        <div className="rounded-[12px] border border-accent/25 bg-accent/8 px-4 py-3">
          <p className="text-sm font-medium text-primary">
            ~<AnimatedInr value={budget.perPersonCost} /> per person
          </p>
          <p className="mt-1 text-xs text-text-secondary">
            {travelers} traveler{travelers !== 1 ? "s" : ""}
            {budget.roomsRequired != null && budget.roomsRequired > 0
              ? ` · ${budget.roomsRequired} room${budget.roomsRequired !== 1 ? "s" : ""} planned`
              : ""}
          </p>
          {budget.stayPlanNote && (
            <p className="mt-1 text-xs text-text-secondary">Stay: {budget.stayPlanNote}</p>
          )}
          {budget.transportPlanNote && (
            <p className="mt-0.5 text-xs text-text-secondary">Transport: {budget.transportPlanNote}</p>
          )}
        </div>
      )}

      {over && !applied && (
        <div className="flex items-start gap-3 rounded-[12px] border border-danger/30 bg-danger/5 p-4">
          <AlertTriangle className="h-5 w-5 shrink-0 text-danger" />
          <p className="text-sm text-primary">
            Your trip is <strong>{formatInr(overAmount)}</strong> over budget
          </p>
        </div>
      )}

      <ul className="space-y-4">
        {CATEGORIES.map(({ key, label, emoji }) => {
          const amount = Number(displayBudget[key]) || 0;
          const rowPct = displayBudget.budgetAmount
            ? Math.min(100, Math.round((amount / displayBudget.budgetAmount) * 100))
            : 0;
          return (
            <li key={key}>
              <div className="mb-1 flex justify-between text-sm">
                <span className="text-text-secondary">
                  {emoji} {label}
                </span>
                <AnimatedInr value={amount} className="font-mono-data font-medium text-primary" />
              </div>
              <div className="h-2 overflow-hidden rounded-full bg-border">
                <motion.div
                  layout
                  className="h-full rounded-full bg-primary"
                  style={{ width: `${rowPct}%` }}
                  transition={{ duration: 0.4 }}
                />
              </div>
            </li>
          );
        })}
        <li>
          <div className="mb-1 flex justify-between text-sm">
            <span className="text-text-secondary">🔒 Buffer (10%)</span>
            <AnimatedInr value={buffer} className="font-mono-data font-medium text-primary" />
          </div>
          <div className="h-2 overflow-hidden rounded-full bg-border">
            <div className="h-full w-[10%] rounded-full bg-accent/60" />
          </div>
        </li>
      </ul>

      <motion.div layout className="border-t border-border pt-4">
        <div className="mb-2 flex justify-between text-sm font-medium">
          <span className="text-text-secondary">Total spent</span>
          <span className="font-mono-data text-primary">
            <AnimatedInr value={displayBudget.totalCost} /> / <AnimatedInr value={displayBudget.budgetAmount} />
          </span>
        </div>
        <div className="h-3 overflow-hidden rounded-full bg-border">
          <motion.div
            layout
            className={`h-full rounded-full ${displayBudget.withinBudget ? "bg-success" : "bg-warning"}`}
            style={{ width: `${pct}%` }}
          />
        </div>
      </motion.div>

      {over && budget.optimizationOptions && budget.optimizationOptions.length > 0 && (
        <AnimatePresence>
          <div className="space-y-3">
            <p className="text-sm font-medium text-primary">AI suggestions</p>
            {budget.optimizationOptions.slice(0, 3).map((opt, i) => (
              <motion.div
                key={opt.code ?? i}
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                className="rounded-[12px] border border-border bg-background p-4"
              >
                <div className="flex gap-3">
                  <TrendingDown className="h-5 w-5 shrink-0 text-accent" />
                  <div className="flex-1">
                    <p className="font-medium text-primary">{opt.title}</p>
                    <p className="mt-1 text-sm text-text-secondary">{opt.description}</p>
                    <p className="mt-2 text-xs font-medium text-accent">
                      Save ~{formatInr(opt.estimatedSavings)}
                    </p>
                    <Button
                      size="sm"
                      className="mt-3"
                      variant={applied === opt.code ? "outline" : "default"}
                      onClick={() => {
                        setApplied(opt.code ?? String(i));
                        onApplyOptimization?.(opt.code ?? String(i));
                      }}
                    >
                      {applied === opt.code ? "Applied" : "Apply this"}
                    </Button>
                  </div>
                </div>
              </motion.div>
            ))}
          </div>
        </AnimatePresence>
      )}
    </div>
  );
}
