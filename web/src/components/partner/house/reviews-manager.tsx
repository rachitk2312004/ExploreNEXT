"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { getApiErrorMessage } from "@/lib/api/errors";
import { listPartnerHouseReviews, replyToHouseReview } from "@/lib/api/houses";
import type { PropertyReview } from "@/lib/api/hotels";
import { Star } from "lucide-react";

export function HouseReviewsManager({ houseId }: { houseId: string }) {
  const [page, setPage] = useState(0);
  const { data, isLoading, refetch } = useQuery({
    queryKey: ["house-reviews", houseId, page],
    queryFn: () => listPartnerHouseReviews(houseId, page, 10),
  });
  const result = data?.data;
  const reviews: PropertyReview[] = result?.content ?? [];

  const [replyFor, setReplyFor] = useState<string | null>(null);
  const [replyText, setReplyText] = useState("");
  const [saving, setSaving] = useState(false);

  const startReply = (r: PropertyReview) => {
    setReplyFor(r.id);
    setReplyText(r.partnerReply ?? "");
  };

  const submitReply = async (id: string) => {
    if (!replyText.trim()) {
      toast.error("Reply cannot be empty");
      return;
    }
    setSaving(true);
    try {
      await replyToHouseReview(id, replyText.trim());
      toast.success("Reply posted");
      setReplyFor(null);
      setReplyText("");
      await refetch();
    } catch (e) {
      toast.error(getApiErrorMessage(e, "Could not post reply"));
    } finally {
      setSaving(false);
    }
  };

  if (isLoading) return <p className="text-sm text-text-secondary">Loading reviews…</p>;
  if (reviews.length === 0) return <p className="text-sm text-text-secondary">No guest reviews yet.</p>;

  return (
    <div className="space-y-3">
      {reviews.map((rev) => (
        <div key={rev.id} className="rounded-xl border border-white/10 bg-white/5 p-4">
          <div className="flex items-center gap-2">
            <span className="flex items-center gap-1 text-sm font-medium text-text-primary">
              <Star className="h-4 w-4 text-amber-300" /> {rev.rating}
            </span>
            {rev.guestName && <span className="text-xs text-text-secondary">{rev.guestName}</span>}
            {rev.createdAt && (
              <span className="text-xs text-text-muted">· {new Date(rev.createdAt).toLocaleDateString()}</span>
            )}
          </div>
          {rev.comment && <p className="mt-2 text-sm text-text-secondary">{rev.comment}</p>}

          {rev.partnerReply && replyFor !== rev.id && (
            <div className="mt-2 rounded-lg bg-white/5 px-3 py-2 text-xs text-text-secondary">
              <span className="font-medium text-text-primary">Your reply: </span>
              {rev.partnerReply}
            </div>
          )}

          {replyFor === rev.id ? (
            <div className="mt-3">
              <textarea
                className="min-h-[60px] w-full rounded-xl border border-white/10 bg-white/5 px-3 py-2 text-sm text-text-primary"
                value={replyText}
                onChange={(e) => setReplyText(e.target.value)}
                placeholder="Write a public reply…"
              />
              <div className="mt-2 flex gap-2">
                <Button size="sm" onClick={() => submitReply(rev.id)} disabled={saving}>
                  {saving ? "Posting…" : "Post reply"}
                </Button>
                <Button size="sm" variant="ghost" onClick={() => setReplyFor(null)}>
                  Cancel
                </Button>
              </div>
            </div>
          ) : (
            <Button size="sm" variant="ghost" className="mt-2" onClick={() => startReply(rev)}>
              {rev.partnerReply ? "Edit reply" : "Reply"}
            </Button>
          )}
        </div>
      ))}

      {result && result.totalPages > 1 && (
        <div className="flex items-center justify-center gap-3 pt-2">
          <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
            Previous
          </Button>
          <span className="text-xs text-text-secondary">
            Page {page + 1} of {result.totalPages}
          </span>
          <Button size="sm" variant="outline" disabled={result.last} onClick={() => setPage((p) => p + 1)}>
            Next
          </Button>
        </div>
      )}
    </div>
  );
}
