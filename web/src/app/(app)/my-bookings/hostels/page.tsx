"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getApiErrorMessage } from "@/lib/api/errors";
import { formatInr } from "@/lib/trips/format";
import { useAuthStore } from "@/store/auth-store";
import { HostelReviewModal } from "@/components/hostel/review-modal";
import { cancelMyHostelBooking, myHostelBookings, type HostelBooking } from "@/lib/api/hostels";
import type { HotelBookingStatus } from "@/lib/api/hotels";
import { getRefundQuote } from "@/lib/api/finance";
import { cancelToastMessage, formatRefundStatus, isConfirmedRefund } from "@/lib/refund-status";
import { cn } from "@/lib/utils";
import { BedDouble, Download, MessageCircle, Search, Star } from "lucide-react";

type Tab = "upcoming" | "past" | "cancelled";

const STATUS_STYLES: Record<HotelBookingStatus, string> = {
  PENDING: "bg-amber-500/15 text-amber-300",
  CONFIRMED: "bg-emerald-500/15 text-emerald-300",
  CHECKED_IN: "bg-cyan-500/15 text-cyan-300",
  CHECKED_OUT: "bg-white/10 text-text-secondary",
  CANCELLED: "bg-red-500/15 text-red-300",
  REFUNDED: "bg-red-500/15 text-red-300",
  EXPIRED: "bg-white/10 text-text-muted",
};

const CANCELLED_STATES = new Set<HotelBookingStatus>(["CANCELLED", "REFUNDED", "EXPIRED"]);
const PAGE_SIZE = 8;

function unitLabel(b: HostelBooking) {
  if (b.bookingType === "PRIVATE_ROOM") return `${b.privateRoomName ?? "Private room"} · ${b.roomsCount} room(s)`;
  return `${b.dormName ?? "Dorm"} · ${b.bedsCount} bed(s)`;
}

function classify(b: HostelBooking): Tab {
  if (CANCELLED_STATES.has(b.status)) return "cancelled";
  if (b.status === "CHECKED_OUT") return "past";
  const today = new Date().toISOString().slice(0, 10);
  if (b.checkOut < today) return "past";
  return "upcoming";
}

function downloadInvoice(b: HostelBooking) {
  const p = b.pricing;
  const rows: string[] = [
    `<tr><td>Subtotal</td><td style="text-align:right">₹${Number(p?.roomSubtotal ?? 0).toLocaleString("en-IN")}</td></tr>`,
  ];
  if (Number(p?.discountAmount) > 0)
    rows.push(`<tr><td>Discount</td><td style="text-align:right">-₹${Number(p.discountAmount).toLocaleString("en-IN")}</td></tr>`);
  if (Number(p?.couponAmount) > 0)
    rows.push(`<tr><td>Coupon ${p.couponCode ?? ""}</td><td style="text-align:right">-₹${Number(p.couponAmount).toLocaleString("en-IN")}</td></tr>`);
  if (Number(p?.taxAmount) > 0)
    rows.push(`<tr><td>Taxes / GST</td><td style="text-align:right">₹${Number(p.taxAmount).toLocaleString("en-IN")}</td></tr>`);
  if (Number(p?.platformFee) > 0)
    rows.push(`<tr><td>Platform fee</td><td style="text-align:right">₹${Number(p.platformFee).toLocaleString("en-IN")}</td></tr>`);

  const html = `<!doctype html><html><head><title>Invoice ${b.id}</title>
  <style>body{font-family:system-ui,sans-serif;padding:40px;color:#111}h1{margin:0 0 4px}table{width:100%;border-collapse:collapse;margin-top:16px}td{padding:8px 0;border-bottom:1px solid #eee}.total td{font-weight:700;border-top:2px solid #333;border-bottom:none}.muted{color:#666;font-size:13px}</style>
  </head><body>
  <h1>ExploreNEXT</h1><p class="muted">Hostel booking invoice</p>
  <p class="muted">Invoice #${b.id}</p>
  <hr/>
  <p><strong>${b.hostelName ?? "Hostel"}</strong><br/>${unitLabel(b)}<br/>
  ${b.checkIn} → ${b.checkOut} · ${b.nights} night(s) · ${b.guestCount} guest(s)</p>
  <table>${rows.join("")}
  <tr class="total"><td>Total paid</td><td style="text-align:right">₹${Number(p?.total ?? 0).toLocaleString("en-IN")}</td></tr>
  </table>
  <p class="muted" style="margin-top:32px">Generated ${new Date().toLocaleString()}</p>
  <script>window.onload=()=>window.print()</script>
  </body></html>`;
  const w = window.open("", "_blank");
  if (w) {
    w.document.write(html);
    w.document.close();
  } else {
    toast.error("Allow pop-ups to download the invoice");
  }
}

