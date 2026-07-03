"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { formatInr } from "@/lib/trips/format";
import { getPartnerFinanceInvoices } from "@/lib/api/finance";

export default function PartnerFinanceInvoicesPage() {
  const { data, isLoading } = useQuery({
    queryKey: ["partner-finance-invoices"],
    queryFn: () => getPartnerFinanceInvoices(0, 30),
  });

  const invoices = data?.data?.content ?? [];

  return (
    <div className="mx-auto max-w-3xl pb-10">
      <Link href="/partner/finance" className="text-sm link-accent">← Finance</Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Invoices</h1>
      {isLoading && <p className="mt-8 text-text-secondary">Loading…</p>}
      <ul className="mt-8 space-y-2">
        {invoices.map((inv) => (
          <li key={inv.id} className="rounded-lg border border-border px-4 py-3 text-sm">
            <div className="flex justify-between">
              <span className="font-medium text-primary">{inv.invoiceNumber}</span>
              <span className="font-mono-data">{formatInr(Number(inv.totalAmount))}</span>
            </div>
            <p className="mt-1 text-xs text-text-secondary">
              GST {inv.gstPercent}% · {new Date(inv.issuedAt).toLocaleDateString()}
            </p>
          </li>
        ))}
        {!isLoading && !invoices.length && <li className="text-text-secondary">No invoices yet</li>}
      </ul>
    </div>
  );
}
