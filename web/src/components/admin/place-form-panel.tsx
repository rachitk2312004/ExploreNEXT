"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { FieldError } from "@/components/auth/field-error";
import { IndiaLocationFields } from "@/components/forms/india-location-fields";
import {
  getCategories,
  type AdminPlacePayload,
  type PlaceCard,
} from "@/lib/api/places";
import { getCategoryUi } from "@/lib/constants/place-categories";
import {
  PlaceMediaUpload,
  MAX_PLACE_MEDIA,
  type ExistingPlaceMedia,
} from "@/components/places/place-media-upload";
import { cn } from "@/lib/utils";

const emptyForm = (): AdminPlacePayload => ({
  name: "",
  city: "",
  state: "",
  country: "India",
  latitude: 0,
  longitude: 0,
  categoryIds: [],
  familyFriendly: true,
  ticket: { freeEntry: true, currency: "INR" },
});

export type PlaceFormMediaResult = {
  newFiles: File[];
  removeMediaIds: string[];
};

export function PlaceFormPanel({
  initial,
  submitLabel,
  existingMedia = [],
  onSubmit,
  onCancel,
}: {
  initial?: Partial<AdminPlacePayload> & { id?: string };
  submitLabel: string;
  existingMedia?: ExistingPlaceMedia[];
  onSubmit: (payload: AdminPlacePayload, media: PlaceFormMediaResult) => Promise<void>;
  onCancel?: () => void;
}) {
  const [form, setForm] = useState<AdminPlacePayload>(() => ({
    ...emptyForm(),
    ...initial,
    categoryIds: initial?.categoryIds ?? [],
    latitude: initial?.latitude ?? 0,
    longitude: initial?.longitude ?? 0,
  }));
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const [files, setFiles] = useState<File[]>([]);
  const [keptExisting, setKeptExisting] = useState<ExistingPlaceMedia[]>(existingMedia);

  const { data: categories } = useQuery({
    queryKey: ["categories"],
    queryFn: () => getCategories(),
  });

  const set = <K extends keyof AdminPlacePayload>(key: K, value: AdminPlacePayload[K]) =>
    setForm((f) => ({ ...f, [key]: value }));

  const removeExisting = (id: string) => {
    setKeptExisting((list) => list.filter((m) => m.id !== id));
  };

  const validate = () => {
    const e: Record<string, string> = {};
    if (!form.name.trim()) e.name = "Name required";
    if (!form.state?.trim()) e.state = "Select a state";
    if (!form.city.trim()) e.city = "Select a city";
    if (!form.latitude || !form.longitude) e.location = "Latitude and longitude required";
    if (form.categoryIds.length === 0) e.categories = "Select at least one category";
    const totalMedia = keptExisting.length + files.length;
    if (totalMedia === 0) e.media = "Add at least one photo or video";
    if (totalMedia > MAX_PLACE_MEDIA) e.media = `Maximum ${MAX_PLACE_MEDIA} photos or videos`;
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate()) return;
    setLoading(true);
    try {
      const removedIds = existingMedia
        .filter((m) => !keptExisting.some((k) => k.id === m.id))
        .map((m) => m.id);
      await onSubmit(form, { newFiles: files, removeMediaIds: removedIds });
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="card-tactile space-y-4 p-6">
      <div className="grid gap-4 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <Label>Place name</Label>
          <Input value={form.name} onChange={(e) => set("name", e.target.value)} />
          <FieldError message={errors.name} />
        </div>
        <IndiaLocationFields
          state={form.state ?? ""}
          city={form.city}
          onChange={({ state, city }) =>
            setForm((f) => ({ ...f, state, city }))
          }
          stateError={errors.state}
          cityError={errors.city}
          className="sm:col-span-2"
        />
        <div className="sm:col-span-2">
          <Label>Short description</Label>
          <Input
            value={form.shortDescription ?? ""}
            onChange={(e) => set("shortDescription", e.target.value)}
          />
        </div>
        <div className="sm:col-span-2">
          <Label>Full description</Label>
          <textarea
            className="mt-1 w-full rounded-[12px] border border-border bg-surface p-3 text-sm"
            rows={3}
            value={form.fullDescription ?? ""}
            onChange={(e) => set("fullDescription", e.target.value)}
          />
        </div>
        <div>
          <Label>Latitude</Label>
          <Input
            type="number"
            step="any"
            value={form.latitude || ""}
            onChange={(e) => set("latitude", parseFloat(e.target.value) || 0)}
          />
        </div>
        <div>
          <Label>Longitude</Label>
          <Input
            type="number"
            step="any"
            value={form.longitude || ""}
            onChange={(e) => set("longitude", parseFloat(e.target.value) || 0)}
          />
          <FieldError message={errors.location} />
        </div>
      </div>

      <PlaceMediaUpload
        files={files}
        onFilesChange={setFiles}
        existing={keptExisting}
        onRemoveExisting={removeExisting}
        error={errors.media}
      />

      <div>
        <Label>Categories</Label>
        <div className="mt-2 flex flex-wrap gap-2">
          {categories?.data?.map((c) => {
            const ui = getCategoryUi(c.slug);
            const active = form.categoryIds.includes(c.id);
            return (
              <button
                key={c.id}
                type="button"
                onClick={() =>
                  set(
                    "categoryIds",
                    active
                      ? form.categoryIds.filter((id) => id !== c.id)
                      : [...form.categoryIds, c.id]
                  )
                }
                className={cn(
                  "rounded-full border px-3 py-1.5 text-sm",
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

      <div className="flex flex-wrap gap-2">
        <label className="flex items-center gap-2 text-sm">
          <input
            type="checkbox"
            checked={form.ticket?.freeEntry ?? true}
            onChange={(e) =>
              set("ticket", {
                ...form.ticket,
                freeEntry: e.target.checked,
                currency: "INR",
              })
            }
          />
          Free entry
        </label>
      </div>

      <div className="flex justify-end gap-2 pt-2">
        {onCancel && (
          <Button type="button" variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        )}
        <Button type="submit" disabled={loading}>
          {loading ? "Saving…" : submitLabel}
        </Button>
      </div>
    </form>
  );
}

/** Map admin list card to edit form defaults. */
export function placeCardToForm(place: PlaceCard, categoryIds: string[]): AdminPlacePayload {
  return {
    name: place.name,
    city: place.city,
    state: place.state,
    country: "India",
    latitude: 0,
    longitude: 0,
    categoryIds,
    shortDescription: place.shortDescription,
  };
}
