"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { reviewHostel } from "@/lib/api/hostels";
import { Star } from "lucide-react";

export function HostelReviewModal({
  hostelId,
  hostelName,
  onClose,
  onSubmitted,
}: {
  hostelId: string;
  hostelName: string;
  onClose: () => void;
  onSubmitted?: () => void;
}) {
  const [rating, setRating] = useState(0);
  const [hover, setHover] = useState(0);
  const [comment, setComment] = useState("");
  const [cleanliness, setCleanliness] = useState(0);
  const [location, setLocation] = useState(0);
  const [staff, setStaff] = useState(0);
  const [facilities, setFacilities] = useState(0);
  const [value, setValue] = useState(0);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    if (rating < 1) {
      toast.error("Please select an overall rating");
      return;
    }
    setSaving(true);
    try {
      await reviewHostel(hostelId, {
        rating,
        comment: comment.trim() || undefined,
        cleanliness: cleanliness || undefined,
        location: location || undefined,
        staff: staff || undefined,
        facilities: facilities || undefined,
        value: value || undefined,
      });
      toast.success("Thanks for your review!");
      onSubmitted?.();
      onClose();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not submit review"));
    } finally {
      setSaving(false);
    }
  };

  const SubRating = ({ label, val, setVal }: { label: string; val: number; setVal: (n: number) => void }) => (
    <div className="flex items-center justify-between">
      <span className="text-xs text-white/60">{label}</span>
      <div className="flex gap-0.5">
        {[1, 2, 3, 4, 5].map((n) => (
          <button key={n} type="button" onClick={() => setVal(n)} aria-label={`${label} ${n}`}>
            <Star className={`h-4 w-4 transition ${val >= n ? "fill-amber-300 text-amber-300" : "text-white/25"}`} />
          </button>
        ))}
      </div>
    </div>
  );

  return (
    <div className="fixed inset-0 z-[70] flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-2xl border border-white/10 bg-[#111827] p-6">
        <h3 className="font-display text-lg font-semibold text-white">Review {hostelName}</h3>
        <p className="mt-1 text-sm text-white/50">Share your experience to help other travelers.</p>

        <div className="mt-5">
          <label className="mb-1 block text-xs text-white/50">Overall rating</label>
          <div className="flex gap-1">
            {[1, 2, 3, 4, 5].map((n) => (
              <button
                key={n}
                type="button"
                onMouseEnter={() => setHover(n)}
                onMouseLeave={() => setHover(0)}
                onClick={() => setRating(n)}
                aria-label={`${n} star`}
              >
                <Star className={`h-7 w-7 transition ${(hover || rating) >= n ? "fill-amber-300 text-amber-300" : "text-white/25"}`} />
              </button>
            ))}
          </div>
        </div>

        <div className="mt-4 space-y-2 rounded-xl border border-white/10 bg-white/5 p-3">
          <SubRating label="Cleanliness" val={cleanliness} setVal={setCleanliness} />
          <SubRating label="Location" val={location} setVal={setLocation} />
          <SubRating label="Staff" val={staff} setVal={setStaff} />
          <SubRating label="Facilities" val={facilities} setVal={setFacilities} />
          <SubRating label="Value" val={value} setVal={setValue} />
        </div>

        <div className="mt-4">
          <label className="mb-1 block text-xs text-white/50">Comment (optional)</label>
          <textarea
            className="min-h-[100px] w-full rounded-xl border border-white/10 bg-white/5 px-3 py-2 text-sm text-white"
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="What did you like or dislike?"
            maxLength={4000}
          />
        </div>

        <div className="mt-5 flex justify-end gap-3">
          <Button variant="outline" onClick={onClose} disabled={saving}>
            Cancel
          </Button>
          <Button onClick={submit} disabled={saving}>
            {saving ? "Submitting…" : "Submit review"}
          </Button>
        </div>
      </div>
    </div>
  );
}
