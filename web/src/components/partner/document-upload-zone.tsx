"use client";

import { useRef, useState } from "react";
import { Upload, X, FileText } from "lucide-react";
import { cn } from "@/lib/utils";

export interface UploadedFile {
  id: string;
  file: File;
  progress: number;
  preview?: string;
}

export function DocumentUploadZone({
  label,
  hint,
  files,
  onAdd,
  onRemove,
  accept = "image/*,application/pdf",
}: {
  label: string;
  hint?: string;
  files: UploadedFile[];
  onAdd: (file: File) => void;
  onRemove: (id: string) => void;
  accept?: string;
}) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [drag, setDrag] = useState(false);

  const handleFiles = (list: FileList | null) => {
    if (!list?.length) return;
    onAdd(list[0]);
  };

  return (
    <div>
      <p className="font-medium text-primary">{label}</p>
      {hint && <p className="text-sm text-text-secondary">{hint}</p>}
      <button
        type="button"
        onDragOver={(e) => {
          e.preventDefault();
          setDrag(true);
        }}
        onDragLeave={() => setDrag(false)}
        onDrop={(e) => {
          e.preventDefault();
          setDrag(false);
          handleFiles(e.dataTransfer.files);
        }}
        onClick={() => inputRef.current?.click()}
        className={cn(
          "mt-3 flex w-full flex-col items-center justify-center rounded-[14px] border-2 border-dashed px-6 py-10 transition-colors",
          drag ? "border-accent bg-accent/5" : "border-border bg-background hover:border-accent/40"
        )}
      >
        <Upload className="h-8 w-8 text-text-secondary" />
        <p className="mt-2 text-sm font-medium text-primary">Drop files or click to upload</p>
        <p className="text-xs text-text-secondary">PDF, JPG, PNG up to 10MB</p>
        <input
          ref={inputRef}
          type="file"
          className="hidden"
          accept={accept}
          onChange={(e) => handleFiles(e.target.files)}
        />
      </button>
      {files.length > 0 && (
        <ul className="mt-4 space-y-3">
          {files.map((f) => (
            <li key={f.id} className="flex items-center gap-3 rounded-[12px] border border-border bg-surface p-3">
              {f.preview ? (
                // eslint-disable-next-line @next/next/no-img-element
                <img src={f.preview} alt="" className="h-12 w-12 rounded-lg object-cover" />
              ) : (
                <div className="flex h-12 w-12 items-center justify-center rounded-lg bg-background">
                  <FileText className="h-6 w-6 text-text-secondary" />
                </div>
              )}
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium text-primary">{f.file.name}</p>
                <div className="mt-2 h-1.5 overflow-hidden rounded-full bg-border">
                  <div
                    className="h-full rounded-full bg-accent transition-all"
                    style={{ width: `${f.progress}%` }}
                  />
                </div>
              </div>
              <button
                type="button"
                onClick={() => onRemove(f.id)}
                className="rounded-full p-1 text-text-secondary hover:bg-danger/10 hover:text-danger"
              >
                <X className="h-4 w-4" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
