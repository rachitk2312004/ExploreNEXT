import { z } from "zod";
import { PARTNER_TYPE_OPTIONS } from "@/lib/constants/partner";

const partnerTypeValues = PARTNER_TYPE_OPTIONS.map((o) => o.value) as [string, ...string[]];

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

export const registerSchema = z
  .object({
    fullName: z.string().min(2, "Name required"),
    email: z.string().email("Invalid email"),
    password: passwordSchema,
    confirmPassword: z.string(),
    phoneNumber: z.string().regex(/^[0-9]{10,15}$/, "Invalid phone"),
    countryCode: z.string().optional(),
    role: z.enum(["USER", "PARTNER"]),
    businessName: z.string().optional(),
    businessType: z.enum(partnerTypeValues).optional(),
    businessAddress: z.string().optional(),
    contactNumber: z.string().optional(),
  })
  .refine((d) => d.password === d.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  })
  .superRefine((d, ctx) => {
    if (d.role !== "PARTNER") return;
    if (!d.businessName?.trim()) {
      ctx.addIssue({ code: "custom", message: "Business name is required", path: ["businessName"] });
    }
    if (!d.businessType) {
      ctx.addIssue({ code: "custom", message: "Select a business type", path: ["businessType"] });
    }
    if (!d.businessAddress?.trim()) {
      ctx.addIssue({ code: "custom", message: "Business address is required", path: ["businessAddress"] });
    }
    if (!d.contactNumber?.match(/^[0-9]{10,15}$/)) {
      ctx.addIssue({ code: "custom", message: "Valid contact number required", path: ["contactNumber"] });
    }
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
