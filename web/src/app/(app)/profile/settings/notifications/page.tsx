"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  getNotificationPreferences,
  updateNotificationPreferences,
  type NotificationPreferences,
} from "@/lib/api/notifications";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { cn } from "@/lib/utils";

const TOGGLES: {
  key: keyof NotificationPreferences;
  label: string;
  description: string;
}[] = [
  {
    key: "bookingUpdates",
    label: "Booking updates",
    description: "Confirmations, changes, and payment status for your bookings.",
  },
  {
    key: "tripReminders",
    label: "Trip reminders",
    description: "Upcoming trip and departure reminders.",
  },
  {
    key: "socialActivity",
    label: "Social activity",
    description: "Likes, comments, and follows.",
  },
  {
    key: "promotions",
    label: "Promotions",
    description: "Offers and marketing campaigns (off by default).",
  },
  {
    key: "pushEnabled",
    label: "Push notifications",
    description: "Send alerts to your devices. Turning this off stops push only — your in-app inbox is unchanged.",
  },
  {
    key: "emailProduct",
    label: "Product emails",
    description: "Optional product and travel emails. Account security emails cannot be turned off.",
  },
];

function ToggleRow({
  label,
  description,
  checked,
  disabled,
  onChange,
}: {
  label: string;
  description: string;
  checked: boolean;
  disabled?: boolean;
  onChange: (next: boolean) => void;
}) {
  return (
    <label className="flex cursor-pointer items-start justify-between gap-4 border-b border-border px-6 py-4 last:border-0">
      <span className="min-w-0">
        <span className="block text-sm font-medium text-text-primary">{label}</span>
        <span className="mt-0.5 block text-xs text-text-secondary">{description}</span>
      </span>
      <input
        type="checkbox"
        className="mt-1 h-4 w-4 accent-[var(--color-primary)]"
        checked={checked}
        disabled={disabled}
        onChange={(e) => onChange(e.target.checked)}
      />
    </label>
  );
}

export default function NotificationPreferencesPage() {
  const queryClient = useQueryClient();
  const [local, setLocal] = useState<NotificationPreferences | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const { data, isLoading, isError, refetch, isFetching } = useQuery({
    queryKey: ["notification-preferences"],
    queryFn: async () => {
      const res = await getNotificationPreferences();
      return res.data;
    },
  });

  const prefs = local ?? data ?? null;

  const saveMutation = useMutation({
    mutationFn: (next: NotificationPreferences) => updateNotificationPreferences(next),
    onMutate: async (next) => {
      setError(null);
      setMessage(null);
      const previous = prefs;
      setLocal(next);
      return { previous };
    },
    onSuccess: (res) => {
      setLocal(res.data ?? null);
      setMessage("Preferences saved");
      void queryClient.setQueryData(["notification-preferences"], res.data);
    },
    onError: (e: unknown, _next, ctx) => {
      if (ctx?.previous) setLocal(ctx.previous);
      setError(getApiErrorMessage(e, "Could not save preferences"));
    },
  });

  const dirty = useMemo(() => {
    if (!prefs || !data) return false;
    return (Object.keys(prefs) as (keyof NotificationPreferences)[]).some((k) => prefs[k] !== data[k]);
  }, [prefs, data]);

  const update = (key: keyof NotificationPreferences, value: boolean) => {
    if (!prefs) return;
    const next = { ...prefs, [key]: value };
    setLocal(next);
    saveMutation.mutate(next);
  };

  if (isLoading) {
    return (
      <div className="mx-auto max-w-[640px] px-1 py-8 text-sm text-text-secondary">Loading preferences…</div>
    );
  }

  if (isError || !prefs) {
    return (
      <div className="mx-auto max-w-[640px] space-y-3 px-1 py-8">
        <p className="text-sm text-danger">Notification preferences are unavailable right now.</p>
        <Button variant="outline" onClick={() => void refetch()} disabled={isFetching}>
          {isFetching ? "Retrying…" : "Retry"}
        </Button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-[640px] space-y-4">
      <div className="flex items-center justify-between gap-3 px-1">
        <div>
          <Link href="/profile/settings" className="text-xs text-text-secondary hover:text-text-primary">
            ← Settings
          </Link>
          <h1 className="mt-1 font-display text-xl font-semibold text-text-primary">Notification preferences</h1>
          <p className="mt-1 text-sm text-text-secondary">
            Changes sync across web and mobile. Security and account emails are always sent.
          </p>
        </div>
      </div>

      <div className="overflow-hidden rounded-[var(--radius-card)] bg-surface shadow-[var(--shadow-card)]">
        <p className="px-6 pb-2 pt-4 text-[11px] font-semibold uppercase tracking-widest text-text-muted">
          Channels & categories
        </p>
        {TOGGLES.map((t) => (
          <ToggleRow
            key={t.key}
            label={t.label}
            description={t.description}
            checked={prefs[t.key]}
            disabled={saveMutation.isPending}
            onChange={(v) => update(t.key, v)}
          />
        ))}
      </div>

      <div className="rounded-[var(--radius-card)] border border-border bg-surface-alt px-6 py-4 text-xs text-text-secondary">
        <p className="font-medium text-text-primary">Always on</p>
        <p className="mt-1">
          Password reset, email verification, and other security messages cannot be disabled. Booking, payment,
          trip, and system alerts still appear in your in-app inbox even when push is off.
        </p>
      </div>

      {message ? <p className={cn("px-1 text-sm text-success")}>{message}</p> : null}
      {error ? (
        <div className="flex items-center gap-3 px-1">
          <p className="text-sm text-danger">{error}</p>
          <Button size="sm" variant="outline" onClick={() => prefs && saveMutation.mutate(prefs)}>
            Retry save
          </Button>
        </div>
      ) : null}
      {dirty && saveMutation.isPending ? (
        <p className="px-1 text-xs text-text-muted">Saving…</p>
      ) : null}
    </div>
  );
}
