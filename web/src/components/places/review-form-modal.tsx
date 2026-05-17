"use client";

import { useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { X, Lock } from "lucide-react";
import { createPlaceReview } from "@/lib/api/places";
import { StarRatingInput } from "@/components/places/star-rating-input";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { FieldError } from "@/components/auth/field-error";

interface ReviewFormModalProps {
  open: boolean;
  onClose: () => void;
  placeId: string;
  placeName: string;
  isPremium: boolean;
  canReview?: boolean;
}

export function ReviewFormModal({
  open,
  onClose,
  placeId,
  placeName,
  isPremium,
  canReview = true,
}: ReviewFormModalProps) {
  const [rating, setRating] = useState(0);
  const [content, setContent] = useState("");
  const [visited, setVisited] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const minLen = 50;
  const valid = rating > 0 && content.length >= minLen && visited;

  const submit = async () => {
    if (!valid) {
      if (content.length < minLen) setError(`Review must be at least ${minLen} characters`);
      else if (!visited) setError("Please confirm you visited this place");
      else setError("Select a star rating");
      return;
    }
    setLoading(true);
    setError(null);
    try {
      await createPlaceReview(placeId, { rating, content });
      setSubmitted(true);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : "Could not submit review");
    } finally {
      setLoading(false);
    }
  };

  const close = () => {
    onClose();
    setTimeout(() => {
      setRating(0);
      setContent("");
      setVisited(false);
      setSubmitted(false);
      setError(null);
    }, 300);
  };

  return (
    <AnimatePresence>
      {open && (
        <>
          <motion.div
            className="fixed inset-0 z-50 bg-primary-dark/40 backdrop-blur-sm"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={close}
          />
          <motion.div
            className="fixed inset-x-4 top-[10%] z-50 mx-auto max-h-[85vh] max-w-lg overflow-y-auto rounded-[16px] border border-border bg-surface p-6 shadow-[var(--shadow-elevated)] sm:inset-x-auto"
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 24 }}
          >
            <div className="mb-4 flex items-center justify-between">
              <h2 className="font-display text-xl font-semibold text-primary">Share your experience</h2>
              <button type="button" onClick={close} className="rounded-full p-2 hover:bg-background">
                <X className="h-5 w-5" />
              </button>
            </div>
            <p className="text-sm text-text-secondary">{placeName}</p>

            {!isPremium ? (
              <div className="relative mt-6 overflow-hidden rounded-[12px] border border-border p-8">
                <div className="space-y-3 blur-sm select-none">
                  <StarRatingInput value={4} onChange={() => {}} />
                  <div className="h-24 rounded bg-border" />
                </div>
                <div className="absolute inset-0 flex flex-col items-center justify-center bg-surface/80 p-6 text-center">
                  <Lock className="h-8 w-8 text-accent" />
                  <p className="mt-3 font-medium text-primary">Upgrade to Premium to write reviews</p>
                  <Button className="mt-4" asChild>
                    <a href="/subscription">View plans</a>
                  </Button>
                </div>
              </div>
            ) : !canReview ? (
              <p className="mt-6 text-sm text-text-secondary">
                Reviews are available after you visit a place through an Explore Next trip.
              </p>
            ) : submitted ? (
              <motion.div className="mt-8 space-y-4 text-center">
                <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-success/15 text-success">
                  ✓
                </div>
                <p className="font-display text-lg font-semibold text-primary">Under admin review</p>
                <div className="mx-auto max-w-xs space-y-2 text-left text-sm text-text-secondary">
                  <p className="flex gap-2"><span className="text-success">●</span> Submitted</p>
                  <p className="flex gap-2 opacity-50"><span>○</span> Moderation</p>
                  <p className="flex gap-2 opacity-50"><span>○</span> Published</p>
                </div>
                <Button onClick={close} className="w-full">Done</Button>
              </motion.div>
            ) : (
              <div className="mt-6 space-y-4">
                <StarRatingInput value={rating} onChange={setRating} />
                <div>
                  <Label>Your review</Label>
                  <textarea
                    className="mt-1 w-full rounded-[12px] border border-border bg-background p-3 text-sm text-text-primary"
                    rows={5}
                    value={content}
                    onChange={(e) => setContent(e.target.value)}
                    placeholder="What made this place special?"
                  />
                  <p className="mt-1 text-xs text-text-secondary">
                    {content.length}/{minLen} min characters
                  </p>
                  <FieldError message={error ?? undefined} />
                </div>
                <label className="flex items-start gap-2 text-sm text-text-secondary">
                  <input
                    type="checkbox"
                    checked={visited}
                    onChange={(e) => setVisited(e.target.checked)}
                    className="mt-1 rounded"
                  />
                  I have actually visited this place
                </label>
                <Button className="w-full" disabled={loading} onClick={submit}>
                  {loading ? "Submitting…" : "Submit review"}
                </Button>
              </div>
            )}
          </motion.div>
        </>
      )}
    </AnimatePresence>
  );
}
