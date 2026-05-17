"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import {
  Bell,
  ChevronRight,
  CreditCard,
  KeyRound,
  Trash2,
  User,
} from "lucide-react";
import { getCurrentUser, updateProfile } from "@/lib/api/users";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { FieldError } from "@/components/auth/field-error";
import { cn } from "@/lib/utils";

function SettingsGroup({
  label,
  labelClassName,
  children,
}: {
  label: string;
  labelClassName?: string;
  children: React.ReactNode;
}) {
  return (
    <div className="overflow-hidden rounded-[var(--radius-card)] bg-surface shadow-[var(--shadow-card)]">
      <p
        className={cn(
          "px-6 pb-2 pt-4 text-[11px] font-semibold uppercase tracking-widest text-text-muted",
          labelClassName
        )}
      >
        {label}
      </p>
      <div>{children}</div>
    </div>
  );
}

function SettingsRow({
  icon: Icon,
  label,
  href,
  danger,
  trailing,
}: {
  icon: typeof User;
  label: string;
  href?: string;
  danger?: boolean;
  trailing?: React.ReactNode;
}) {
  const inner = (
    <>
      <span className="flex items-center gap-3">
        <Icon
          className={cn("h-5 w-5", danger ? "text-danger" : "text-text-muted")}
          strokeWidth={1.75}
        />
        <span className={cn("text-sm font-medium", danger ? "text-danger" : "text-text-primary")}>
          {label}
        </span>
      </span>
      {trailing ?? (href ? <ChevronRight className="h-4 w-4 text-text-muted" /> : null)}
    </>
  );

  const className = cn(
    "flex w-full items-center justify-between border-b border-border px-6 py-4 text-left transition-colors duration-150 last:border-0",
    danger ? "hover:bg-[#fee2e2]" : "hover:bg-surface-alt"
  );

  if (href) {
    return (
      <Link href={href} className={className}>
        {inner}
      </Link>
    );
  }

  return (
    <button type="button" className={className}>
      {inner}
    </button>
  );
}

export default function ProfileSettingsPage() {
  const setUser = useAuthStore((s) => s.setUser);
  const user = useAuthStore((s) => s.user);
  const { data } = useQuery({
    queryKey: ["me"],
    queryFn: () => getCurrentUser().then((r) => r.data),
  });
  const display = data ?? user;
  const isPremium = display?.subscriptionType === "PREMIUM";

  const [name, setName] = useState(display?.fullName ?? "");
  const [saveError, setSaveError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const saveProfile = async () => {
    setSaveError(null);
    if (!name.trim()) {
      setSaveError("Name is required");
      return;
    }
    setSaving(true);
    try {
      const res = await updateProfile({ fullName: name.trim() });
      if (res.data) setUser(res.data);
    } catch {
      setSaveError("Could not update profile");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="mx-auto max-w-[640px] space-y-4">
      <SettingsGroup label="Account">
        <div className="border-b border-border px-6 py-4">
          <Label htmlFor="fullName">Full name</Label>
          <Input
            id="fullName"
            className="mt-2"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder={display?.fullName}
          />
          <FieldError message={saveError ?? undefined} />
          <Button className="mt-3" onClick={saveProfile} disabled={saving}>
            {saving ? "Saving…" : "Save changes"}
          </Button>
        </div>
        <SettingsRow icon={KeyRound} label="Change password" href="/forgot-password" />
        <SettingsRow icon={Bell} label="Notification preferences" href="/profile/settings" />
      </SettingsGroup>

      <SettingsGroup label="Subscription">
        <SettingsRow
          icon={CreditCard}
          label="Manage plan"
          href="/subscription"
          trailing={
            isPremium ? (
              <span className="mr-2 rounded-[var(--radius-pill)] bg-primary px-2 py-0.5 text-[10px] font-semibold text-white">
                Premium
              </span>
            ) : null
          }
        />
        <SettingsRow icon={CreditCard} label="Billing history" href="/subscription" />
      </SettingsGroup>

      <SettingsGroup label="Danger zone" labelClassName="text-danger">
        <SettingsRow icon={Trash2} label="Delete account" danger trailing={<span className="text-sm font-medium text-danger">Delete</span>} />
      </SettingsGroup>
    </div>
  );
}
