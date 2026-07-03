"use client";

import { use, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  getTrip,
  addMember,
  removeMember,
  listSavedMembers,
  uploadMemberIdProof,
  type IdProofType,
  type SavedMember,
} from "@/lib/api/trips";
import { FieldError } from "@/components/auth/field-error";
import { aadhaarDigits, formatAadhaarDisplay, isValidAadhaar } from "@/lib/validation/aadhaar";
import { ArrowLeft, Plus, Upload, UserPlus, X } from "lucide-react";
import { cn } from "@/lib/utils";

function isValidPassport(value: string): boolean {
  const v = value.trim().toUpperCase();
  return v.length >= 6 && v.length <= 12 && /^[A-Z0-9]+$/.test(v);
}

function resetAddForm(
  setters: {
    setFullName: (v: string) => void;
    setAge: (v: string) => void;
    setIdType: (v: IdProofType) => void;
    setIdNumber: (v: string) => void;
    setIdFile: (v: File | null) => void;
    setIdPreview: (v: string | null) => void;
    setError: (v: string | null) => void;
    setFieldErrors: (v: Record<string, string>) => void;
  }
) {
  setters.setFullName("");
  setters.setAge("");
  setters.setIdType("AADHAAR");
  setters.setIdNumber("");
  setters.setIdFile(null);
  setters.setIdPreview(null);
  setters.setError(null);
  setters.setFieldErrors({});
}

