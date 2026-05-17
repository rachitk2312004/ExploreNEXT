"use client";

import { useState, useMemo } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { motion, AnimatePresence } from "framer-motion";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { DestinationSearch } from "@/components/places/destination-search";
import { createPost } from "@/lib/api/social";
import { useAuthStore } from "@/store/auth-store";
import { Upload, X, GripVertical, Eye } from "lucide-react";
import { cn } from "@/lib/utils";

const MAX_CAPTION = 2200;

interface MediaDraft {
  id: string;
  file: File;
  preview: string;
}

export default function CreatePostPage() {
  const router = useRouter();
  const user = useAuthStore((s) => s.user);
  const [caption, setCaption] = useState("");
  const [placeName, setPlaceName] = useState("");
  const [placeSlug, setPlaceSlug] = useState("");
  const [isPublic, setIsPublic] = useState(true);
  const [media, setMedia] = useState<MediaDraft[]>([]);
  const [previewMode, setPreviewMode] = useState(false);
  const [slide, setSlide] = useState(0);
  const [loading, setLoading] = useState(false);
  const [success, setSuccess] = useState(false);
  const [dragId, setDragId] = useState<string | null>(null);

  const hashtags = useMemo(() => caption.match(/#\w+/g)?.map((h) => h.slice(1)) ?? [], [caption]);

  if (!user) {
    return (
      <div className="min-h-screen text-center">
        
        <p className="text-primary">Log in to share your travel moments.</p>
        <Link href="/login"><Button className="mt-4">Log in</Button></Link>
      </div>
    );
  }

  const addFiles = (files: FileList | null) => {
    if (!files) return;
    const next = Array.from(files).slice(0, 5 - media.length).map((file) => ({
      id: `${Date.now()}-${file.name}`,
      file,
      preview: URL.createObjectURL(file),
    }));
    setMedia((m) => [...m, ...next].slice(0, 5));
  };

  const reorder = (fromId: string, toId: string) => {
    if (fromId === toId) return;
    setMedia((items) => {
      const from = items.findIndex((x) => x.id === fromId);
      const to = items.findIndex((x) => x.id === toId);
      if (from < 0 || to < 0) return items;
      const copy = [...items];
      const [item] = copy.splice(from, 1);
      copy.splice(to, 0, item);
      return copy;
    });
  };

  const publish = async () => {
    setLoading(true);
    try {
      await createPost(
        {
          caption,
          authorName: user.fullName,
          hashtags,
          taggedPlaceName: placeName || undefined,
          taggedPlaceSlug: placeSlug || undefined,
          isPublic,
        },
        media.map((m) => m.file)
      );
      setSuccess(true);
      setTimeout(() => router.push("/feed"), 1800);
    } catch {
      alert("Could not publish. Check media size and try again.");
    } finally {
      setLoading(false);
    }
  };

  if (success) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        
        <motion.div
          initial={{ scale: 0.9, opacity: 0 }}
          animate={{ scale: 1, opacity: 1 }}
          className="text-center"
        >
          <p className="text-5xl">✦</p>
          <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Your post is live!</h1>
          <p className="mt-2 text-text-secondary">Redirecting to feed…</p>
        </motion.div>
      </div>
    );
  }

  return (
    <motion.div className="min-h-screen">
      
      <main className="mx-auto max-w-lg px-4 pb-20">
        <div className="flex items-center justify-between">
          <Link href="/feed" className="text-sm link-accent">← Feed</Link>
          <Button variant="outline" size="sm" className="gap-1" onClick={() => setPreviewMode(!previewMode)}>
            <Eye className="h-4 w-4" /> {previewMode ? "Edit" : "Preview"}
          </Button>
        </div>
        <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Create post</h1>

        <AnimatePresence mode="wait">
          {previewMode ? (
            <motion.div key="preview" initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="mt-8 card-tactile overflow-hidden">
              {media[slide] && (
                // eslint-disable-next-line @next/next/no-img-element
                <img src={media[slide].preview} alt="" className="aspect-square w-full object-cover" />
              )}
              <div className="p-4">
                <p className="font-semibold text-primary">{user.fullName}</p>
                <p className="mt-2 text-sm text-primary">{caption || "Your caption…"}</p>
                {placeName && <p className="mt-2 text-sm link-accent">{placeName}</p>}
              </div>
            </motion.div>
          ) : (
            <motion.div key="edit" initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="mt-8 space-y-6">
              <div>
                {media.length > 0 ? (
                  <div className="relative overflow-hidden rounded-[14px] bg-border">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img src={media[slide]?.preview} alt="" className="aspect-[4/5] w-full object-cover" />
                    {media.length > 1 && (
                      <div className="absolute bottom-3 left-0 right-0 flex justify-center gap-1">
                        {media.map((_, i) => (
                          <button
                            key={i}
                            type="button"
                            className={cn("h-1.5 w-6 rounded-full", i === slide ? "bg-white" : "bg-white/40")}
                            onClick={() => setSlide(i)}
                          />
                        ))}
                      </div>
                    )}
                  </div>
                ) : (
                  <label className="flex aspect-[4/5] cursor-pointer flex-col items-center justify-center rounded-[14px] border-2 border-dashed border-border bg-background">
                    <Upload className="h-10 w-10 text-text-secondary" />
                    <p className="mt-2 text-sm font-medium text-primary">Upload photos or video</p>
                    <input type="file" accept="image/*,video/*" multiple className="hidden" onChange={(e) => addFiles(e.target.files)} />
                  </label>
                )}
                {media.length > 0 && (
                  <ul className="mt-3 flex gap-2 overflow-x-auto">
                    {media.map((m) => (
                      <li
                        key={m.id}
                        draggable
                        onDragStart={() => setDragId(m.id)}
                        onDragOver={(e) => e.preventDefault()}
                        onDrop={() => {
                          if (dragId) reorder(dragId, m.id);
                          setDragId(null);
                        }}
                        className="relative shrink-0"
                      >
                        {/* eslint-disable-next-line @next/next/no-img-element */}
                        <img src={m.preview} alt="" className="h-16 w-16 rounded-lg object-cover" />
                        <GripVertical className="absolute left-0 top-0 h-4 w-4 text-white drop-shadow" />
                        <button
                          type="button"
                          className="absolute -right-1 -top-1 rounded-full bg-danger p-0.5 text-white"
                          onClick={() => setMedia((x) => x.filter((i) => i.id !== m.id))}
                        >
                          <X className="h-3 w-3" />
                        </button>
                      </li>
                    ))}
                    {media.length < 5 && (
                      <label className="flex h-16 w-16 shrink-0 cursor-pointer items-center justify-center rounded-lg border border-dashed border-border">
                        <Upload className="h-5 w-5 text-text-secondary" />
                        <input type="file" accept="image/*,video/*" multiple className="hidden" onChange={(e) => addFiles(e.target.files)} />
                      </label>
                    )}
                  </ul>
                )}
              </div>
              <div>
                <Label>Caption</Label>
                <textarea
                  className="mt-2 w-full rounded-[12px] border border-border bg-surface p-4 text-sm text-primary"
                  rows={4}
                  maxLength={MAX_CAPTION}
                  placeholder="Share your story… #manali"
                  value={caption}
                  onChange={(e) => setCaption(e.target.value)}
                />
                <p className="mt-1 text-right text-xs text-text-secondary">{caption.length}/{MAX_CAPTION}</p>
              </div>
              <div>
                <Label>Tag a place</Label>
                <DestinationSearch
                  defaultCity={placeName}
                  onSelect={(c) => {
                    setPlaceName(c);
                    setPlaceSlug(c.toLowerCase().replace(/\s+/g, "-"));
                  }}
                />
                <Input className="mt-2" placeholder="Place slug" value={placeSlug} onChange={(e) => setPlaceSlug(e.target.value)} />
              </div>
              <label className="flex items-center gap-3 text-sm">
                <input type="checkbox" checked={isPublic} onChange={(e) => setIsPublic(e.target.checked)} />
                Post publicly
              </label>
              <Button className="w-full" size="lg" disabled={loading || !caption.trim()} onClick={publish}>
                {loading ? "Publishing…" : "Publish post"}
              </Button>
            </motion.div>
          )}
        </AnimatePresence>
      </main>
    </motion.div>
  );
}
