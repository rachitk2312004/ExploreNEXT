"use client";

import Link from "next/link";
import { Suspense, useEffect, useState } from "react";
import { useForm, Controller } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useRouter, useSearchParams } from "next/navigation";
import { registerSchema } from "@/lib/validations/auth";
import { register as registerApi } from "@/lib/api/auth";
import { getApiErrorMessage } from "@/lib/api/errors";
import { BusinessTypeCards } from "@/components/partner/business-type-cards";
import type { PartnerType } from "@/lib/api/bookings";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { GlassPanel } from "@/components/design/glass-panel";
import { GoogleButton } from "@/components/auth/google-button";
import { RoleToggle } from "@/components/auth/role-toggle";
import { PasswordStrength } from "@/components/auth/password-strength";
import { FieldError } from "@/components/auth/field-error";
import type { RegistrationRole } from "@/lib/types";
import type { z } from "zod";

type FormData = z.infer<typeof registerSchema>;

function RegisterForm() {
  const router = useRouter();
  const params = useSearchParams();
  const {
    register,
    handleSubmit,
    watch,
    control,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      role: "USER",
      countryCode: "+91",
      businessType: "HOTEL_OWNER",
    },
  });

  const role = watch("role");
  const password = watch("password");
  const [apiError, setApiError] = useState<string | null>(null);

  useEffect(() => {
    if (params.get("role") === "partner") setValue("role", "PARTNER");
  }, [params, setValue]);

  const onSubmit = async (data: FormData) => {
    setApiError(null);
    try {
      const payload = {
        fullName: data.fullName.trim(),
        email: data.email.trim().toLowerCase(),
        password: data.password,
        phoneNumber: data.phoneNumber.trim(),
        countryCode: data.countryCode ?? "+91",
        role: data.role,
        ...(data.role === "PARTNER"
          ? {
              businessName: data.businessName?.trim(),
              businessType: data.businessType,
              businessAddress: data.businessAddress?.trim(),
              contactNumber: data.contactNumber?.trim(),
            }
          : {}),
      };
      const res = await registerApi(payload);
      if (!res.success) throw new Error(res.message);
      router.push(`/verify-email?email=${encodeURIComponent(data.email)}`);
    } catch (e: unknown) {
      setApiError(getApiErrorMessage(e, "Registration failed"));
    }
  };

  return (
    <GlassPanel className="max-h-[90vh] overflow-y-auto">
      <p className="font-mono-data text-xs uppercase tracking-[0.2em] text-orange-400">Join the journey</p>
      <h1 className="mt-2 font-display text-3xl font-semibold text-white">Create your account</h1>
      <p className="mt-2 text-sm text-text-secondary">Start exploring with AI-powered travel planning</p>
      <div className="mt-6">
        <GoogleButton />
      </div>
      <div className="my-6 flex items-center gap-3 text-xs text-text-muted">
        <hr className="flex-1 border-white/10" /> or <hr className="flex-1 border-white/10" />
      </div>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div>
          <Label className="text-text-secondary">Full name</Label>
          <Input className="mt-1.5" {...register("fullName")} />
          <FieldError message={errors.fullName?.message} />
        </div>
        <div>
          <Label className="text-text-secondary">Email</Label>
          <Input type="email" className="mt-1.5" {...register("email")} />
          <FieldError message={errors.email?.message} />
        </div>
        <div>
          <Label className="text-text-secondary">Password</Label>
          <Input type="password" className="mt-1.5" {...register("password")} />
          <PasswordStrength password={password ?? ""} />
          <FieldError message={errors.password?.message} />
        </div>
        <div>
          <Label className="text-text-secondary">Confirm password</Label>
          <Input type="password" className="mt-1.5" {...register("confirmPassword")} />
          <FieldError message={errors.confirmPassword?.message} />
        </div>
        <div>
          <Label className="text-text-secondary">Phone</Label>
          <Input className="mt-1.5" {...register("phoneNumber")} />
          <FieldError message={errors.phoneNumber?.message} />
        </div>
        <div>
          <Label className="mb-2 block text-text-secondary">I am a…</Label>
          <Controller
            name="role"
            control={control}
            render={({ field }) => (
              <RoleToggle value={field.value as RegistrationRole} onChange={field.onChange} />
            )}
          />
        </div>
        {role === "PARTNER" && (
          <>
            <div>
              <Label className="mb-3 block text-text-secondary">Business type</Label>
              <Controller
                name="businessType"
                control={control}
                render={({ field }) => (
                  <BusinessTypeCards
                    value={(field.value as PartnerType) ?? "HOTEL_OWNER"}
                    onChange={field.onChange}
                  />
                )}
              />
              <FieldError message={errors.businessType?.message} />
            </div>
            <div>
              <Label className="text-text-secondary">Business name</Label>
              <Input className="mt-1.5" {...register("businessName")} />
              <FieldError message={errors.businessName?.message} />
            </div>
            <div>
              <Label className="text-text-secondary">Business address</Label>
              <Input className="mt-1.5" {...register("businessAddress")} />
              <FieldError message={errors.businessAddress?.message} />
            </div>
            <div>
              <Label className="text-text-secondary">Contact number</Label>
              <Input className="mt-1.5" {...register("contactNumber")} />
              <FieldError message={errors.contactNumber?.message} />
            </div>
          </>
        )}
        {apiError && <p className="text-xs text-danger">{apiError}</p>}
        <Button type="submit" variant="glow" className="w-full" disabled={isSubmitting}>
          {isSubmitting ? "Creating…" : "Start exploring"}
        </Button>
      </form>
      <p className="mt-6 text-center text-sm text-text-secondary">
        Already have an account?{" "}
        <Link href="/login" className="link-accent hover:underline">
          Sign in
        </Link>
      </p>
    </GlassPanel>
  );
}

export default function RegisterPage() {
  return (
    <Suspense fallback={<GlassPanel><p className="text-text-secondary">Loading…</p></GlassPanel>}>
      <RegisterForm />
    </Suspense>
  );
}
