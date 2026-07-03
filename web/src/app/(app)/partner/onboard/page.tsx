"use client";

import { useState } from "react";
import Link from "next/link";
import { motion, AnimatePresence } from "framer-motion";
import { PartnerWizardProgress } from "@/components/partner/partner-wizard-progress";
import { BusinessTypeCards } from "@/components/partner/business-type-cards";
import { DocumentUploadZone, type UploadedFile } from "@/components/partner/document-upload-zone";
import { PartnerStatusTracker } from "@/components/partner/partner-status-tracker";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { FieldError } from "@/components/auth/field-error";
import { IndiaLocationFields } from "@/components/forms/india-location-fields";
import {
  registerPartner,
  uploadPartnerDocument,
  type PartnerType,
} from "@/lib/api/bookings";
import { getCurrentUser } from "@/lib/api/users";
import { useAuthStore } from "@/store/auth-store";
import { partnerTypeLabel } from "@/lib/constants/partner";

const slide = {
  initial: { opacity: 0, x: 32 },
  animate: { opacity: 1, x: 0 },
  exit: { opacity: 0, x: -32 },
};

function simulateUpload(file: File, onProgress: (p: number) => void): Promise<void> {
  return new Promise((resolve) => {
    let p = 0;
    const t = setInterval(() => {
      p += 20;
      onProgress(Math.min(p, 100));
      if (p >= 100) {
        clearInterval(t);
        resolve();
      }
    }, 120);
  });
}

