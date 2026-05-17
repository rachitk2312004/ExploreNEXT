"use client";

import { useState } from "react";
import { Lock, CreditCard, Smartphone, Building2, Wallet } from "lucide-react";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const METHODS = [
  { id: "upi", label: "UPI", icon: Smartphone },
  { id: "card", label: "Card", icon: CreditCard },
  { id: "netbanking", label: "Net Banking", icon: Building2 },
  { id: "wallet", label: "Wallet", icon: Wallet },
] as const;

export function PaymentCheckout({
  amount,
  breakdown,
  onPay,
  loading,
}: {
  amount: number;
  breakdown: { label: string; amount: number }[];
  onPay: (method: string) => void;
  loading?: boolean;
}) {
  const [method, setMethod] = useState("upi");

  return (
    <div className="card-tactile space-y-6 p-6">
      <h2 className="font-display text-xl font-semibold text-primary">Payment</h2>
      <ul className="space-y-2 border-b border-border pb-4 text-sm">
        {breakdown.map((row) => (
          <li key={row.label} className="flex justify-between text-text-secondary">
            <span>{row.label}</span>
            <span className="font-mono-data text-primary">{formatInr(row.amount)}</span>
          </li>
        ))}
        <li className="flex justify-between border-t border-border pt-3 font-semibold text-primary">
          <span>Amount due</span>
          <span className="font-mono-data text-lg">{formatInr(amount)}</span>
        </li>
      </ul>
      <div>
        <p className="mb-3 text-sm font-medium text-primary">Pay with Razorpay</p>
        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
          {METHODS.map((m) => (
            <button
              key={m.id}
              type="button"
              onClick={() => setMethod(m.id)}
              className={cn(
                "flex flex-col items-center gap-2 rounded-[12px] border p-3 text-xs font-medium transition-all",
                method === m.id ? "border-accent bg-accent/10 text-primary" : "border-border text-text-secondary"
              )}
            >
              <m.icon className="h-5 w-5" />
              {m.label}
            </button>
          ))}
        </div>
      </div>
      <Button size="lg" className="w-full gap-2" onClick={() => onPay(method)} disabled={loading}>
        <Lock className="h-4 w-4" />
        {loading ? "Processing…" : "Pay securely"}
      </Button>
      <p className="text-center text-xs text-text-secondary">256-bit encryption · Powered by Razorpay</p>
    </div>
  );
}
