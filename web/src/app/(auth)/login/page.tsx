"use client";

import { Suspense, useState } from "react";
import Link from "next/link";
import { useForm, Controller } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useRouter, useSearchParams } from "next/navigation";
import { loginSchema } from "@/lib/validations/auth";
import { login } from "@/lib/api/auth";
import { getApiErrorMessage } from "@/lib/api/errors";
import { isAxiosError } from "axios";
import type { ApiResponse } from "@/lib/types";
import { useAuthStore } from "@/store/auth-store";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { GlassPanel } from "@/components/design/glass-panel";
import { GoogleButton } from "@/components/auth/google-button";
import { RememberToggle } from "@/components/auth/remember-toggle";
import { ForgotPasswordPanel } from "@/components/auth/forgot-password-panel";
import { FieldError } from "@/components/auth/field-error";
import type { z } from "zod";
import { resolvePostLoginRedirect } from "@/lib/auth-routing";

type FormData = z.infer<typeof loginSchema>;

function LoginForm() {
  const router = useRouter();
  const params = useSearchParams();
  const setSession = useAuthStore((s) => s.setSession);
  const [forgotOpen, setForgotOpen] = useState(false);
  const [apiError, setApiError] = useState<string | null>(null);
  const [needsVerification, setNeedsVerification] = useState(false);
  const [pendingEmail, setPendingEmail] = useState<string | null>(null);

  const { register, handleSubmit, control, formState: { errors, isSubmitting } } = useForm<FormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: { rememberMe: false },
  });

  const onSubmit = async (data: FormData) => {
    setApiError(null);
    setNeedsVerification(false);
    try {
      const res = await login(data.email, data.password, data.rememberMe);
      if (!res.success || !res.data) throw new Error(res.message);
      setSession(res.data.accessToken, res.data.refreshToken, res.data.user);
      document.cookie = `accessToken=${res.data.accessToken}; path=/; max-age=${res.data.expiresIn}`;
      router.push(resolvePostLoginRedirect(res.data.user, params.get("redirect")));
    } catch (e: unknown) {
      const code =
        isAxiosError<ApiResponse<unknown>>(e) &&
        e.response?.data?.errors &&
        typeof e.response.data.errors === "object" &&
        "code" in e.response.data.errors
          ? String((e.response.data.errors as { code?: string }).code)
          : null;
      if (code === "EMAIL_NOT_VERIFIED") {
        setNeedsVerification(true);
        setPendingEmail(data.email.trim().toLowerCase());
      }
      setApiError(getApiErrorMessage(e, "Invalid email or password"));
    }
  };

  return (
    <>
      <GlassPanel>
        <p className="font-mono-data text-xs font-semibold uppercase tracking-[0.22em] text-[#D4A853]">Welcome back</p>
        <h1 className="mt-2 font-display text-3xl font-bold text-white">Continue Your Journey</h1>
        <p className="mt-2 text-sm text-white/55">
          Sign in to your ExploreNEXT account and pick up where you left off.
        </p>
        <div className="mt-8">
          <GoogleButton />
        </div>
        <div className="my-6 flex items-center gap-3 text-xs text-text-muted">
          <hr className="flex-1 border-white/10" />
          <span>or continue with email</span>
          <hr className="flex-1 border-white/10" />
        </div>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <Label htmlFor="email" className="text-text-secondary">Email</Label>
            <Input id="email" type="email" className="mt-1.5" {...register("email")} />
            <FieldError message={errors.email?.message} />
          </div>
          <div>
            <Label htmlFor="password" className="text-text-secondary">Password</Label>
            <Input id="password" type="password" className="mt-1.5" {...register("password")} />
            <FieldError message={errors.password?.message} />
          </div>
          <Controller
            name="rememberMe"
            control={control}
            render={({ field }) => (
              <RememberToggle checked={!!field.value} onChange={field.onChange} />
            )}
          />
          {apiError && <p className="text-sm text-danger">{apiError}</p>}
          {needsVerification && pendingEmail && (
            <p className="rounded-lg border border-amber-500/30 bg-amber-500/10 px-3 py-2 text-sm text-amber-100">
              Check your inbox for the verification code, or{" "}
              <Link
                href={`/verify-email?email=${encodeURIComponent(pendingEmail)}`}
                className="font-medium text-orange-300 underline"
              >
                enter it here
              </Link>
              .
            </p>
          )}
          <Button
            type="submit"
            className="w-full bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold hover:from-[#e0b85e] hover:to-[#D4A853]"
            disabled={isSubmitting}
          >
            {isSubmitting ? "Signing in…" : "Sign In →"}
          </Button>
        </form>
        <p className="mt-4 text-center text-sm text-text-secondary">
          <button type="button" onClick={() => setForgotOpen(true)} className="link-accent hover:underline">
            Forgot password?
          </button>
        </p>
        <p className="mt-4 text-center text-sm text-white/50">
          New to ExploreNEXT?{" "}
          <Link href="/register" className="font-medium text-[#D4A853] hover:underline">
            Create your account →
          </Link>
        </p>
      </GlassPanel>
      <ForgotPasswordPanel open={forgotOpen} onClose={() => setForgotOpen(false)} />
    </>
  );
}

export default function LoginPage() {
  return (
    <Suspense fallback={<GlassPanel><p className="text-text-secondary">Loading…</p></GlassPanel>}>
      <LoginForm />
    </Suspense>
  );
}