function Timeline({ b }: { b: HostelBooking }) {
  const steps: { label: string; at?: string }[] = [
    { label: "Booked", at: b.createdAt },
    { label: "Confirmed", at: b.confirmedAt },
    { label: "Checked in", at: b.checkedInAt },
    { label: "Checked out", at: b.checkedOutAt },
  ];
  if (b.cancelledAt) steps.push({ label: "Cancelled", at: b.cancelledAt });
  const done = steps.filter((s) => s.at);
  return (
    <ol className="mt-3 space-y-2">
      {done.map((s) => (
        <li key={s.label} className="flex items-center gap-3 text-xs">
          <span className="h-2 w-2 rounded-full bg-cyan-400" />
          <span className="text-text-primary">{s.label}</span>
          <span className="text-text-muted">{s.at ? new Date(s.at).toLocaleString() : ""}</span>
        </li>
      ))}
    </ol>
  );
}

export default function MyHostelBookingsPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const qc = useQueryClient();
  const [tab, setTab] = useState<Tab>("upcoming");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [expanded, setExpanded] = useState<string | null>(null);
  const [review, setReview] = useState<HostelBooking | null>(null);
  const [cancellingIds, setCancellingIds] = useState<Set<string>>(new Set());

  const { data, isLoading } = useQuery({
    queryKey: ["my-hostel-bookings"],
    queryFn: () => myHostelBookings(0, 100),
    enabled: isAuthenticated,
  });

  const all: HostelBooking[] = data?.data?.content ?? [];

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return all
      .filter((b) => classify(b) === tab)
      .filter(
        (b) =>
          !q ||
          (b.hostelName ?? "").toLowerCase().includes(q) ||
          unitLabel(b).toLowerCase().includes(q) ||
          b.id.toLowerCase().includes(q)
      );
  }, [all, tab, search]);

  const pageCount = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const pageItems = filtered.slice(page * PAGE_SIZE, page * PAGE_SIZE + PAGE_SIZE);

  const changeTab = (t: Tab) => {
    setTab(t);
    setPage(0);
    setExpanded(null);
  };

  const cancel = async (b: HostelBooking) => {
    if (cancellingIds.has(b.id)) return;
    try {
      let confirmMsg = "Cancel this booking?";
      try {
        const quote = await getRefundQuote("HOSTEL", b.id);
        const q = quote.data;
        if (q) {
          const refundable = Number(q.refundableAmount ?? 0);
          if (refundable <= 0) {
            confirmMsg = `Cancel this booking?\n\nEstimated refund: none.\n${q.policyNote ?? ""}`;
          } else {
            confirmMsg = `Cancel this booking?\n\nEstimated refund: ${q.currency} ${q.refundableAmount}\n${q.policyNote ?? ""}`;
          }
        }
      } catch {
        confirmMsg = "Cancel this booking? Refund follows the hostel policy and is confirmed by the payment provider.";
      }
      const reason = prompt("Reason for cancellation (optional)") ?? undefined;
      if (!confirm(confirmMsg)) return;
      setCancellingIds((prev) => new Set(prev).add(b.id));
      try {
        const res = await cancelMyHostelBooking(b.id, reason);
        toast.success(cancelToastMessage(res.data ?? {}));
        await qc.invalidateQueries({ queryKey: ["my-hostel-bookings"] });
      } finally {
        setCancellingIds((prev) => {
          const next = new Set(prev);
          next.delete(b.id);
          return next;
        });
      }
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not cancel"));
    }
  };

  return (
    <div className="mx-auto max-w-4xl pb-12">
      <h1 className="font-display text-2xl font-semibold text-primary">My hostel bookings</h1>
      <p className="text-text-secondary">Manage your stays, invoices, and reviews.</p>

      <div className="mt-6 flex flex-wrap gap-2">
        {(["upcoming", "past", "cancelled"] as Tab[]).map((t) => (
          <button
            key={t}
            onClick={() => changeTab(t)}
            className={cn(
              "rounded-full px-4 py-2 text-sm font-medium capitalize transition",
              tab === t ? "bg-primary text-white" : "bg-white/5 text-text-secondary hover:text-text-primary"
            )}
          >
            {t}
          </button>
        ))}
      </div>

      <div className="relative mt-5 max-w-md">
        <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-text-muted" />
        <Input
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setPage(0);
          }}
          placeholder="Search by hostel, dorm/room, or booking ID"
          className="pl-10"
        />
      </div>

      <div className="mt-6 space-y-3">
        {isLoading ? (
          Array.from({ length: 3 }).map((_, i) => <div key={i} className="h-28 animate-pulse rounded-2xl bg-white/5" />)
        ) : pageItems.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-white/15 bg-white/5 p-10 text-center">
            <BedDouble className="mx-auto h-10 w-10 text-text-muted" />
            <p className="mt-3 text-text-secondary">No {tab} bookings.</p>
            <Button asChild className="mt-4" variant="outline">
              <Link href="/hostels">Find a hostel</Link>
            </Button>
          </div>
        ) : (
          pageItems.map((b) => (
            <div key={b.id} className="rounded-2xl border border-white/10 bg-white/5 p-4">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <h3 className="truncate font-semibold text-text-primary">{b.hostelName ?? "Hostel"}</h3>
                    <span className={cn("rounded-full px-2.5 py-0.5 text-[11px] font-medium", STATUS_STYLES[b.status])}>
                      {b.status.replace("_", " ")}
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-text-secondary">
                    {unitLabel(b)} · {b.checkIn} → {b.checkOut} · {b.nights} night(s) · {b.guestCount} guest(s)
                  </p>
                  <p className="mt-1 text-[11px] text-text-muted">Booking #{b.id.slice(0, 8)}</p>
                </div>
                <div className="text-right">
                  <div className="font-semibold text-text-primary">{formatInr(Number(b.pricing?.total))}</div>
                  <button className="mt-1 text-xs link-accent" onClick={() => setExpanded(expanded === b.id ? null : b.id)}>
                    {expanded === b.id ? "Hide details" : "View details"}
                  </button>
                </div>
              </div>

              {expanded === b.id && (
                <div className="mt-4 border-t border-white/10 pt-4">
                  <Timeline b={b} />
                  {b.cancellationReason && <p className="mt-3 text-xs text-red-300">Reason: {b.cancellationReason}</p>}
                  {b.refundStatus && (
                    <p className="mt-2 text-xs text-text-secondary">
                      Refund: {formatRefundStatus(b.refundStatus)}
                      {b.refundAmount != null && Number(b.refundAmount) > 0
                        ? ` · ${b.currency} ${b.refundAmount}`
                        : ""}
                      {isConfirmedRefund(b.refundStatus) ? " (confirmed)" : ""}
                      {b.refundPolicyNote ? ` — ${b.refundPolicyNote}` : ""}
                    </p>
                  )}
                  <div className="mt-4 flex flex-wrap gap-2">
                    <Button size="sm" variant="outline" onClick={() => downloadInvoice(b)}>
                      <Download className="h-4 w-4" /> Invoice
                    </Button>
                    <Button asChild size="sm" variant="outline">
                      <Link href={`/hostels/${b.hostelId}`}>
                        <MessageCircle className="h-4 w-4" /> View hostel
                      </Link>
                    </Button>
                    {(b.status === "PENDING" || b.status === "CONFIRMED") && (
                      <Button
                        size="sm"
                        variant="ghost"
                        disabled={cancellingIds.has(b.id)}
                        onClick={() => cancel(b)}
                      >
                        {cancellingIds.has(b.id) ? "Cancelling…" : "Cancel booking"}
                      </Button>
                    )}
                    {b.status === "CHECKED_OUT" && (
                      <Button size="sm" onClick={() => setReview(b)}>
                        <Star className="h-4 w-4" /> Write a review
                      </Button>
                    )}
                  </div>
                </div>
              )}
            </div>
          ))
        )}
      </div>

      {filtered.length > PAGE_SIZE && (
        <div className="mt-6 flex items-center justify-center gap-3">
          <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </Button>
          <span className="text-xs text-text-secondary">
            Page {page + 1} of {pageCount}
          </span>
          <Button size="sm" variant="outline" disabled={page + 1 >= pageCount} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}

      {review && (
        <HostelReviewModal
          hostelId={review.hostelId}
          hostelName={review.hostelName ?? "this hostel"}
          onClose={() => setReview(null)}
        />
      )}
    </div>
  );
}
