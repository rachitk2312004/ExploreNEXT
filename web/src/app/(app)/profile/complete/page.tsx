"use client";

import { useEffect, useState, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { motion, AnimatePresence } from "framer-motion";
import {
  User,
  Shield,
  Heart,
  Upload,
  Lock,
  Calendar,
  Globe,
} from "lucide-react";
import { completeProfile, uploadDocument } from "@/lib/api/users";
import { payForPremiumSubscription } from "@/lib/pay-subscription";
import { useAuthStore } from "@/store/auth-store";
import { TRAVEL_INTERESTS, type TravelInterest, type Gender, type IdentityType } from "@/lib/types";
import { INTEREST_META } from "@/lib/constants/interests";
import { NATIONALITIES } from "@/lib/constants/nationalities";
import { FREE_INCLUDES, PREMIUM_INCLUDES, PREMIUM_PRICE } from "@/lib/constants/subscription";
import {
  ID_DOCUMENT_ACCEPT,
  ID_DOCUMENT_FORMATS_LABEL,
  ID_DOCUMENT_MAX_SIZE_LABEL,
  validateIdDocument,
} from "@/lib/constants/upload";
import { OnboardingProgress } from "@/components/onboarding/onboarding-progress";
import { CelebrationOverlay } from "@/components/onboarding/celebration-overlay";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card } from "@/components/ui/card";
import { FieldError } from "@/components/auth/field-error";
import { cn } from "@/lib/utils";
import { aadhaarDigits, formatAadhaarDisplay, isValidAadhaar } from "@/lib/validation/aadhaar";
import { isPartnerUser } from "@/lib/auth-routing";

type Step = 0 | 1 | 2 | 3;

const SKIP_LATER_NOTE =
  "You can complete or update these details later from your Overview/Profile section.";

function FormField({
  label,
  children,
  error,
}: {
  label: ReactNode;
  children: ReactNode;
  error?: string;
}) {
  return (
    <div className="space-y-2">
      <Label className="block">{label}</Label>
      {children}
      <FieldError message={error} />
    </div>
  );
}

