"use client";

import { formatInr } from "@/lib/trips/format";
import type { BudgetBreakdown } from "@/lib/api/planner";
import { BedDouble, Car, Map, Utensils, Receipt, Wallet } from "lucide-react";

export function PlannerBudgetCards({ budget }: { budget: BudgetBreakdown }) {
  const rows = [
    { label: "Accommodation", amount: budget.accommodation, icon: BedDouble },
    { label: "Transport", amount: budget.transport, icon: Car },
    { label: "Activities", amount: budget.activities, icon: Map },
    { label: "Food", amount: budget.food, icon: Utensils },
    { label: "Taxes & fees", amount: budget.taxesAndFees, icon: Receipt },
  ];

  return (
    <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
      <div className="rounded-xl border border-accent/30 bg-accent/5 p-4 sm:col-span-2 lg:col-span-1">
        <div className="flex items-center gap-2 text-sm text-text-secondary">
          <Wallet className="h-4 w-4" /> Total budget
        </div>
        <p className="mt-2 text-2xl font-semibold text-primary">{formatInr(budget.totalBudget)}</p>
      </div>
      {rows.map(({ label, amount, icon: Icon }) => (
        <div key={label} className="rounded-xl border border-border bg-surface/50 p-4">
          <div className="flex items-center gap-2 text-xs text-text-secondary">
            <Icon className="h-3.5 w-3.5" /> {label}
          </div>
          <p className="mt-2 text-lg font-semibold text-primary">{formatInr(amount)}</p>
        </div>
      ))}
    </div>
  );
}
