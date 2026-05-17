"use client";

import { useState, Suspense } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { motion } from "framer-motion";
import { Mail } from "lucide-react";
import { verifyEmail, resendVerification } from "@/lib/api/auth";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { OtpInput } from "@/components/auth/otp-input";
import { ResendTimer } from "@/components/auth/resend-timer";
import { FieldError } from "@/components/auth/field-error";

function VerifyInner() {
  const router = useRouter();
  const params = useSearchParams();
  const email = params.get("email") ?? "";
  const [otp, setOtp] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [resending, setResending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleVerify(e: React.FormEvent) {
    e.preventDefault();
    if (!email) {
      setError("Missing email. Please register again.");
      return;
    }
    if (!/^\d{6}$/.test(otp)) {
      setError("Enter the 6-digit code from your email");
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      await verifyEmail(email, otp);
      router.push("/login");
    } catch {
      setError("Invalid or expired code");
    } finally {
      setSubmitting(false);
    }
  }

  async function handleResend() {
    if (!email) return;
    setResending(true);
    setError(null);
    try {
      await resendVerification(email);
    } catch {
      setError("Could not resend code");
    } finally {
      setResending(false);
    }
  }

  return (
    <Card>
      <motion.div
        className="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-accent/15"
        animate={{ y: [0, -6, 0] }}
        transition={{ duration: 2, repeat: Infinity, ease: "easeInOut" }}
      >
        <Mail className="h-8 w-8 text-accent" strokeWidth={1.5} />
      </motion.div>
      <h1 className="mt-6 text-center font-display text-2xl font-semibold text-primary">Verify your email</h1>
      <p className="mt-2 text-center text-sm text-text-secondary">
        {email
          ? `We sent a 6-digit code to ${email}`
          : "Enter the code from your inbox"}
      </p>

      <form onSubmit={handleVerify} className="mt-8 space-y-4">
        <OtpInput value={otp} onChange={setOtp} disabled={submitting} error={!!error} />
        <FieldError message={error ?? undefined} />
        <Button type="submit" className="w-full" disabled={submitting || otp.length !== 6}>
          {submitting ? "Verifying…" : "Verify email"}
        </Button>
      </form>

      {email && (
        <div className="mt-4">
          <ResendTimer onResend={handleResend} resending={resending} />
        </div>
      )}

      <p className="mt-6 text-center text-sm">
        <Link href="/login" className="link-accent hover:underline">
          Go to login
        </Link>
      </p>
    </Card>
  );
}

export default function VerifyEmailPage() {
  return (
    <Suspense fallback={<Card><p className="text-text-secondary">Loading…</p></Card>}>
      <VerifyInner />
    </Suspense>
  );
}