export default function CompleteProfilePage() {
  const router = useRouter();
  const user = useAuthStore((s) => s.user);
  const setUser = useAuthStore((s) => s.setUser);

  useEffect(() => {
    if (isPartnerUser(user)) {
      router.replace("/partner/dashboard");
    }
  }, [user, router]);

  const [step, setStep] = useState<Step>(0);
  const [showCelebration, setShowCelebration] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});

  const [dob, setDob] = useState("");
  const [gender, setGender] = useState<Gender | "">("");
  const [nationality, setNationality] = useState("");
  const [nationalityQuery, setNationalityQuery] = useState("");
  const [phone, setPhone] = useState("");

  const [identityType, setIdentityType] = useState<IdentityType | null>(null);
  const [aadhaarNumber, setAadhaarNumber] = useState("");
  const [passportNumber, setPassportNumber] = useState("");
  const [docFile, setDocFile] = useState<File | null>(null);
  const [docPreview, setDocPreview] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);

  const [interests, setInterests] = useState<TravelInterest[]>([]);
  const [plan, setPlan] = useState<"FREE" | "PREMIUM">("FREE");

  const filteredNationalities = NATIONALITIES.filter((n) =>
    n.toLowerCase().includes(nationalityQuery.toLowerCase())
  );
  const showNationalityList =
    nationalityQuery.length > 0 && !nationality && filteredNationalities.length > 0;

  const toggleInterest = (i: TravelInterest) => {
    setInterests((prev) =>
      prev.includes(i) ? prev.filter((x) => x !== i) : [...prev, i]
    );
  };

  const validateStep = (): boolean => {
    const e: Record<string, string> = {};
    if (step === 0) {
      if (user?.requiresPhoneNumber && !phone.match(/^[0-9]{10,15}$/)) {
        e.phone = "Valid phone number required";
      }
    }
    if (step === 1 && identityType) {
      if (identityType === "INDIAN" && aadhaarNumber && !isValidAadhaar(aadhaarNumber)) {
        e.aadhaar = "Enter a valid 12-digit Aadhaar number";
      }
      if (docFile) {
        const docError = validateIdDocument(docFile);
        if (docError) e.document = docError;
      }
    }
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleFile = (file: File | null) => {
    if (file) {
      const validationError = validateIdDocument(file);
      if (validationError) {
        setErrors({ document: validationError });
        return;
      }
    }
    setErrors((prev) => {
      const next = { ...prev };
      delete next.document;
      return next;
    });
    setDocFile(file);
    if (file) setDocPreview(URL.createObjectURL(file));
    else setDocPreview(null);
  };

  const skipStep = () => {
    if (step === 0 && user?.requiresPhoneNumber && !phone.match(/^[0-9]{10,15}$/)) {
      setErrors({ phone: "Phone number is required for your account" });
      return;
    }
    setErrors({});
    if (step < 3) setStep((s) => (s + 1) as Step);
    else void finish();
  };

  const next = async () => {
    if (!validateStep()) return;

    if (step === 1 && docFile && identityType) {
      setUploading(true);
      try {
        const docType = identityType === "INDIAN" ? "AADHAAR_FRONT" : "PASSPORT";
        const res = await uploadDocument(docFile, docType);
        if (res.data) setUser(res.data);
      } catch {
        setErrors({ document: "Upload failed. Try again." });
        setUploading(false);
        return;
      }
      setUploading(false);
    }

    if (step < 3) setStep((s) => (s + 1) as Step);
    else await finish();
  };

  const finish = async () => {
    setSubmitting(true);
    setErrors({});
    try {
      const res = await completeProfile({
        dateOfBirth: dob || undefined,
        gender: gender || undefined,
        nationality: nationality || undefined,
        phoneNumber: user?.requiresPhoneNumber ? phone : undefined,
        countryCode: "+91",
        interests: interests.length ? interests : undefined,
        identityType: identityType ?? undefined,
        aadhaarNumber:
          identityType === "INDIAN" && aadhaarNumber ? aadhaarDigits(aadhaarNumber) : undefined,
        passportNumber:
          identityType === "FOREIGN" && passportNumber.trim() ? passportNumber.trim() : undefined,
      });
      if (res.data) setUser(res.data);
      if (plan === "PREMIUM") {
        const up = await payForPremiumSubscription();
        if (up) setUser(up);
      }
      setShowCelebration(true);
    } catch {
      setErrors({ form: "Could not save profile. Please try again." });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto max-w-3xl pb-4">
      <OnboardingProgress step={step} />
      <AnimatePresence mode="wait">
        {step === 0 && (
          <motion.div key="s0" initial={{ opacity: 0, x: 12 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -12 }}>
            <Card>
              <div className="mb-6 flex items-center gap-3">
                <span className="flex h-10 w-10 items-center justify-center rounded-full bg-primary/8">
                  <User className="h-5 w-5 text-primary" />
                </span>
                <div>
                  <h1 className="font-display text-xl font-semibold text-primary">Personal info</h1>
                  <p className="text-sm text-text-secondary">Your profile helps us plan trips just for you</p>
                </div>
              </div>
              <div className="space-y-6">
                <FormField
                  label={
                    <span className="inline-flex items-center gap-1.5">
                      <Calendar className="h-3.5 w-3.5 shrink-0" />
                      Date of birth
                    </span>
                  }
                  error={errors.dob}
                >
                  <Input
                    type="date"
                    className="block w-full"
                    value={dob}
                    onChange={(e) => setDob(e.target.value)}
                  />
                </FormField>
                <FormField label="Gender" error={errors.gender}>
                  <div className="grid grid-cols-3 gap-2" role="group" aria-label="Gender">
                    {(["MALE", "FEMALE", "OTHER"] as Gender[]).map((g) => (
                      <button
                        key={g}
                        type="button"
                        onClick={() => setGender(g)}
                        className={cn("chip min-h-11 w-full justify-center", gender === g && "chip-active")}
                      >
                        {g.charAt(0) + g.slice(1).toLowerCase()}
                      </button>
                    ))}
                  </div>
                </FormField>
                <FormField
                  label={
                    <span className="inline-flex items-center gap-1.5">
                      <Globe className="h-3.5 w-3.5 shrink-0" />
                      Nationality
                    </span>
                  }
                  error={errors.nationality}
                >
                  <Input
                    placeholder="Search nationality…"
                    autoComplete="off"
                    value={nationalityQuery || nationality}
                    onChange={(e) => {
                      setNationalityQuery(e.target.value);
                      setNationality("");
                    }}
                  />
                  {showNationalityList && (
                    <ul className="max-h-40 overflow-y-auto rounded-xl border border-border bg-surface shadow-md">
                      {filteredNationalities.map((n) => (
                        <li key={n}>
                          <button
                            type="button"
                            className="w-full px-4 py-2.5 text-left text-sm hover:bg-background"
                            onClick={() => {
                              setNationality(n);
                              setNationalityQuery(n);
                            }}
                          >
                            {n}
                          </button>
                        </li>
                      ))}
                    </ul>
                  )}
                </FormField>
                {user?.requiresPhoneNumber && (
                  <FormField label="Phone number" error={errors.phone}>
                    <Input
                      type="tel"
                      inputMode="numeric"
                      placeholder="10-digit mobile number"
                      value={phone}
                      onChange={(e) => setPhone(e.target.value.replace(/\D/g, "").slice(0, 15))}
                    />
                  </FormField>
                )}
              </div>
            </Card>
          </motion.div>
        )}

        {step === 1 && (
          <motion.div key="s1" initial={{ opacity: 0, x: 12 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -12 }}>
            <Card>
              <h1 className="font-display text-xl font-semibold text-primary">Verify your identity</h1>
              <p className="mt-1 text-sm text-text-secondary">Optional for now — helps with bookings and payouts</p>
              <div className="mt-6 grid gap-4 sm:grid-cols-2">
                <button
                  type="button"
                  onClick={() => {
                    setIdentityType("INDIAN");
                    setPassportNumber("");
                    handleFile(null);
                  }}
                  className={cn(
                    "rounded-[14px] border-2 p-5 text-left transition-all",
                    identityType === "INDIAN" ? "border-primary bg-primary/5" : "border-border hover:border-primary/30"
                  )}
                >
                  <p className="font-semibold text-primary">Indian Citizen</p>
                  <p className="mt-1 text-sm text-text-secondary">Aadhaar card</p>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setIdentityType("FOREIGN");
                    setAadhaarNumber("");
                    handleFile(null);
                  }}
                  className={cn(
                    "rounded-[14px] border-2 p-5 text-left transition-all",
                    identityType === "FOREIGN" ? "border-primary bg-primary/5" : "border-border hover:border-primary/30"
                  )}
                >
                  <p className="font-semibold text-primary">Foreign National</p>
                  <p className="mt-1 text-sm text-text-secondary">Passport</p>
                </button>
              </div>
              {identityType && (
                <div className="mt-6 space-y-6">
                  {identityType === "INDIAN" ? (
                    <FormField label="Aadhaar number" error={errors.aadhaar}>
                      <Input
                        type="text"
                        inputMode="numeric"
                        autoComplete="off"
                        placeholder="XXXX XXXX XXXX"
                        maxLength={14}
                        value={formatAadhaarDisplay(aadhaarNumber)}
                        onChange={(e) => setAadhaarNumber(aadhaarDigits(e.target.value))}
                      />
                      <p className="text-xs text-text-secondary">
                        12-digit number on your Aadhaar card (first digit cannot be 0 or 1)
                      </p>
                    </FormField>
                  ) : (
                    <FormField label="Passport number" error={errors.passport}>
                      <Input
                        type="text"
                        autoComplete="off"
                        placeholder="e.g. A1234567"
                        value={passportNumber}
                        onChange={(e) => setPassportNumber(e.target.value.toUpperCase())}
                      />
                    </FormField>
                  )}

                  <FormField
                    label={identityType === "INDIAN" ? "Upload Aadhaar card" : "Upload passport"}
                    error={errors.document}
                  >
                    <label
                      className="flex min-h-[140px] cursor-pointer flex-col items-center justify-center rounded-[14px] border-2 border-dashed border-border bg-background p-6 transition-colors hover:border-accent/50"
                      onDragOver={(e) => e.preventDefault()}
                      onDrop={(e) => {
                        e.preventDefault();
                        handleFile(e.dataTransfer.files[0] ?? null);
                      }}
                    >
                      <input
                        type="file"
                        accept={ID_DOCUMENT_ACCEPT}
                        className="hidden"
                        onChange={(e) => handleFile(e.target.files?.[0] ?? null)}
                      />
                      {docPreview ? (
                        // eslint-disable-next-line @next/next/no-img-element
                        <img src={docPreview} alt="" className="max-h-24 rounded-lg object-cover" />
                      ) : (
                        <>
                          <Upload className="h-8 w-8 text-text-secondary" />
                          <p className="mt-2 text-sm font-medium text-primary">Drag & drop or click to upload</p>
                          <p className="mt-1 text-xs text-text-secondary">
                            Accepted formats: {ID_DOCUMENT_FORMATS_LABEL}. Max size: {ID_DOCUMENT_MAX_SIZE_LABEL}.
                          </p>
                        </>
                      )}
                    </label>
                  </FormField>
                </div>
              )}
              <FieldError message={errors.identity} />
              <p className="mt-4 flex items-center gap-2 text-xs text-text-secondary">
                <Lock className="h-3.5 w-3.5 text-success" />
                <Shield className="h-3.5 w-3.5" />
                Your data is encrypted and never shared
              </p>
            </Card>
          </motion.div>
        )}

        {step === 2 && (
          <motion.div key="s2" initial={{ opacity: 0, x: 12 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -12 }}>
            <Card>
              <div className="mb-4 flex items-center gap-3">
                <Heart className="h-5 w-5 text-accent" />
                <div>
                  <h1 className="font-display text-xl font-semibold text-primary">Travel preferences</h1>
                  <p className="text-sm text-text-secondary">Optional — pick interests to personalize recommendations</p>
                </div>
              </div>
              <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
                {TRAVEL_INTERESTS.map((key) => {
                  const meta = INTEREST_META[key];
                  const Icon = meta.icon;
                  const selected = interests.includes(key);
                  return (
                    <button
                      key={key}
                      type="button"
                      onClick={() => toggleInterest(key)}
                      className={cn(
                        "flex items-center gap-2 rounded-[12px] border border-border bg-surface px-3 py-2.5 text-left text-sm transition-all duration-[250ms]",
                        selected && "interest-tag-selected"
                      )}
                    >
                      <Icon className="h-4 w-4 shrink-0" strokeWidth={1.75} />
                      {meta.label}
                    </button>
                  );
                })}
              </div>
              <FieldError message={errors.interests} />
            </Card>
          </motion.div>
        )}

        {step === 3 && (
          <motion.div key="s3" initial={{ opacity: 0, x: 12 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -12 }}>
            <h1 className="font-display text-xl font-semibold text-primary">Choose your plan</h1>
            <div className="mt-6 grid gap-4 sm:grid-cols-2">
              <button
                type="button"
                onClick={() => setPlan("FREE")}
                className={cn(
                  "rounded-[14px] border-2 p-6 text-left transition-all",
                  plan === "FREE" ? "border-primary bg-primary/5" : "border-border"
                )}
              >
                <p className="font-display text-lg font-semibold text-primary">Free</p>
                <p className="mt-1 font-mono-data text-2xl font-semibold">₹0</p>
                <ul className="mt-4 max-h-48 space-y-1.5 overflow-y-auto text-sm text-text-secondary">
                  {FREE_INCLUDES.map((f) => (
                    <li key={f}>✓ {f}</li>
                  ))}
                </ul>
              </button>
              <button
                type="button"
                onClick={() => setPlan("PREMIUM")}
                className={cn(
                  "premium-card premium-glow p-6 text-left transition-all",
                  plan === "PREMIUM" ? "ring-2 ring-accent" : "opacity-90"
                )}
              >
                <span className="rounded-full bg-accent px-2 py-0.5 text-xs font-medium text-white">Most Popular</span>
                <p className="mt-2 font-display text-lg font-semibold text-primary">Premium</p>
                <p className="font-mono-data text-2xl font-semibold text-accent">₹{PREMIUM_PRICE}<span className="text-sm font-normal text-text-secondary">/mo</span></p>
                <ul className="mt-4 max-h-48 space-y-1.5 overflow-y-auto text-sm text-text-secondary">
                  {PREMIUM_INCLUDES.map((f) => (
                    <li key={f}>✓ {f}</li>
                  ))}
                </ul>
              </button>
            </div>
            <FieldError message={errors.form} />
          </motion.div>
        )}
      </AnimatePresence>

      <div className="sticky bottom-[5.5rem] z-20 -mx-4 mt-8 flex flex-col gap-3 border-t border-white/10 bg-background/95 px-4 py-4 backdrop-blur-md lg:static lg:mx-0 lg:border-0 lg:bg-transparent lg:px-0 lg:py-0 lg:backdrop-blur-none">
        {step < 3 && (
          <p className="text-center text-xs text-text-secondary lg:text-left">{SKIP_LATER_NOTE}</p>
        )}
        <div className="flex gap-3">
          {step > 0 && (
            <Button type="button" variant="outline" onClick={() => setStep((s) => (s - 1) as Step)}>
              Back
            </Button>
          )}
          {step < 3 && (
            <Button type="button" variant="ghost" className="shrink-0" onClick={skipStep}>
              Skip for now
            </Button>
          )}
          <Button
            type="button"
            className="flex-1"
            disabled={submitting || uploading}
            onClick={next}
          >
            {uploading ? "Uploading…" : submitting ? "Saving…" : step === 3 ? (plan === "PREMIUM" ? `Go Premium — ₹${PREMIUM_PRICE}/mo` : "Start Free") : "Continue"}
          </Button>
        </div>
      </div>

      <AnimatePresence>
        {showCelebration && (
          <CelebrationOverlay onDone={() => router.push("/dashboard")} />
        )}
      </AnimatePresence>
    </div>
  );
}
