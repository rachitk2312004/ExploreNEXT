"use client";

import { useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import {
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  type AppNotification,
} from "@/lib/api/notifications";
import {
  Bell,
  CalendarCheck,
  CheckCircle2,
  CircleAlert,
  CreditCard,
  Sparkles,
  Star,
  Users,
  XCircle,
} from "lucide-react";

const ICONS: Record<string, { icon: React.ElementType; tone: string }> = {
  BOOKING_CONFIRMED: { icon: CheckCircle2, tone: "text-emerald-300" },
  NEW_BOOKING: { icon: CalendarCheck, tone: "text-cyan-300" },
  BOOKING_CANCELLED: { icon: XCircle, tone: "text-red-300" },
  HOTEL_APPROVED: { icon: CheckCircle2, tone: "text-emerald-300" },
  HOTEL_REJECTED: { icon: XCircle, tone: "text-red-300" },
  REVIEW_RECEIVED: { icon: Star, tone: "text-amber-300" },
  LOW_INVENTORY: { icon: CircleAlert, tone: "text-amber-300" },
  PAYMENT_SUCCESS: { icon: CreditCard, tone: "text-emerald-300" },
  PAYMENT_FAILED: { icon: CreditCard, tone: "text-red-300" },
  LIKE: { icon: Users, tone: "text-pink-300" },
  COMMENT: { icon: Users, tone: "text-cyan-300" },
  SUBSCRIPTION_ACTIVATED: { icon: Sparkles, tone: "text-amber-300" },
  TRIP_UPCOMING: { icon: CalendarCheck, tone: "text-cyan-300" },
};

function typeOf(n: AppNotification) {
  return n.notificationType ?? n.type ?? "SYSTEM";
}

function iconFor(type: string) {
  return ICONS[type] ?? { icon: Bell, tone: "text-text-secondary" };
}

export default function NotificationsPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const qc = useQueryClient();
  const [page, setPage] = useState(0);

  const { data, isLoading } = useQuery({
    queryKey: ["notifications", page],
    queryFn: () => listNotifications(page, 20),
    enabled: isAuthenticated,
  });

  const result = data?.data;
  const items: AppNotification[] = result?.content ?? [];

  const markRead = async (n: AppNotification) => {
    if (n.read) return;
    try {
      await markNotificationRead(n.id);
      await qc.invalidateQueries({ queryKey: ["notifications"] });
      await qc.invalidateQueries({ queryKey: ["notifications-unread"] });
    } catch {
      /* non-blocking */
    }
  };

  const markAll = async () => {
    try {
      await markAllNotificationsRead();
      await qc.invalidateQueries({ queryKey: ["notifications"] });
      await qc.invalidateQueries({ queryKey: ["notifications-unread"] });
    } catch {
      /* non-blocking */
    }
  };

  return (
    <div className="mx-auto max-w-3xl pb-12">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="font-display text-2xl font-semibold text-primary">Notifications</h1>
          <p className="text-text-secondary">
            Booking, payment, trip, subscription, and social updates in one inbox.
          </p>
        </div>
        {items.some((n) => !n.read) && (
          <Button size="sm" variant="outline" onClick={markAll}>
            Mark all read
          </Button>
        )}
      </div>

      <div className="mt-6 space-y-2">
        {isLoading ? (
          Array.from({ length: 4 }).map((_, i) => <div key={i} className="h-16 animate-pulse rounded-xl bg-white/5" />)
        ) : items.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-white/15 bg-white/5 p-12 text-center">
            <Bell className="mx-auto h-10 w-10 text-text-muted" />
            <p className="mt-3 text-text-secondary">You&apos;re all caught up.</p>
          </div>
        ) : (
          items.map((n) => {
            const t = typeOf(n);
            const { icon: Icon, tone } = iconFor(t);
            return (
              <button
                key={n.id}
                onClick={() => markRead(n)}
                className={cn(
                  "flex w-full items-start gap-3 rounded-xl border p-4 text-left transition",
                  n.read ? "border-white/8 bg-white/[0.02]" : "border-cyan-400/20 bg-cyan-400/[0.06]"
                )}
              >
                <Icon className={cn("mt-0.5 h-5 w-5 shrink-0", tone)} />
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <p className="font-medium text-text-primary">{n.title}</p>
                    {!n.read && <span className="h-2 w-2 rounded-full bg-cyan-400" />}
                  </div>
                  <p className="mt-0.5 text-sm text-text-secondary">{n.body}</p>
                  {n.createdAt && (
                    <p className="mt-1 text-[11px] text-text-muted">{new Date(n.createdAt).toLocaleString()}</p>
                  )}
                </div>
              </button>
            );
          })
        )}
      </div>

      {result && result.totalPages > 1 && (
        <div className="mt-6 flex items-center justify-center gap-3">
          <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </Button>
          <span className="text-xs text-text-secondary">
            Page {page + 1} of {result.totalPages}
          </span>
          <Button size="sm" variant="outline" disabled={result.last} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}
    </div>
  );
}
