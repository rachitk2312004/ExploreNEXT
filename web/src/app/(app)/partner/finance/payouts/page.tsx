"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { formatInr } from "@/lib/trips/format";
import { getPartnerPayouts } from "@/lib/api/finance";

export default function PartnerFinancePayoutsPage() {
  const { data, isLoading } = useQuery({
    queryKey: ["partner-payouts"],
    queryFn: () => getPartnerPayouts(0, 30),
  });

  const items = data?.data?.content ?? [];

  return (
    <div className="mx-auto max-w-3xl pb-10">
      <Link href="/partner/finance" className="text-sm link-accent">← Finance</Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Payout history</h1>
      {isLoading && <p className="mt-8 text-text-secondary">Loading…</p>}
      <ul className="mt-8 space-y-2">
        {items.map((p) => (
          <li key={p.id} className="rounded-lg border border-border px-4 py-3 text-sm">
            <div className="flex justify-between">
              <span className="font-medium text-primary">{p.status}</span>
              <span className="font-mono-data">{formatInr(Number(p.amount))}</span>
            </div>
            <p className="mt-1 text-xs text-text-secondary">
              {p.bankReference ?? "—"} · {new Date(p.createdAt).toLocaleString()}
            </p>
          </li>
        ))}
        {!isLoading && !items.length && <li className="text-text-secondary">No payouts yet</li>}
      </ul>
    </div>
  );
}
