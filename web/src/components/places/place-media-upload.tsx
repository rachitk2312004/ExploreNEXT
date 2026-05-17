"use client";

import { Upload, X, Film, ImageIcon } from "lucide-react";
import { Label } from "@/components/ui/label";
import { FieldError } from "@/components/auth/field-error";
import { cn } from "@/lib/utils";

export const MAX_PLACE_MEDIA = 10;

export interface ExistingPlaceMedia {
  id: string;
  url: string;
  type: string;
}

export function PlaceMediaUpload({
  files,
  onFilesChange,
  existing = [],
  onRemoveExisting,
  max = MAX_PLACE_MEDIA,
  error,
}: {
  files: File[];
  onFilesChange: (files: File[]) => void;
  existing?: ExistingPlaceMedia[];
  onRemoveExisting?: (id: string) => void;
  max?: number;
  error?: string;
}) {
  const total = existing.length + files.length;
  const remaining = max - total;

  const addFiles = (list: FileList | null) => {
    if (!list) return;
    const incoming = Array.from(list).filter(
      (f) => f.type.startsWith("image/") || f.type.startsWith("video/")
    );
    const next = [...files, ...incoming].slice(0, max - existing.length);
    onFilesChange(next);
  };

  return (
    <div>
      <Label>Photos & videos (up to {max})</Label>
      <p className="mt-1 text-xs text-text-secondary">
        {total}/{max} selected · JPEG, PNG, WebP, MP4
      </p>

      {(existing.length > 0 || files.length > 0) && (
        <ul className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-3">
          {existing.map((m) => (
            <li
              key={m.id}
              className="group relative aspect-square overflow-hidden rounded-xl border border-border bg-background"
            >
              {m.type === "VIDEO" || m.type.toLowerCase().includes("video") ? (
                <video src={m.url} className="h-full w-full object-cover" muted playsInline />
              ) : (
                // eslint-disable-next-line @next/next/no-img-element
                <img src={m.url} alt="" className="h-full w-full object-cover" />
              )}
              <span className="absolute left-2 top-2 rounded bg-black/50 p-1 text-white">
                {m.type === "VIDEO" || m.type.toLowerCase().includes("video") ? (
                  <Film className="h-3 w-3" />
                ) : (
                  <ImageIcon className="h-3 w-3" />
                )}
              </span>
              {onRemoveExisting && (
                <button
                  type="button"
                  className="absolute right-2 top-2 rounded-full bg-black/60 p-1 text-white opacity-0 transition group-hover:opacity-100"
                  onClick={() => onRemoveExisting(m.id)}
                  aria-label="Remove"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </li>
          ))}
          {files.map((f, i) => (
            <li
              key={`${f.name}-${i}`}
              className="group relative aspect-square overflow-hidden rounded-xl border border-border bg-background"
            >
              {f.type.startsWith("video/") ? (
                <video
                  src={URL.createObjectURL(f)}
                  className="h-full w-full object-cover"
                  muted
                  playsInline
                />
              ) : (
                // eslint-disable-next-line @next/next/no-img-element
                <img src={URL.createObjectURL(f)} alt="" className="h-full w-full object-cover" />
              )}
              <button
                type="button"
                className="absolute right-2 top-2 rounded-full bg-black/60 p-1 text-white"
                onClick={() => onFilesChange(files.filter((_, j) => j !== i))}
                aria-label="Remove"
              >
                <X className="h-4 w-4" />
              </button>
            </li>
          ))}
        </ul>
      )}

      {remaining > 0 && (
        <label
          className={cn(
            "mt-3 flex min-h-[100px] cursor-pointer flex-col items-center justify-center rounded-[14px] border-2 border-dashed border-border bg-background p-4 transition hover:border-accent/50"
          )}
          onDragOver={(e) => e.preventDefault()}
          onDrop={(e) => {
            e.preventDefault();
            addFiles(e.dataTransfer.files);
          }}
        >
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp,video/mp4,video/quicktime,image/*,video/*"
            multiple
            className="hidden"
            onChange={(e) => {
              addFiles(e.target.files);
              e.target.value = "";
            }}
          />
          <Upload className="h-7 w-7 text-text-secondary" />
          <p className="mt-2 text-center text-sm text-text-secondary">
            Drag & drop or click · {remaining} slot{remaining === 1 ? "" : "s"} left
          </p>
        </label>
      )}

      <FieldError message={error} />
    </div>
  );
}
