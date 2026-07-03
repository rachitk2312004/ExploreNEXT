"use client";

import { useRef, useState } from "react";
import Image from "next/image";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import type { PropertyImage } from "@/lib/api/hotels";
import { ImagePlus, Star, Trash2 } from "lucide-react";

interface Props {
  images: PropertyImage[];
  onUpload: (file: File) => Promise<void>;
  onDelete: (imageId: string) => Promise<void>;
  onSetThumbnail?: (imageId: string) => Promise<void>;
  title?: string;
}

export function ImageManager({ images, onUpload, onDelete, onSetThumbnail, title = "Photos" }: Props) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [busy, setBusy] = useState(false);

  const handleFile = async (file?: File | null) => {
    if (!file) return;
    setBusy(true);
    try {
      await onUpload(file);
      toast.success("Image uploaded");
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Upload failed"));
    } finally {
      setBusy(false);
      if (inputRef.current) inputRef.current.value = "";
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between">
        <h3 className="font-semibold text-text-primary">{title}</h3>
        <Button size="sm" variant="outline" disabled={busy} onClick={() => inputRef.current?.click()}>
          <ImagePlus className="h-4 w-4" /> {busy ? "Uploading…" : "Add photo"}
        </Button>
        <input
          ref={inputRef}
          type="file"
          accept="image/*"
          className="hidden"
          onChange={(e) => handleFile(e.target.files?.[0])}
        />
      </div>
      {images.length === 0 ? (
        <p className="mt-3 text-sm text-text-secondary">No photos yet.</p>
      ) : (
        <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4">
          {images.map((img) => (
            <div key={img.id} className="group relative overflow-hidden rounded-xl border border-white/10">
              <Image
                src={img.url}
                alt="Hotel"
                width={300}
                height={200}
                className="h-28 w-full object-cover"
                unoptimized
              />
              {img.thumbnail && (
                <span className="absolute left-2 top-2 rounded-full bg-amber-500/90 px-2 py-0.5 text-[10px] font-semibold text-white">
                  Cover
                </span>
              )}
              <div className="absolute inset-x-0 bottom-0 flex justify-end gap-1 bg-black/40 p-1 opacity-0 transition group-hover:opacity-100">
                {onSetThumbnail && !img.thumbnail && (
                  <button
                    className="rounded-md bg-white/15 p-1 text-white hover:bg-white/25"
                    title="Set as cover"
                    onClick={() => onSetThumbnail(img.id).catch((e) => toast.error(getApiErrorMessage(e, "Failed")))}
                  >
                    <Star className="h-3.5 w-3.5" />
                  </button>
                )}
                <button
                  className="rounded-md bg-red-500/70 p-1 text-white hover:bg-red-500"
                  title="Delete"
                  onClick={() => onDelete(img.id).catch((e) => toast.error(getApiErrorMessage(e, "Failed")))}
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
