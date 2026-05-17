"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { getCategories, submitPlace, uploadPlaceMedia } from "@/lib/api/places";
import { getCategoryUi } from "@/lib/constants/place-categories";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";
import { Lock } from "lucide-react";
import { FieldError } from "@/components/auth/field-error";
import { IndiaLocationFields } from "@/components/forms/india-location-fields";
import { Upload, CheckCircle, XCircle, Clock } from "lucide-react";
import { cn } from "@/lib/utils";

type SubmitStatus = "idle" | "pending" | "approved" | "rejected";

export default function SubmitPlacePage() {
  const router = useRouter();
  const user = useAuthStore((s) => s.user);
  const { isAuthenticated } = useAuthStore();
  const isPremium = isPremiumUser(user);

  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [city, setCity] = useState("");
  const [state, setState] = useState("");
  const [address, setAddress] = useState("");
  const [lat, setLat] = useState("");
  const [lng, setLng] = useState("");
  const [categoryIds, setCategoryIds] = useState<string[]>([]);
  const [opening, setOpening] = useState("09:00");
  const [closing, setClosing] = useState("18:00");
  const [freeEntry, setFreeEntry] = useState(true);
  const [price, setPrice] = useState("");
  const [files, setFiles] = useState<File[]>([]);
  const [uploadProgress, setUploadProgress] = useState<Record<string, number>>({});
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const [done, setDone] = useState(false);
  const [status, setStatus] = useState<SubmitStatus>("pending");
  const [rejectReason] = useState("");

  const { data: categories } = useQuery({
    queryKey: ["all-categories"],
    queryFn: () => getCategories(),
  });

  const descMax = 500;

  if (!isAuthenticated) {
    return (
      <div className="flex min-h-[50vh] flex-col items-center justify-center text-center">
        <p className="text-primary">Please log in to suggest a place.</p>
        <Button className="mt-4" onClick={() => router.push("/login?redirect=/places/submit")}>
          Log in
        </Button>
      </div>
    );
  }

  if (!isPremium) {
    return (
      <div className="mx-auto max-w-lg px-4 py-16 text-center">
        <Lock className="mx-auto h-14 w-14 text-accent" />
        <h1 className="mt-6 font-display text-2xl font-semibold text-primary">Premium feature</h1>
        <p className="mt-2 text-text-secondary">
          Subscribers can suggest places to visit. Your submission is reviewed before it appears on
          Explore Next.
        </p>
        <Link href="/subscription" className="mt-8 inline-block">
          <Button>Upgrade to Premium</Button>
        </Link>
        <Link href="/explore" className="mt-4 block text-sm text-accent hover:underline">
          Back to Discover
        </Link>
      </div>
    );
  }

  if (done) {
    return (
      <div className="page-shell">
        
        <main className="mx-auto max-w-lg px-4 pb-20 text-center">
          <CheckCircle className="mx-auto h-16 w-16 text-success" />
          <h1 className="mt-6 font-display text-2xl font-semibold text-primary">
            Your place is under review!
          </h1>
          <p className="mt-2 text-text-secondary">
            We&apos;ll notify you once it&apos;s approved.
          </p>
          <SubmissionStatusCard status={status} rejectReason={rejectReason} />
          <Link href="/explore" className="mt-8 inline-block">
            <Button>Back to Explore</Button>
          </Link>
        </main>
      </div>
    );
  }

  const validate = () => {
    const e: Record<string, string> = {};
    if (!name.trim()) e.name = "Place name is required";
    if (!state) e.state = "Select a state";
    if (!city) e.city = "Select a city";
    if (description.length < 20) e.description = "Description must be at least 20 characters";
    if (categoryIds.length === 0) e.categories = "Select a category";
    if (!lat || !lng) e.location = "Set location coordinates";
    if (files.length < 1) e.files = "Upload at least one image";
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate()) return;
    setLoading(true);
    setErrors({});
    try {
      const res = await submitPlace({
        name,
        fullDescription: description,
        address,
        city,
        state: state || undefined,
        latitude: parseFloat(lat),
        longitude: parseFloat(lng),
        categoryIds,
        timing: { openingTime: opening, closingTime: closing },
        ticket: {
          freeEntry,
          adultPrice: freeEntry ? undefined : parseFloat(price),
          currency: "INR",
        },
      });
      const placeId = res.data?.id;
      if (placeId && files.length) {
        for (let i = 0; i < files.length; i++) {
          const f = files[i];
          setUploadProgress((p) => ({ ...p, [f.name]: 0 }));
          await uploadPlaceMedia(placeId, f, i);
          setUploadProgress((p) => ({ ...p, [f.name]: 100 }));
        }
      }
      setDone(true);
      setStatus("pending");
    } catch {
      setErrors({ form: "Submission failed. Check required fields." });
    } finally {
      setLoading(false);
    }
  };

  const onFiles = (list: FileList | null) => {
    if (!list) return;
    const next = [...files, ...Array.from(list)].slice(0, 10);
    setFiles(next);
  };

  return (
    <div className="page-shell">
      
      <main className="mx-auto max-w-2xl px-4 pb-20">
        <h1 className="font-display text-3xl font-semibold text-primary">
          Know a hidden gem? Share it with the world
        </h1>
        <p className="mt-2 text-text-secondary">
          Submissions are reviewed before they appear on Explore Next.
        </p>

        <form onSubmit={handleSubmit} className="mt-10 space-y-6">
          <div>
            <Label>Place name</Label>
            <Input value={name} onChange={(e) => setName(e.target.value)} />
            <FieldError message={errors.name} />
          </div>

          <div>
            <Label>Category</Label>
            <div className="mt-2 flex flex-wrap gap-2">
              {categories?.data?.map((c) => {
                const ui = getCategoryUi(c.slug);
                const active = categoryIds.includes(c.id);
                return (
                  <button
                    key={c.id}
                    type="button"
                    onClick={() =>
                      setCategoryIds((prev) =>
                        prev.includes(c.id) ? prev.filter((id) => id !== c.id) : [...prev, c.id]
                      )
                    }
                    className={cn(
                      "flex items-center gap-2 rounded-full border px-3 py-1.5 text-sm",
                      active ? "border-accent bg-accent text-white" : "border-border bg-surface"
                    )}
                  >
                    {ui.emoji} {c.name}
                  </button>
                );
              })}
            </div>
            <FieldError message={errors.categories} />
          </div>

          <div>
            <Label>Description</Label>
            <textarea
              className="mt-1 w-full rounded-[12px] border border-border bg-surface p-3 text-sm"
              rows={5}
              maxLength={descMax}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="What makes this place special?"
            />
            <p className="mt-1 text-xs text-text-secondary">
              {description.length}/{descMax}
            </p>
            <FieldError message={errors.description} />
          </div>

          <IndiaLocationFields
            state={state}
            city={city}
            onChange={({ state, city }) => {
              setState(state);
              setCity(city);
            }}
            stateError={errors.state}
            cityError={errors.city}
          />

          <div>
            <Label>Address</Label>
            <Input value={address} onChange={(e) => setAddress(e.target.value)} placeholder="Street, landmark" />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <Label>Latitude</Label>
              <Input value={lat} onChange={(e) => setLat(e.target.value)} placeholder="32.2396" />
            </div>
            <div>
              <Label>Longitude</Label>
              <Input value={lng} onChange={(e) => setLng(e.target.value)} placeholder="77.1887" />
            </div>
            <FieldError message={errors.location} />
          </div>

          <div>
            <Label>Photos & videos (1–10)</Label>
            <label
              className="mt-2 flex min-h-[120px] cursor-pointer flex-col items-center justify-center rounded-[14px] border-2 border-dashed border-border bg-background p-6"
              onDragOver={(e) => e.preventDefault()}
              onDrop={(e) => {
                e.preventDefault();
                onFiles(e.dataTransfer.files);
              }}
            >
              <input
                type="file"
                accept="image/*,video/*"
                multiple
                className="hidden"
                onChange={(e) => onFiles(e.target.files)}
              />
              <Upload className="h-8 w-8 text-text-secondary" />
              <p className="mt-2 text-sm text-text-secondary">Drag & drop or click to upload</p>
            </label>
            {files.length > 0 && (
              <ul className="mt-3 space-y-2">
                {files.map((f) => (
                  <li key={f.name} className="flex items-center gap-2 text-sm">
                    <span className="flex-1 truncate">{f.name}</span>
                    {uploadProgress[f.name] != null && (
                      <span className="font-mono-data text-xs text-accent">{uploadProgress[f.name]}%</span>
                    )}
                    <button type="button" onClick={() => setFiles(files.filter((x) => x !== f))}>
                      ×
                    </button>
                  </li>
                ))}
              </ul>
            )}
            <FieldError message={errors.files} />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <Label>Opens</Label>
              <Input type="time" value={opening} onChange={(e) => setOpening(e.target.value)} />
            </div>
            <div>
              <Label>Closes</Label>
              <Input type="time" value={closing} onChange={(e) => setClosing(e.target.value)} />
            </div>
          </div>

          <div>
            <Label>Entry fee</Label>
            <div className="mt-2 flex gap-2">
              <button
                type="button"
                onClick={() => setFreeEntry(true)}
                className={cn(
                  "flex-1 rounded-[12px] border py-2 text-sm font-medium",
                  freeEntry ? "border-accent bg-accent/10 text-accent" : "border-border"
                )}
              >
                Free
              </button>
              <button
                type="button"
                onClick={() => setFreeEntry(false)}
                className={cn(
                  "flex-1 rounded-[12px] border py-2 text-sm font-medium",
                  !freeEntry ? "border-accent bg-accent/10 text-accent" : "border-border"
                )}
              >
                Paid
              </button>
            </div>
            {!freeEntry && (
              <Input
                className="mt-2"
                type="number"
                placeholder="Price in ₹"
                value={price}
                onChange={(e) => setPrice(e.target.value)}
              />
            )}
          </div>

          <FieldError message={errors.form} />
          <Button type="submit" className="w-full" disabled={loading}>
            {loading ? "Submitting…" : "Submit for review"}
          </Button>
        </form>
      </main>
    </div>
  );
}

