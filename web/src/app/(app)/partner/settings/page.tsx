"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { getPartnerSettings, updatePartnerSettings, uploadPartnerProfileImage } from "@/lib/api/partner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { getApiErrorMessage } from "@/lib/api/errors";

export default function PartnerSettingsPage() {
  const queryClient = useQueryClient();
  const [form, setForm] = useState({
    fullName: "",
    businessName: "",
    gstNumber: "",
    bankAccountName: "",
    bankAccountNumber: "",
    bankIfsc: "",
    bankName: "",
    upiId: "",
    contactEmail: "",
    contactPhone: "",
    notifyBookings: true,
    notifyReviews: true,
    notifyPayouts: true,
    notifyMarketing: false,
    currentPassword: "",
    newPassword: "",
  });
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ["partner-settings"],
    queryFn: () => getPartnerSettings(),
  });

  useEffect(() => {
    const s = data?.data;
    if (!s) return;
    setForm((f) => ({
      ...f,
      fullName: s.fullName ?? "",
      businessName: s.businessName ?? "",
      gstNumber: s.gstNumber ?? "",
      bankAccountName: s.bankAccountName ?? "",
      bankAccountNumber: s.bankAccountNumber ?? "",
      bankIfsc: s.bankIfsc ?? "",
      bankName: s.bankName ?? "",
      upiId: s.upiId ?? "",
      contactEmail: s.contactEmail ?? "",
      contactPhone: s.contactPhone ?? "",
      notifyBookings: s.notifyBookings,
      notifyReviews: s.notifyReviews,
      notifyPayouts: s.notifyPayouts,
      notifyMarketing: s.notifyMarketing,
    }));
  }, [data]);

  const saveMutation = useMutation({
    mutationFn: () => updatePartnerSettings(form),
    onSuccess: () => {
      setMessage("Settings saved");
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ["partner-settings"] });
    },
    onError: (e: unknown) => setError(getApiErrorMessage(e, "Save failed")),
  });

  const imageMutation = useMutation({
    mutationFn: (file: File) => uploadPartnerProfileImage(file),
    onSuccess: () => {
      setMessage("Profile image updated");
      void queryClient.invalidateQueries({ queryKey: ["partner-settings"] });
    },
    onError: (e: unknown) => setError(getApiErrorMessage(e, "Upload failed")),
  });

  const set = (key: keyof typeof form, value: string | boolean) =>
    setForm((f) => ({ ...f, [key]: value }));

  return (
    <div className="mx-auto max-w-xl pb-10">
      <Link href="/partner/dashboard" className="text-sm link-accent">
        ← Dashboard
      </Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Settings</h1>
      {isLoading && <p className="mt-8 text-text-secondary">Loading…</p>}
      {data?.data && (
        <form
          className="mt-8 space-y-6"
          onSubmit={(e) => {
            e.preventDefault();
            saveMutation.mutate();
          }}
        >
          {data.data.profileImageUrl && (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={data.data.profileImageUrl} alt="Profile" className="h-20 w-20 rounded-full object-cover" />
          )}
          <div>
            <Label>Profile image</Label>
            <Input
              type="file"
              accept="image/*"
              className="mt-1"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) imageMutation.mutate(file);
              }}
            />
          </div>
          <div>
            <Label>Full name</Label>
            <Input className="mt-1" value={form.fullName} onChange={(e) => set("fullName", e.target.value)} />
          </div>
          <div>
            <Label>Business name</Label>
            <Input className="mt-1" value={form.businessName} onChange={(e) => set("businessName", e.target.value)} />
          </div>
          <div>
            <Label>GST number</Label>
            <Input className="mt-1" value={form.gstNumber} onChange={(e) => set("gstNumber", e.target.value)} />
          </div>
          <div>
            <Label>Bank account name</Label>
            <Input className="mt-1" value={form.bankAccountName} onChange={(e) => set("bankAccountName", e.target.value)} />
          </div>
          <div>
            <Label>Account number</Label>
            <Input className="mt-1" value={form.bankAccountNumber} onChange={(e) => set("bankAccountNumber", e.target.value)} />
          </div>
          <div>
            <Label>IFSC</Label>
            <Input className="mt-1" value={form.bankIfsc} onChange={(e) => set("bankIfsc", e.target.value)} />
          </div>
          <div>
            <Label>Bank name</Label>
            <Input className="mt-1" value={form.bankName} onChange={(e) => set("bankName", e.target.value)} />
          </div>
          <div>
            <Label>UPI ID</Label>
            <Input className="mt-1" value={form.upiId} onChange={(e) => set("upiId", e.target.value)} />
          </div>
          <div>
            <Label>Contact email</Label>
            <Input className="mt-1" type="email" value={form.contactEmail} onChange={(e) => set("contactEmail", e.target.value)} />
          </div>
          <div>
            <Label>Contact phone</Label>
            <Input className="mt-1" value={form.contactPhone} onChange={(e) => set("contactPhone", e.target.value)} />
          </div>
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium text-text-secondary">Notifications</legend>
            {(
              [
                ["notifyBookings", "Booking updates"],
                ["notifyReviews", "New reviews"],
                ["notifyPayouts", "Payout alerts"],
                ["notifyMarketing", "Marketing"],
              ] as const
            ).map(([key, label]) => (
              <label key={key} className="flex items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  checked={form[key]}
                  onChange={(e) => set(key, e.target.checked)}
                />
                {label}
              </label>
            ))}
          </fieldset>
          <div className="border-t border-border pt-6">
            <h2 className="font-medium text-primary">Change password</h2>
            <div className="mt-3 space-y-3">
              <Input
                type="password"
                placeholder="Current password"
                value={form.currentPassword}
                onChange={(e) => set("currentPassword", e.target.value)}
              />
              <Input
                type="password"
                placeholder="New password (min 8 chars)"
                value={form.newPassword}
                onChange={(e) => set("newPassword", e.target.value)}
              />
            </div>
          </div>
          {message && <p className="text-sm text-success">{message}</p>}
          {error && <p className="text-sm text-danger">{error}</p>}
          <Button type="submit" disabled={saveMutation.isPending}>
            {saveMutation.isPending ? "Saving…" : "Save settings"}
          </Button>
        </form>
      )}
    </div>
  );
}
