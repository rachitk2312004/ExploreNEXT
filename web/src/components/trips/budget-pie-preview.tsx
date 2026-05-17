"use client";

import { useMemo } from "react";
import { motion } from "framer-motion";
import { formatInr } from "@/lib/trips/format";

interface Slice {
  label: string;
  emoji: string;
  pct: number;
  amount: number;
  color: string;
}

const COLORS = ["#1a3c5e", "#f4845f", "#2ecc71", "#f39c12", "#9b59b6"];

export function BudgetPiePreview({ totalBudget }: { totalBudget: number }) {
  const budget = Math.max(Number(totalBudget) || 0, 1);

  const slices: Slice[] = useMemo(() => {
    const transport = budget * 0.28;
    const stay = budget * 0.35;
    const food = budget * 0.18;
    const activities = budget * 0.12;
    const buffer = budget * 0.07;
    const raw = [
      { label: "Transport", emoji: "🚗", amount: transport },
      { label: "Stay", emoji: "🏨", amount: stay },
      { label: "Food", emoji: "🍽️", amount: food },
      { label: "Activities", emoji: "🎟️", amount: activities },
      { label: "Buffer", emoji: "🔒", amount: buffer },
    ];
    return raw.map((s, i) => ({
      ...s,
      pct: (s.amount / budget) * 100,
      color: COLORS[i % COLORS.length],
    }));
  }, [budget]);

  let cumulative = 0;
  const gradient = slices
    .map((s) => {
      const start = cumulative;
      cumulative += s.pct;
      return `${s.color} ${start}% ${cumulative}%`;
    })
    .join(", ");

  return (
    <div className="flex flex-col items-center gap-6 sm:flex-row sm:items-start">
      <motion.div
        key={budget}
        initial={{ scale: 0.9, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        className="relative h-40 w-40 shrink-0 rounded-full"
        style={{ background: `conic-gradient(${gradient})` }}
      >
        <div className="absolute inset-6 flex flex-col items-center justify-center rounded-full bg-surface text-center">
          <p className="text-xs text-text-secondary">Total</p>
          <p className="font-mono-data text-lg font-semibold text-primary">{formatInr(budget)}</p>
        </div>
      </motion.div>
      <ul className="flex-1 space-y-2 text-sm">
        {slices.map((s) => (
          <li key={s.label} className="flex items-center justify-between gap-4">
            <span className="flex items-center gap-2 text-text-secondary">
              <span className="h-2.5 w-2.5 rounded-full" style={{ background: s.color }} />
              {s.emoji} {s.label}
            </span>
            <span className="font-mono-data font-medium text-primary">{formatInr(s.amount)}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
