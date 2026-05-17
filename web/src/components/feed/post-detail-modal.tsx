"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { X, ChevronLeft, ChevronRight, MapPin } from "lucide-react";
import { motion, AnimatePresence } from "framer-motion";
import type { Post, Comment } from "@/lib/api/social";
import { getComments, addComment } from "@/lib/api/social";
import { LikeButton } from "@/components/feed/like-button";
import { AutoPlayVideo } from "@/components/feed/auto-play-video";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useAuthStore } from "@/store/auth-store";

const CAPTION_LIMIT = 180;

export function PostDetailModal({
  post,
  open,
  onClose,
  onLike,
}: {
  post: Post | null;
  open: boolean;
  onClose: () => void;
  onLike: () => void;
}) {
  const user = useAuthStore((s) => s.user);
  const [slide, setSlide] = useState(0);
  const [expanded, setExpanded] = useState(false);
  const [comments, setComments] = useState<Comment[]>([]);
  const [commentText, setCommentText] = useState("");
  const [loadingComments, setLoadingComments] = useState(false);

  useEffect(() => {
    if (!post || !open) return;
    setSlide(0);
    setExpanded(false);
    setLoadingComments(true);
    getComments(post.id)
      .then((res) => setComments(res.data ?? []))
      .finally(() => setLoadingComments(false));
  }, [post, open]);

  if (!post) return null;

  const media = post.media?.length ? post.media : [];
  const caption = post.caption ?? "";
  const truncated = caption.length > CAPTION_LIMIT && !expanded;

  const submitComment = async () => {
    if (!commentText.trim() || !user) return;
    await addComment(post.id, commentText, user.fullName);
    setCommentText("");
    const res = await getComments(post.id);
    setComments(res.data ?? []);
  };

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          className="fixed inset-0 z-50 flex items-end justify-center bg-primary-dark/70 p-0 backdrop-blur-sm sm:items-center sm:p-4"
          onClick={onClose}
        >
          <motion.div
            initial={{ y: 40, opacity: 0 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: 40, opacity: 0 }}
            className="flex max-h-[92vh] w-full max-w-3xl flex-col overflow-hidden rounded-t-[20px] bg-surface sm:rounded-[20px]"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="relative flex items-center justify-between border-b border-border px-4 py-3">
              <p className="font-semibold text-primary">{post.authorName}</p>
              <button type="button" onClick={onClose} className="rounded-full p-2 hover:bg-background">
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="relative max-h-[50vh] bg-border">
              {media.length > 0 ? (
                <>
                  {media[slide]?.type?.includes("video") ? (
                    <AutoPlayVideo src={media[slide].url} className="max-h-[50vh] w-full object-contain" />
                  ) : (
                    // eslint-disable-next-line @next/next/no-img-element
                    <img src={media[slide]?.url} alt="" className="max-h-[50vh] w-full object-contain" />
                  )}
                  {media.length > 1 && (
                    <>
                      <button
                        type="button"
                        className="absolute left-2 top-1/2 -translate-y-1/2 rounded-full bg-primary-dark/50 p-2 text-white"
                        onClick={() => setSlide((s) => (s - 1 + media.length) % media.length)}
                      >
                        <ChevronLeft className="h-5 w-5" />
                      </button>
                      <button
                        type="button"
                        className="absolute right-2 top-1/2 -translate-y-1/2 rounded-full bg-primary-dark/50 p-2 text-white"
                        onClick={() => setSlide((s) => (s + 1) % media.length)}
                      >
                        <ChevronRight className="h-5 w-5" />
                      </button>
                    </>
                  )}
                </>
              ) : (
                <div className="flex aspect-video items-center justify-center text-5xl">🏔️</div>
              )}
            </div>
            <div className="flex-1 overflow-y-auto p-4">
              <div className="flex gap-4">
                <LikeButton count={post.likeCount} liked={post.likedByMe} onToggle={onLike} />
              </div>
              {caption && (
                <p className="mt-3 text-sm text-primary">
                  {truncated ? `${caption.slice(0, CAPTION_LIMIT)}…` : caption}
                  {caption.length > CAPTION_LIMIT && (
                    <button type="button" className="ml-1 link-accent" onClick={() => setExpanded(!expanded)}>
                      {expanded ? "Show less" : "Read more"}
                    </button>
                  )}
                </p>
              )}
              {post.taggedPlaceSlug && (
                <Link
                  href={`/places/${post.taggedPlaceSlug}`}
                  className="mt-3 inline-flex items-center gap-1 rounded-full bg-primary/8 px-3 py-1.5 text-sm font-medium text-primary"
                >
                  <MapPin className="h-4 w-4 text-accent" /> {post.taggedPlaceName}
                </Link>
              )}
              <h3 className="mt-6 font-semibold text-primary">Comments</h3>
              {loadingComments ? (
                <p className="mt-2 text-sm text-text-secondary">Loading…</p>
              ) : (
                <ul className="mt-3 space-y-4">
                  {comments.map((c) => (
                    <li key={c.id}>
                      <p className="text-sm font-medium text-primary">{c.authorName}</p>
                      <p className="text-sm text-text-secondary">{c.content}</p>
                      {c.replies?.map((r) => (
                        <div key={r.id} className="ml-4 mt-2 border-l-2 border-border pl-3">
                          <p className="text-sm font-medium text-primary">{r.authorName}</p>
                          <p className="text-sm text-text-secondary">{r.content}</p>
                        </div>
                      ))}
                    </li>
                  ))}
                </ul>
              )}
              {comments.length > 3 && (
                <button type="button" className="mt-2 text-sm link-accent">
                  Load more comments
                </button>
              )}
              {user && (
                <div className="mt-4 flex gap-2">
                  <Input
                    placeholder="Add a comment…"
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                  />
                  <Button onClick={submitComment}>Post</Button>
                </div>
              )}
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
