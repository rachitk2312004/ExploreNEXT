import { z } from "zod";

const passwordSchema = z
  .string()
  .min(8, "At least 8 characters")
  .regex(/[A-Z]/, "Include uppercase")
  .regex(/[a-z]/, "Include lowercase")
  .regex(/\d/, "Include a number")
  .regex(/[@$!%*?&#^()_+\-=\\[\]{};':\"\\|,.<>/?]/, "Include special character");

export const loginSchema = z.object({
  email: z.string().email("Invalid email"),
  password: z.string().min(1, "Password required"),
  rememberMe: z.boolean().optional(),
});

// Phase 1: partner business details are no longer collected at registration.
// The PARTNER role is assigned here; business info is captured during the
// booking-service onboarding wizard (/partner/onboard).
export const registerSchema = z
  .object({
    fullName: z.string().min(2, "Name required"),
    email: z.string().email("Invalid email"),
    password: passwordSchema,
    confirmPassword: z.string(),
    phoneNumber: z.string().regex(/^[0-9]{10,15}$/, "Invalid phone"),
    countryCode: z.string().optional(),
    role: z.enum(["USER", "PARTNER"]),
  })
  .refine((d) => d.password === d.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  });

export const forgotPasswordSchema = z.object({
  email: z.string().email("Invalid email"),
});

export const resetPasswordSchema = z
  .object({
    newPassword: passwordSchema,
    confirmPassword: z.string(),
  })
  .refine((d) => d.newPassword === d.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  });
