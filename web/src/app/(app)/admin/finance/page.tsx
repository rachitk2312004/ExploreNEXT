"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { formatInr } from "@/lib/trips/format";
import {
  getAdminFinanceDashboard,
  adminListSettlements,
  adminListPayouts,
  adminApproveSettlement,
  adminMarkSettlementPaid,
  adminApprovePayout,
  adminProcessPayout,
  type ReportingPeriod,
  SETTLEMENT_STATUS_LABEL,
} from "@/lib/api/finance";
import { Button } from "@/components/ui/button";
import { toast } from "sonner";
import { DollarSign, TrendingUp, Receipt, RefreshCw } from "lucide-react";

const PERIODS: { value: ReportingPeriod; label: string }[] = [
  { value: "DAILY", label: "Daily" },
  { value: "WEEKLY", label: "Weekly" },
  { value: "MONTHLY", label: "Monthly" },
  { value: "YEARLY", label: "Yearly" },
];

function Kpi({ label, value, icon: Icon }: { label: string; value: string; icon: React.ElementType }) {
  return (
    <div className="rounded-2xl border border-white/10 bg-white/5 p-4">
      <div className="flex items-center justify-between">
        <p className="text-xs text-text-secondary">{label}</p>
        <Icon className="h-4 w-4 text-text-muted" />
      </div>
      <p className="mt-2 text-2xl font-semibold text-text-primary">{value}</p>
    </div>
  );
}

export default function AdminFinancePage() {
  const [period, setPeriod] = useState<ReportingPeriod>("MONTHLY");
  const [tick, setTick] = useState(0);

  const { data: dash, isLoading } = useQuery({
    queryKey: ["admin-finance-dashboard", period, tick],
    queryFn: () => getAdminFinanceDashboard(period),
  });

  const { data: settlements, refetch: refetchSettlements } = useQuery({
    queryKey: ["admin-finance-settlements", tick],
    queryFn: () => adminListSettlements("PENDING", 0, 10),
  });

  const { data: payouts, refetch: refetchPayouts } = useQuery({
    queryKey: ["admin-finance-payouts", tick],
    queryFn: () => adminListPayouts("PENDING", 0, 10),
  });

  const d = dash?.data;

  async function approveSettlement(id: string) {
    try {
      await adminApproveSettlement(id);
      toast.success("Settlement approved");
      setTick((t) => t + 1);
      refetchSettlements();
    } catch {
      toast.error("Failed to approve settlement");
    }
  }

  async function markPaid(id: string) {
    try {
      await adminMarkSettlementPaid(id);
      toast.success("Settlement marked paid");
      setTick((t) => t + 1);
    } catch {
      toast.error("Failed to mark settlement paid");
    }
  }

  async function approvePayout(id: string) {
    try {
      await adminApprovePayout(id);
      await adminProcessPayout(id);
      toast.success("Payout processed");
      setTick((t) => t + 1);
      refetchPayouts();
    } catch {
      toast.error("Failed to process payout");
    }
  }

  return (
    <div>
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="font-mono-data text-xs font-semibold uppercase tracking-[0.2em] text-red-400">Finance</p>
          <h1 className="mt-1 font-display text-3xl font-bold text-white">Financial Dashboard</h1>
        </div>
        <div className="flex gap-2">
          {PERIODS.map((p) => (
            <button
              key={p.value}
              type="button"
              onClick={() => setPeriod(p.value)}
              className={`rounded-lg px-3 py-1.5 text-sm font-medium ${
                period === p.value ? "bg-[#D4A853] text-[#0A0E1A]" : "bg-white/5 text-white/50 hover:bg-white/10"
              }`}
            >
              {p.label}
            </button>
          ))}
        </div>
      </div>

      {isLoading && <p className="text-text-secondary">Loading…</p>}

      {d && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Kpi label="Revenue" value={formatInr(Number(d.revenue))} icon={DollarSign} />
          <Kpi label="Commission" value={formatInr(Number(d.commission))} icon={TrendingUp} />
          <Kpi label="Settlements" value={formatInr(Number(d.settlements))} icon={Receipt} />
          <Kpi label="Refunds" value={formatInr(Number(d.refunds))} icon={RefreshCw} />
          <Kpi label="Taxes (GST)" value={formatInr(Number(d.taxes))} icon={Receipt} />
          <Kpi label="Partner Earnings" value={formatInr(Number(d.partnerEarnings))} icon={DollarSign} />
        </div>
      )}

      <div className="mt-10 grid gap-8 lg:grid-cols-2">
        <section>
          <h2 className="mb-4 font-display text-lg font-semibold text-white">Pending Settlements</h2>
          <ul className="space-y-2">
            {(settlements?.data?.content ?? []).map((s) => (
              <li key={s.id} className="flex items-center justify-between rounded-xl border border-white/10 bg-white/5 px-4 py-3 text-sm">
                <div>
                  <p className="font-medium text-white">{s.settlementNumber}</p>
                  <p className="text-xs text-white/50">
                    {SETTLEMENT_STATUS_LABEL[s.status]} · {formatInr(Number(s.partnerEarnings))}
                  </p>
                </div>
                <div className="flex gap-2">
                  <Button size="sm" variant="outline" onClick={() => approveSettlement(s.id)}>Approve</Button>
                  <Button size="sm" onClick={() => markPaid(s.id)}>Mark Paid</Button>
                </div>
              </li>
            ))}
            {!settlements?.data?.content?.length && (
              <li className="text-sm text-white/40">No pending settlements</li>
            )}
          </ul>
        </section>

        <section>
          <h2 className="mb-4 font-display text-lg font-semibold text-white">Pending Payouts</h2>
          <ul className="space-y-2">
            {(payouts?.data?.content ?? []).map((p) => (
              <li key={p.id} className="flex items-center justify-between rounded-xl border border-white/10 bg-white/5 px-4 py-3 text-sm">
                <div>
                  <p className="font-medium text-white">{formatInr(Number(p.amount))}</p>
                  <p className="text-xs text-white/50">{p.status}</p>
                </div>
                <Button size="sm" onClick={() => approvePayout(p.id)}>Approve & Pay</Button>
              </li>
            ))}
            {!payouts?.data?.content?.length && (
              <li className="text-sm text-white/40">No pending payout requests</li>
            )}
          </ul>
        </section>
      </div>
    </div>
  );
}