function SubmissionStatusCard({
  status,
  rejectReason,
}: {
  status: SubmitStatus;
  rejectReason?: string;
}) {
  const items = [
    { id: "pending" as const, label: "Pending review", icon: Clock },
    { id: "approved" as const, label: "Approved", icon: CheckCircle },
    { id: "rejected" as const, label: "Rejected", icon: XCircle },
  ];

  return (
    <div className="mt-8 rounded-[14px] border border-border bg-surface p-5 text-left">
      <p className="text-sm font-medium text-primary">Submission status</p>
      <ul className="mt-4 space-y-3">
        {items.map(({ id, label, icon: Icon }) => (
          <li
            key={id}
            className={cn(
              "flex items-center gap-3 text-sm",
              status === id ? "text-primary font-medium" : "text-text-secondary opacity-60"
            )}
          >
            <Icon className={cn("h-5 w-5", status === id && id === "approved" && "text-success")} />
            {label}
            {id === "approved" && status === "approved" && (
              <span className="rounded-full bg-accent/15 px-2 py-0.5 text-xs text-accent">Verified ✓</span>
            )}
          </li>
        ))}
      </ul>
      {status === "rejected" && rejectReason && (
        <p className="mt-3 text-sm text-danger">Reason: {rejectReason}</p>
      )}
    </div>
  );
}
