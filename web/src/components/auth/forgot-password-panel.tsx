"use client";

import { useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { X } from "lucide-react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { forgotPassword, resetPassword } from "@/lib/api/auth";
import { forgotPasswordSchema, resetPasswordSchema } from "@/lib/validations/auth";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { FieldError } from "@/components/auth/field-error";
import { OtpInput } from "@/components/auth/otp-input";
import { SuccessCheckmark } from "@/components/auth/success-checkmark";
import { PasswordStrength } from "@/components/auth/password-strength";

const tokenSchema = z.object({
  token: z.string().min(8, "Enter the code from your email"),
});

type EmailForm = z.infer<typeof forgotPasswordSchema>;
type ResetForm = z.infer<typeof resetPasswordSchema>;

interface ForgotPasswordPanelProps {
  open: boolean;
  onClose: () => void;
}

export function ForgotPasswordPanel({ open, onClose }: ForgotPasswordPanelProps) {
  const [step, setStep] = useState<"email" | "code" | "password" | "success">("email");
  const [email, setEmail] = useState("");
  const [resetToken, setResetToken] = useState("");
  const [apiError, setApiError] = useState<string | null>(null);

  const emailForm = useForm<EmailForm>({ resolver: zodResolver(forgotPasswordSchema) });
  const resetForm = useForm<ResetForm>({ resolver: zodResolver(resetPasswordSchema) });
  const newPassword = resetForm.watch("newPassword");

  const close = () => {
    onClose();
    setTimeout(() => {
      setStep("email");
      setEmail("");
      setResetToken("");
      setApiError(null);
      emailForm.reset();
      resetForm.reset();
    }, 300);
  };

  const sendEmail = async (data: EmailForm) => {
    setApiError(null);
    try {
      await forgotPassword(data.email);
      setEmail(data.email);
      setStep("code");
    } catch {
      setApiError("Could not send reset email. Check the address and try again.");
    }
  };

  const verifyCode = () => {
    const r = tokenSchema.safeParse({ token: resetToken });
    if (!r.success) {
      setApiError(r.error.issues[0]?.message ?? "Invalid code");
      return;
    }
    setApiError(null);
    setStep("password");
  };

  const submitPassword = async (data: ResetForm) => {
    setApiError(null);
    try {
      await resetPassword(resetToken.trim(), data.newPassword);
      setStep("success");
    } catch {
      setApiError("Reset failed. The code may have expired—request a new one.");
    }
  };

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            className="fixed inset-0 z-50 bg-primary-dark/40 backdrop-blur-sm"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={close}
          />
          <motion.div
            className="fixed inset-x-0 bottom-0 z-50 mx-auto max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-t-[20px] border border-border bg-surface p-6 shadow-[var(--shadow-elevated)]"
            initial={{ y: "100%" }}
            animate={{ y: 0 }}
            exit={{ y: "100%" }}
            transition={{ type: "spring", damping: 28, stiffness: 320 }}
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 className="font-display text-xl font-semibold text-primary">Reset password</h2>
              <button type="button" onClick={close} className="rounded-full p-2 text-text-secondary hover:bg-background">
                <X className="h-5 w-5" />
              </button>
            </div>

            {step === "email" && (
              <form onSubmit={emailForm.handleSubmit(sendEmail)} className="space-y-4">
                <p className="text-sm text-text-secondary">We&apos;ll send a reset code to your email.</p>
                <div>
                  <Label htmlFor="fp-email">Email</Label>
                  <Input id="fp-email" type="email" {...emailForm.register("email")} />
                  <FieldError message={emailForm.formState.errors.email?.message} />
                </div>
                {apiError && <p className="text-xs text-danger">{apiError}</p>}
                <Button type="submit" className="w-full" disabled={emailForm.formState.isSubmitting}>
                  Send reset code
                </Button>
              </form>
            )}

            {step === "code" && (
              <div className="space-y-4">
                <p className="text-sm text-text-secondary">
                  Enter the code from the email we sent to <strong className="text-primary">{email}</strong>.
                  You can also paste the code from the reset link.
                </p>
                <OtpInput
                  value={resetToken.length <= 6 ? resetToken : resetToken.slice(0, 6)}
                  onChange={(v) => {
                    if (resetToken.length > 6) setResetToken(resetToken);
                    else setResetToken(v);
                  }}
                />
                <div>
                  <Label className="text-xs">Or paste full code from email link</Label>
                  <Input
                    value={resetToken}
                    onChange={(e) => setResetToken(e.target.value.trim())}
                    placeholder="Reset code"
                    className="font-mono-data text-sm"
                  />
                </div>
                {apiError && <p className="text-xs text-danger">{apiError}</p>}
                <Button type="button" className="w-full" onClick={verifyCode}>
                  Continue
                </Button>
              </div>
            )}

            {step === "password" && (
              <form onSubmit={resetForm.handleSubmit(submitPassword)} className="space-y-4">
                <div>
                  <Label htmlFor="fp-new">New password</Label>
                  <Input id="fp-new" type="password" {...resetForm.register("newPassword")} />
                  <PasswordStrength password={newPassword ?? ""} />
                  <FieldError message={resetForm.formState.errors.newPassword?.message} />
                </div>
                <div>
                  <Label htmlFor="fp-confirm">Confirm password</Label>
                  <Input id="fp-confirm" type="password" {...resetForm.register("confirmPassword")} />
                  <FieldError message={resetForm.formState.errors.confirmPassword?.message} />
                </div>
                {apiError && <p className="text-xs text-danger">{apiError}</p>}
                <Button type="submit" className="w-full" disabled={resetForm.formState.isSubmitting}>
                  Update password
                </Button>
              </form>
            )}

            {step === "success" && (
              <SuccessCheckmark message="Password updated!" />
            )}
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
