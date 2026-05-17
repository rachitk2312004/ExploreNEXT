"use client";

import Link from "next/link";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { toast } from "sonner";
import { forgotPasswordSchema } from "@/lib/validations/auth";
import { forgotPassword } from "@/lib/api/auth";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card } from "@/components/ui/card";
import type { z } from "zod";

type FormData = z.infer<typeof forgotPasswordSchema>;

export default function ForgotPasswordPage() {
  const { register, handleSubmit, formState: { isSubmitting } } = useForm<FormData>({
    resolver: zodResolver(forgotPasswordSchema),
  });

  const onSubmit = async (data: FormData) => {
    try {
      await forgotPassword(data.email);
      toast.success("If the email exists, a reset link was sent");
    } catch {
      toast.error("Request failed");
    }
  };

  return (
    <Card>
      <h1 className="mb-2 font-display text-2xl font-semibold text-primary">Forgot password</h1>
      <p className="mb-6 text-sm text-text-secondary">We will email you a reset link</p>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div>
          <Label htmlFor="email">Email</Label>
          <Input id="email" type="email" {...register("email")} />
        </div>
        <Button type="submit" className="w-full" disabled={isSubmitting}>
          Send reset link
        </Button>
      </form>
      <p className="mt-6 text-center text-sm text-text-secondary">
        <Link href="/login" className="link-accent hover:underline">
          Back to login
        </Link>
      </p>
    </Card>
  );
}
