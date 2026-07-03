"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { KpiCard } from "@/components/partner/kpi-card";
import { getPartnerEarnings } from "@/lib/api/partner";
import { formatInr } from "@/lib/trips/format";
import { DollarSign, Clock, CheckCircle2 } from "lucide-react";

export default function PartnerEarningsPage() {
  const { data, isLoading, isError } = useQuery({
    queryKey: ["partner-earnings"],
    queryFn: () => getPartnerEarnings(),
  });

  const e = data?.data;

  return (
    <div className="mx-auto max-w-4xl pb-10">
      <Link href="/partner/dashboard" className="text-sm link-accent">
        ← Dashboard
      </Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Earnings</h1>
      {isLoading && <p className="mt-8 text-text-secondary">Loading earnings…</p>}
      {isError && <p className="mt-8 text-danger">Failed to load earnings.</p>}
      {e && (
        <>
          <div className="mt-8 grid gap-4 sm:grid-cols-3">
            <KpiCard label="Total earnings" value={formatInr(Number(e.totalEarnings))} icon={DollarSign} />
            <KpiCard label="Pending payouts" value={formatInr(Number(e.pendingPayouts))} icon={Clock} />
            <KpiCard label="Completed payouts" value={formatInr(Number(e.completedPayouts))} icon={CheckCircle2} />
          </div>
          <div className="mt-10">
            <h2 className="mb-4 font-display text-lg font-semibold text-primary">Monthly breakdown</h2>
            <ul className="space-y-2">
              {e.monthlyBreakdown?.length ? (
                e.monthlyBreakdown.map((m) => (
                  <li key={m.month} className="flex justify-between rounded-lg border border-border px-4 py-2 text-sm">
                    <span>{m.month}</span>
                    <span className="font-mono-data">{formatInr(Number(m.amount))}</span>
                  </li>
                ))
              ) : (
                <li className="text-text-secondary">No earnings recorded yet.</li>
              )}
            </ul>
          </div>
          <div className="mt-10">
            <h2 className="mb-4 font-display text-lg font-semibold text-primary">Transaction history</h2>
            <ul className="space-y-2">
              {e.transactions?.content?.length ? (
                e.transactions.content.map((t) => (
                  <li key={t.id} className="rounded-lg border border-border bg-surface/50 px-4 py-3 text-sm">
                    <div className="flex justify-between">
                      <span className="font-medium text-primary">{t.description}</span>
                      <span className="font-mono-data">{formatInr(Number(t.amount))}</span>
                    </div>
                    <p className="mt-1 text-xs text-text-secondary">
                      {t.type} · {t.status} · {new Date(t.createdAt).toLocaleDateString()}
                    </p>
                  </li>
                ))
              ) : (
                <li className="text-text-secondary">No transactions yet.</li>
              )}
            </ul>
          </div>
        </>
      )}
    </div>
  );
}