export default function PartnerOnboardPage() {
  const setUser = useAuthStore((s) => s.setUser);
  const [step, setStep] = useState(0);
  const [submitted, setSubmitted] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [declared, setDeclared] = useState(false);

  const [partnerType, setPartnerType] = useState<PartnerType>("HOTEL_OWNER");
  const [form, setForm] = useState({
    businessName: "",
    ownerName: "",
    contactPhone: "",
    contactEmail: "",
    city: "",
    state: "",
    addressLine1: "",
    taxId: "",
    licenseNumber: "",
  });
  const [idFiles, setIdFiles] = useState<UploadedFile[]>([]);
  const [licenseFiles, setLicenseFiles] = useState<UploadedFile[]>([]);

  const addFile = (
    file: File,
    setter: React.Dispatch<React.SetStateAction<UploadedFile[]>>
  ) => {
    const id = `${Date.now()}-${file.name}`;
    const preview = file.type.startsWith("image/") ? URL.createObjectURL(file) : undefined;
    setter((prev) => [...prev, { id, file, progress: 0, preview }]);
    simulateUpload(file, (p) => {
      setter((prev) => prev.map((f) => (f.id === id ? { ...f, progress: p } : f)));
    });
  };

  const submit = async () => {
    if (!declared) {
      setError("Please accept the declaration");
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const res = await registerPartner({
        businessName: form.businessName,
        partnerType,
        contactEmail: form.contactEmail,
        contactPhone: form.contactPhone,
        addressLine1: form.addressLine1,
        city: form.city,
        state: form.state,
        country: "India",
        taxId: form.taxId || undefined,
        termsAccepted: declared,
      });
      const partnerId = res.data?.id;
      if (partnerId) {
        for (const f of idFiles) {
          if (f.progress >= 100) {
            await uploadPartnerDocument(partnerId, f.file, "ID_PROOF").catch(() => undefined);
          }
        }
        for (const f of licenseFiles) {
          if (f.progress >= 100) {
            await uploadPartnerDocument(partnerId, f.file, "BUSINESS_LICENSE").catch(() => undefined);
          }
        }
      }
      // Refresh the session so bookingPartnerId is populated and the Hub nav unlocks.
      await getCurrentUser()
        .then((me) => setUser(me.data))
        .catch(() => undefined);
      setSubmitted(true);
    } catch {
      setError("Registration failed. You may already have a partner profile.");
    } finally {
      setLoading(false);
    }
  };

  if (submitted) {
    return (
      <div className="mx-auto max-w-2xl">
        <PartnerStatusTracker status="PENDING" />
        <div className="mt-8 flex flex-wrap justify-center gap-3">
          <Link href="/dashboard">
            <Button variant="outline">Back to home</Button>
          </Link>
          <Link href="/partner/dashboard">
            <Button>Partner dashboard</Button>
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-3xl pb-4">
      <PartnerWizardProgress step={step} />
      <h1 className="font-display text-2xl font-semibold text-primary sm:text-3xl">Partner onboarding</h1>
      <p className="mt-1 text-text-secondary">List stays, transport & experiences on Explore Next</p>

      <AnimatePresence mode="wait">
        {step === 0 && (
          <motion.div key="s0" {...slide} className="mt-8">
            <p className="mb-4 text-sm text-text-secondary">Choose your business type</p>
            <BusinessTypeCards value={partnerType} onChange={setPartnerType} />
          </motion.div>
        )}
        {step === 1 && (
          <motion.div key="s1" {...slide}>
            <Card className="mt-8 space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="space-y-2">
                  <Label>Business name</Label>
                  <Input required value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} />
                </div>
                <div className="space-y-2">
                  <Label>Owner name</Label>
                  <Input value={form.ownerName} onChange={(e) => setForm({ ...form, ownerName: e.target.value })} />
                </div>
              </div>
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="space-y-2">
                  <Label>Phone</Label>
                  <Input value={form.contactPhone} onChange={(e) => setForm({ ...form, contactPhone: e.target.value })} />
                </div>
                <div className="space-y-2">
                  <Label>Email</Label>
                  <Input type="email" required value={form.contactEmail} onChange={(e) => setForm({ ...form, contactEmail: e.target.value })} />
                </div>
              </div>
              <IndiaLocationFields
                state={form.state}
                city={form.city}
                onChange={({ state, city }) => setForm((f) => ({ ...f, state, city }))}
                stateError={fieldErrors.state}
                cityError={fieldErrors.city}
                className="sm:col-span-2"
              />
              <div className="space-y-2">
                <Label>Address</Label>
                <Input value={form.addressLine1} onChange={(e) => setForm({ ...form, addressLine1: e.target.value })} />
              </div>
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="space-y-2">
                  <Label>GST number (optional)</Label>
                  <Input value={form.taxId} onChange={(e) => setForm({ ...form, taxId: e.target.value })} />
                </div>
                <div className="space-y-2">
                  <Label>Business license number (optional)</Label>
                  <Input value={form.licenseNumber} onChange={(e) => setForm({ ...form, licenseNumber: e.target.value })} />
                </div>
              </div>
              <FieldError message={error ?? undefined} />
            </Card>
          </motion.div>
        )}
        {step === 2 && (
          <motion.div key="s2" {...slide} className="mt-8 space-y-8">
            <DocumentUploadZone
              label="Identity proof"
              hint="Aadhaar, PAN, or Passport"
              files={idFiles}
              onAdd={(f) => addFile(f, setIdFiles)}
              onRemove={(id) => setIdFiles((p) => p.filter((x) => x.id !== id))}
            />
            <DocumentUploadZone
              label="Business license / registration"
              files={licenseFiles}
              onAdd={(f) => addFile(f, setLicenseFiles)}
              onRemove={(id) => setLicenseFiles((p) => p.filter((x) => x.id !== id))}
            />
          </motion.div>
        )}
        {step === 3 && (
          <motion.div key="s3" {...slide}>
            <Card className="mt-8 space-y-4">
              <h2 className="font-display text-lg font-semibold text-primary">Review & submit</h2>
              <ul className="space-y-2 text-sm text-text-secondary">
                <li><strong className="text-primary">Type:</strong> {partnerTypeLabel(partnerType)}</li>
                <li><strong className="text-primary">Business:</strong> {form.businessName}</li>
                <li><strong className="text-primary">Contact:</strong> {form.contactEmail} · {form.contactPhone}</li>
                <li><strong className="text-primary">Location:</strong> {form.city}, {form.state}</li>
                <li><strong className="text-primary">Documents:</strong> {idFiles.length + licenseFiles.length} file(s)</li>
              </ul>
              <label className="flex items-start gap-3 text-sm">
                <input type="checkbox" checked={declared} onChange={(e) => setDeclared(e.target.checked)} className="mt-1" />
                <span className="text-text-secondary">
                  I declare that the information provided is accurate and I agree to Explore Next partner terms.
                </span>
              </label>
              <FieldError message={error ?? undefined} />
              <Button className="w-full" size="lg" onClick={submit} disabled={loading}>
                {loading ? "Submitting…" : "Submit for review"}
              </Button>
            </Card>
          </motion.div>
        )}
      </AnimatePresence>

      {step < 3 && (
        <div className="sticky bottom-[5.5rem] z-20 -mx-4 mt-8 flex justify-between gap-3 border-t border-white/10 bg-background/95 px-4 py-4 backdrop-blur-md lg:static lg:mx-0 lg:border-0 lg:bg-transparent lg:px-0 lg:py-0 lg:backdrop-blur-none">
          <Button variant="outline" disabled={step === 0} onClick={() => setStep((s) => s - 1)}>
            Back
          </Button>
          <Button
            onClick={() => {
              if (step === 1) {
                const e: Record<string, string> = {};
                if (!form.businessName.trim()) e.businessName = "Business name is required";
                if (!form.contactEmail.trim()) e.contactEmail = "Email is required";
                if (!form.state) e.state = "Select a state";
                if (!form.city) e.city = "Select a city";
                if (Object.keys(e).length > 0) {
                  setFieldErrors(e);
                  setError("Please complete all required fields");
                  return;
                }
                setFieldErrors({});
              }
              setError(null);
              setStep((s) => s + 1);
            }}
          >
            Continue
          </Button>
        </div>
      )}
      {step === 3 && (
        <Button variant="outline" className="mt-4" onClick={() => setStep(2)}>
          Back
        </Button>
      )}
    </div>
  );
}