export default function TripMembersPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const qc = useQueryClient();
  const [panelOpen, setPanelOpen] = useState(false);
  const [importOpen, setImportOpen] = useState(false);
  const [fullName, setFullName] = useState("");
  const [age, setAge] = useState("");
  const [idType, setIdType] = useState<IdProofType>("AADHAAR");
  const [idNumber, setIdNumber] = useState("");
  const [idFile, setIdFile] = useState<File | null>(null);
  const [idPreview, setIdPreview] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const { data } = useQuery({
    queryKey: ["trip", id],
    queryFn: () => getTrip(id),
  });

  const { data: saved } = useQuery({
    queryKey: ["saved-members"],
    queryFn: () => listSavedMembers(),
    enabled: importOpen,
  });

  const trip = data?.data;
  const members = trip?.members ?? [];

  const closePanels = () => {
    setPanelOpen(false);
    setImportOpen(false);
    resetAddForm({
      setFullName,
      setAge,
      setIdType,
      setIdNumber,
      setIdFile,
      setIdPreview,
      setError,
      setFieldErrors,
    });
  };

  const handleIdFile = (file: File | null) => {
    if (idPreview) URL.revokeObjectURL(idPreview);
    setIdFile(file);
    if (file && file.type.startsWith("image/")) {
      setIdPreview(URL.createObjectURL(file));
    } else {
      setIdPreview(null);
    }
  };

  const validateAddForm = (): boolean => {
    const e: Record<string, string> = {};
    if (!fullName.trim()) e.fullName = "Name is required";
    if (age.trim()) {
      const n = parseInt(age, 10);
      if (!Number.isFinite(n) || n < 1 || n > 120) e.age = "Enter a valid age (1–120)";
    }
    if (idType === "AADHAAR") {
      if (!idNumber.trim()) e.idNumber = "Aadhaar number is required";
      else if (!isValidAadhaar(idNumber)) e.idNumber = "Enter a valid 12-digit Aadhaar number";
    } else {
      if (!idNumber.trim()) e.idNumber = "Passport number is required";
      else if (!isValidPassport(idNumber)) e.idNumber = "Enter a valid passport number (6–12 characters)";
    }
    if (!idFile) e.document = "Upload a photo or PDF of the ID proof";
    setFieldErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleAdd = async () => {
    if (!validateAddForm()) return;
    setError(null);
    setSaving(true);
    try {
      const added = await addMember(id, {
        fullName: fullName.trim(),
        idProofType: idType,
        idNumber: idType === "AADHAAR" ? aadhaarDigits(idNumber) : idNumber.trim().toUpperCase(),
      });
      const memberId = added.data?.id;
      if (memberId && idFile) {
        try {
          await uploadMemberIdProof(id, memberId, idFile);
        } catch {
          setError("Member saved, but ID upload failed. You can retry from this page.");
          qc.invalidateQueries({ queryKey: ["trip", id] });
          setSaving(false);
          return;
        }
      }
      closePanels();
      qc.invalidateQueries({ queryKey: ["trip", id] });
    } catch {
      setError("Could not add member");
    } finally {
      setSaving(false);
    }
  };

  const handleImport = async (savedMember: SavedMember) => {
    setSaving(true);
    setError(null);
    try {
      await addMember(id, {
        fullName: savedMember.fullName,
        age: savedMember.age,
        idProofType: savedMember.idProofType ?? "AADHAAR",
        idNumber: savedMember.idNumber,
        savedMemberId: savedMember.id,
      });
      setImportOpen(false);
      qc.invalidateQueries({ queryKey: ["trip", id] });
    } catch {
      setError("Could not import member");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <main className="mx-auto max-w-4xl px-4 pb-20">
        <Link href={`/trips/${id}`} className="inline-flex items-center gap-1 text-sm link-accent">
          <ArrowLeft className="h-4 w-4" /> Back to itinerary
        </Link>
        <h1 className="mt-4 font-display text-3xl font-semibold text-primary">Trip members</h1>
        <p className="mt-1 text-text-secondary">{trip?.destinationCity ?? "Trip"}</p>

        <div className="mt-8 grid gap-4 sm:grid-cols-2">
          {members.map((m) => (
            <article key={m.id} className="card-tactile p-5">
              <div className="flex items-center gap-4">
                <div className="flex h-14 w-14 items-center justify-center rounded-full bg-primary/10 text-lg font-semibold text-primary">
                  {m.fullName.charAt(0)}
                </div>
                <div className="flex-1">
                  <p className="font-semibold text-primary">{m.fullName}</p>
                  {m.age != null && <p className="text-sm text-text-secondary">Age {m.age}</p>}
                  <span className="mt-1 inline-block rounded-full bg-background px-2 py-0.5 text-xs text-text-secondary">
                    ID on file{m.idProofUploaded ? " ✓" : ""}
                  </span>
                </div>
              </div>
              <div className="mt-4 flex gap-2">
                <Button variant="outline" size="sm" className="flex-1" disabled={!m.idProofUploaded}>
                  View ID
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  className="text-danger"
                  onClick={async () => {
                    await removeMember(id, m.id);
                    qc.invalidateQueries({ queryKey: ["trip", id] });
                  }}
                >
                  Remove
                </Button>
              </div>
            </article>
          ))}
        </div>

        <div className="mt-8 flex flex-wrap gap-3">
          <Button
            className="gap-2"
            onClick={() => {
              resetAddForm({
                setFullName,
                setAge,
                setIdType,
                setIdNumber,
                setIdFile,
                setIdPreview,
                setError,
                setFieldErrors,
              });
              setPanelOpen(true);
              setImportOpen(false);
            }}
          >
            <Plus className="h-4 w-4" /> Add member
          </Button>
          <Button
            variant="outline"
            className="gap-2"
            onClick={() => {
              setImportOpen(true);
              setPanelOpen(false);
            }}
          >
            <UserPlus className="h-4 w-4" /> Import from past trip
          </Button>
        </div>

        {(panelOpen || importOpen) && (
          <>
            <button
              type="button"
              className="fixed inset-0 z-40 bg-black/40"
              aria-label="Close panel"
              onClick={closePanels}
            />
            <div
              className={cn(
                "fixed inset-y-0 right-0 z-50 flex w-full max-w-md flex-col border-l border-border bg-surface shadow-[var(--shadow-elevated)]"
              )}
            >
              <div className="flex items-center justify-between border-b border-border px-6 py-4">
                <h2 className="font-display text-xl font-semibold text-primary">
                  {importOpen ? "Import members" : "Add member"}
                </h2>
                <button
                  type="button"
                  onClick={closePanels}
                  className="rounded-lg p-1 text-text-secondary hover:bg-background"
                  aria-label="Close"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>

              <div className="flex-1 overflow-y-auto px-6 py-5">
                {importOpen ? (
                  <ul className="space-y-2">
                    {saved?.data && saved.data.length > 0 ? (
                      saved.data.map((s) => (
                        <li key={s.id}>
                          <button
                            type="button"
                            disabled={saving}
                            className="w-full rounded-[12px] border border-border p-3 text-left transition-colors hover:border-accent/40 hover:bg-background"
                            onClick={() => handleImport(s)}
                          >
                            <p className="font-medium text-primary">{s.fullName}</p>
                            <p className="mt-0.5 text-xs text-text-secondary">
                              {s.age != null ? `Age ${s.age}` : "Age not set"}
                              {s.idProofType
                                ? ` · ${s.idProofType === "AADHAAR" ? "Aadhaar" : "Passport"}`
                                : ""}
                              {s.idNumber
                                ? ` · ${s.idProofType === "AADHAAR" ? formatAadhaarDisplay(s.idNumber) : s.idNumber}`
                                : ""}
                            </p>
                          </button>
                        </li>
                      ))
                    ) : (
                      <p className="text-sm text-text-secondary">No saved members from previous trips yet.</p>
                    )}
                  </ul>
                ) : (
                  <div className="space-y-5">
                    <div>
                      <Label htmlFor="member-full-name">Full name</Label>
                      <Input
                        id="member-full-name"
                        className="mt-1.5"
                        placeholder="As on government ID"
                        value={fullName}
                        onChange={(e) => setFullName(e.target.value)}
                      />
                      <FieldError message={fieldErrors.fullName} />
                    </div>

                    <div>
                      <Label htmlFor="member-age">Age</Label>
                      <Input
                        id="member-age"
                        className="mt-1.5"
                        type="number"
                        min={1}
                        max={120}
                        placeholder="e.g. 35"
                        value={age}
                        onChange={(e) => setAge(e.target.value)}
                      />
                      <p className="mt-1 text-xs text-text-secondary">
                        Used for room planning — children 11 and under share with parents; 12+ may need a
                        triple room.
                      </p>
                      <FieldError message={fieldErrors.age} />
                    </div>

                    <div>
                      <Label htmlFor="member-id-type">ID type</Label>
                      <select
                        id="member-id-type"
                        className="mt-1.5 w-full rounded-[12px] border border-border bg-surface px-3 py-2.5 text-sm text-primary"
                        value={idType}
                        onChange={(e) => {
                          setIdType(e.target.value as IdProofType);
                          setIdNumber("");
                          setFieldErrors((prev) => {
                            const next = { ...prev };
                            delete next.idNumber;
                            return next;
                          });
                        }}
                      >
                        <option value="AADHAAR">Aadhaar</option>
                        <option value="PASSPORT">Passport</option>
                      </select>
                    </div>

                    <div>
                      <Label htmlFor="member-id-number">
                        {idType === "AADHAAR" ? "Aadhaar number" : "Passport number"}
                      </Label>
                      {idType === "AADHAAR" ? (
                        <Input
                          id="member-id-number"
                          className="mt-1.5 font-mono-data"
                          type="text"
                          inputMode="numeric"
                          autoComplete="off"
                          placeholder="XXXX XXXX XXXX"
                          maxLength={14}
                          value={formatAadhaarDisplay(idNumber)}
                          onChange={(e) => setIdNumber(aadhaarDigits(e.target.value))}
                        />
                      ) : (
                        <Input
                          id="member-id-number"
                          className="mt-1.5 font-mono-data uppercase"
                          type="text"
                          autoComplete="off"
                          placeholder="e.g. A1234567"
                          maxLength={12}
                          value={idNumber}
                          onChange={(e) => setIdNumber(e.target.value.toUpperCase())}
                        />
                      )}
                      <p className="mt-1 text-xs text-text-secondary">
                        {idType === "AADHAAR"
                          ? "12-digit number on the Aadhaar card"
                          : "As printed on the passport (6–12 letters or digits)"}
                      </p>
                      <FieldError message={fieldErrors.idNumber} />
                    </div>

                    <div>
                      <Label>
                        {idType === "AADHAAR" ? "Upload Aadhaar card" : "Upload passport"}
                      </Label>
                      <label
                        className={cn(
                          "mt-1.5 flex min-h-[140px] cursor-pointer flex-col items-center justify-center rounded-[14px] border-2 border-dashed p-4 transition-colors",
                          fieldErrors.document
                            ? "border-danger/50 bg-danger/5"
                            : "border-border bg-background hover:border-accent/50"
                        )}
                        onDragOver={(e) => e.preventDefault()}
                        onDrop={(e) => {
                          e.preventDefault();
                          handleIdFile(e.dataTransfer.files[0] ?? null);
                        }}
                      >
                        <input
                          type="file"
                          accept="image/*,.pdf"
                          className="hidden"
                          onChange={(e) => handleIdFile(e.target.files?.[0] ?? null)}
                        />
                        {idPreview ? (
                          // eslint-disable-next-line @next/next/no-img-element
                          <img
                            src={idPreview}
                            alt="ID preview"
                            className="max-h-28 rounded-lg object-contain"
                          />
                        ) : idFile ? (
                          <p className="text-center text-sm font-medium text-primary">{idFile.name}</p>
                        ) : (
                          <>
                            <Upload className="mb-2 h-8 w-8 text-text-secondary" />
                            <p className="text-sm font-medium text-primary">Drag & drop or click to upload</p>
                            <p className="mt-1 text-xs text-text-secondary">JPG, PNG, or PDF · max 10 MB</p>
                          </>
                        )}
                      </label>
                      {idFile && (
                        <button
                          type="button"
                          className="mt-2 text-xs text-text-secondary underline hover:text-primary"
                          onClick={() => handleIdFile(null)}
                        >
                          Remove file
                        </button>
                      )}
                      <FieldError message={fieldErrors.document} />
                    </div>

                    <FieldError message={error ?? undefined} />
                  </div>
                )}
                {importOpen && <FieldError message={error ?? undefined} />}
              </div>

              <div className="border-t border-border px-6 py-4">
                {!importOpen && (
                  <Button className="w-full" onClick={handleAdd} disabled={saving}>
                    {saving ? "Saving…" : "Save member"}
                  </Button>
                )}
                <Button variant="ghost" className="mt-2 w-full" onClick={closePanels}>
                  Close
                </Button>
              </div>
            </div>
          </>
        )}
      </main>
    </div>
  );
}
