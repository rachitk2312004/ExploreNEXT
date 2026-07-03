"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { formatInr } from "@/lib/trips/format";
import { getMyPayments, getMyInvoices, downloadInvoice, PAYMENT_STATUS_LABEL } from "@/lib/api/finance";
import { Button } from "@/components/ui/button";
import { CreditCard, FileText } from "lucide-react";

export default function GuestFinancePage() {
  const { data: payments, isLoading: loadingPayments } = useQuery({
    queryKey: ["my-payments"],
    queryFn: () => getMyPayments(0, 20),
  });

  const { data: invoices, isLoading: loadingInvoices } = useQuery({
    queryKey: ["my-invoices"],
    queryFn: () => getMyInvoices(0, 20),
  });

  async function handleDownload(id: string, invoiceNumber: string) {
    const html = await downloadInvoice(id);
    const w = window.open("", "_blank");
    if (w) {
      w.document.write(html);
      w.document.title = invoiceNumber;
    }
  }

  return (
    <div className="mx-auto max-w-3xl pb-10">
      <Link href="/profile/settings" className="text-sm link-accent">← Settings</Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Payments & Invoices</h1>

      <section className="mt-8">
        <div className="mb-4 flex items-center gap-2">
          <CreditCard className="h-5 w-5 text-text-muted" />
          <h2 className="font-display text-lg font-semibold text-primary">Payment history</h2>
        </div>
        {loadingPayments && <p className="text-text-secondary">Loading…</p>}
        <ul className="space-y-2">
          {(payments?.data?.content ?? []).map((p) => (
            <li key={p.id} className="rounded-xl border border-border bg-surface/50 px-4 py-3 text-sm">
              <div className="flex justify-between">
                <span className="font-medium text-primary">{PAYMENT_STATUS_LABEL[p.status]}</span>
                <span className="font-mono-data">{formatInr(Number(p.amount))}</span>
              </div>
              <p className="mt-1 text-xs text-text-secondary">
                {p.provider} · {p.paymentMethod ?? "—"} · {new Date(p.createdAt).toLocaleString()}
              </p>
            </li>
          ))}
          {!loadingPayments && !payments?.data?.content?.length && (
            <li className="text-sm text-text-secondary">No payments yet</li>
          )}
        </ul>
      </section>

      <section className="mt-10">
        <div className="mb-4 flex items-center gap-2">
          <FileText className="h-5 w-5 text-text-muted" />
          <h2 className="font-display text-lg font-semibold text-primary">Invoices</h2>
        </div>
        {loadingInvoices && <p className="text-text-secondary">Loading…</p>}
        <ul className="space-y-2">
          {(invoices?.data?.content ?? []).map((inv) => (
            <li key={inv.id} className="flex items-center justify-between rounded-xl border border-border bg-surface/50 px-4 py-3 text-sm">
              <div>
                <p className="font-medium text-primary">{inv.invoiceNumber}</p>
                <p className="text-xs text-text-secondary">
                  {formatInr(Number(inv.totalAmount))} · GST {inv.gstPercent}% · {new Date(inv.issuedAt).toLocaleDateString()}
                </p>
              </div>
              <Button size="sm" variant="outline" onClick={() => handleDownload(inv.id, inv.invoiceNumber)}>
                Download
              </Button>
            </li>
          ))}
          {!loadingInvoices && !invoices?.data?.content?.length && (
            <li className="text-sm text-text-secondary">No invoices yet</li>
          )}
        </ul>
      </section>
    </div>
  );
}
