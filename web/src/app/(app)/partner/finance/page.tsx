"use client";

import Link from "next/link";
import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { formatInr } from "@/lib/trips/format";
import {
  getPartnerFinanceDashboard,
  getPartnerWallet,
  getPartnerWalletTransactions,
  requestPayout,
  type ReportingPeriod,
} from "@/lib/api/finance";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { toast } from "sonner";
import { Wallet, TrendingUp, Clock, ArrowDownToLine } from "lucide-react";

function Kpi({ label, value, icon: Icon }: { label: string; value: string; icon: React.ElementType }) {
  return (
    <div className="rounded-2xl border border-border bg-surface/50 p-4">
      <div className="flex items-center justify-between">
        <p className="text-xs text-text-secondary">{label}</p>
        <Icon className="h-4 w-4 text-text-muted" />
      </div>
      <p className="mt-2 text-2xl font-semibold text-text-primary">{value}</p>
    </div>
  );
}

export default function PartnerFinancePage() {
  const [period, setPeriod] = useState<ReportingPeriod>("MONTHLY");
  const [payoutAmount, setPayoutAmount] = useState("");
  const [tick, setTick] = useState(0);

  const { data: dash } = useQuery({
    queryKey: ["partner-finance-dashboard", period, tick],
    queryFn: () => getPartnerFinanceDashboard(period),
  });

  const { data: wallet } = useQuery({
    queryKey: ["partner-wallet", tick],
    queryFn: () => getPartnerWallet(),
  });

  const { data: txns } = useQuery({
    queryKey: ["partner-wallet-txns", tick],
    queryFn: () => getPartnerWalletTransactions(0, 15),
  });

  const d = dash?.data;
  const w = wallet?.data;

  async function handlePayout() {
    const amt = Number(payoutAmount);
    if (!amt || amt <= 0) {
      toast.error("Enter a valid amount");
      return;
    }
    try {
      await requestPayout(amt);
      toast.success("Payout requested");
      setPayoutAmount("");
      setTick((t) => t + 1);
    } catch {
      toast.error("Payout request failed");
    }
  }

  return (
    <div className="mx-auto max-w-4xl pb-10">
      <Link href="/partner/dashboard" className="text-sm link-accent">← Dashboard</Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Finance</h1>

      <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Kpi label="Gross earnings" value={formatInr(Number(d?.grossEarnings ?? 0))} icon={TrendingUp} />
        <Kpi label="Pending settlements" value={formatInr(Number(d?.pendingSettlements ?? 0))} icon={Clock} />
        <Kpi label="Withdrawable" value={formatInr(Number(w?.withdrawableBalance ?? 0))} icon={Wallet} />
        <Kpi label="Platform fees" value={formatInr(Number(d?.platformFees ?? 0))} icon={ArrowDownToLine} />
      </div>

      <div className="mt-8 rounded-2xl border border-border bg-surface/50 p-6">
        <h2 className="font-display text-lg font-semibold text-primary">Request withdrawal</h2>
        <p className="mt-1 text-sm text-text-secondary">
          Available: {formatInr(Number(w?.withdrawableBalance ?? 0))}
        </p>
        <div className="mt-4 flex gap-3">
          <Input
            type="number"
            placeholder="Amount (INR)"
            value={payoutAmount}
            onChange={(e) => setPayoutAmount(e.target.value)}
            className="max-w-xs"
          />
          <Button onClick={handlePayout}>Request payout</Button>
        </div>
      </div>

      <div className="mt-10">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="font-display text-lg font-semibold text-primary">Wallet transactions</h2>
          <div className="flex gap-2 text-xs">
            {(["DAILY", "WEEKLY", "MONTHLY", "YEARLY"] as ReportingPeriod[]).map((p) => (
              <button
                key={p}
                type="button"
                onClick={() => setPeriod(p)}
                className={`rounded px-2 py-1 ${period === p ? "bg-primary text-white" : "text-text-secondary"}`}
              >
                {p}
              </button>
            ))}
          </div>
        </div>
        <ul className="space-y-2">
          {(txns?.data?.content ?? []).map((t) => (
            <li key={t.id} className="rounded-lg border border-border px-4 py-3 text-sm">
              <div className="flex justify-between">
                <span className="font-medium text-primary">{t.description ?? t.type}</span>
                <span className="font-mono-data">{formatInr(Number(t.amount))}</span>
              </div>
              <p className="mt-1 text-xs text-text-secondary">
                {t.type} · {new Date(t.createdAt).toLocaleString()}
              </p>
            </li>
          ))}
          {!txns?.data?.content?.length && (
            <li className="text-sm text-text-secondary">No transactions yet</li>
          )}
        </ul>
      </div>

      <div className="mt-8 flex flex-wrap gap-4 text-sm">
        <Link href="/partner/finance/invoices" className="link-accent">Invoices →</Link>
        <Link href="/partner/finance/settlements" className="link-accent">Settlements →</Link>
        <Link href="/partner/finance/payouts" className="link-accent">Payout history →</Link>
      </div>
    </div>
  );
}
