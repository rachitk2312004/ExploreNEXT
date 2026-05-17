"use client";

import Link from "next/link";
import { MessageCircle, Bookmark, BadgeCheck } from "lucide-react";
import type { Post } from "@/lib/api/social";
import { LikeButton } from "@/components/feed/like-button";
import { AutoPlayVideo } from "@/components/feed/auto-play-video";
import { cn } from "@/lib/utils";

function isVerified(post: Post): boolean {
  return post.verifiedTraveler ?? post.userId.charCodeAt(0) % 3 === 0;
}

export function MasonryPostCard({
  post,
  onOpen,
  onLike,
  onSave,
}: {
  post: Post;
  onOpen: () => void;
  onLike: () => void;
  onSave: () => void;
}) {
  const media = post.media?.[0];
  const isVideo = media?.type?.toLowerCase().includes("video");

  return (
    <article
      className="masonry-item group relative cursor-pointer overflow-hidden rounded-[14px] bg-border shadow-[var(--shadow-tactile)]"
      onClick={onOpen}
      onKeyDown={(e) => e.key === "Enter" && onOpen()}
      role="button"
      tabIndex={0}
    >
      <div className="relative">
        {media?.url ? (
          isVideo ? (
            <AutoPlayVideo src={media.url} className="w-full object-cover" />
          ) : (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={media.url} alt="" className="w-full object-cover" />
          )
        ) : (
          <div className="flex aspect-[3/4] items-center justify-center bg-primary/10 text-4xl">🏔️</div>
        )}
        <div className="pointer-events-none absolute inset-0 bg-gradient-to-t from-primary-dark/85 via-primary-dark/20 to-transparent opacity-90" />
        <div className="absolute inset-x-0 bottom-0 p-4">
          <div className="flex items-center gap-2">
            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-white/20 text-sm font-bold text-white backdrop-blur-sm">
              {post.authorName.charAt(0)}
            </div>
            <div className="min-w-0 flex-1">
              <p className="flex items-center gap-1 truncate text-sm font-semibold text-white">
                {post.authorName}
                {isVerified(post) && (
                  <span className="inline-flex items-center gap-0.5 rounded-full bg-accent/90 px-1.5 py-0.5 text-[10px] font-medium">
                    <BadgeCheck className="h-3 w-3" /> Verified
                  </span>
                )}
              </p>
              {post.taggedPlaceSlug && (
                <Link
                  href={`/places/${post.taggedPlaceSlug}`}
                  onClick={(e) => e.stopPropagation()}
                  className="truncate text-xs text-white/80 hover:text-accent"
                >
                  {post.taggedPlaceName}
                </Link>
              )}
            </div>
          </div>
          <div className="pointer-events-auto mt-3 flex items-center gap-4" onClick={(e) => e.stopPropagation()}>
            <LikeButton count={post.likeCount} liked={post.likedByMe} onToggle={onLike} />
            <span className="flex items-center gap-1 text-sm text-white/90">
              <MessageCircle className="h-5 w-5" /> {post.commentCount}
            </span>
            <button type="button" onClick={onSave} className="text-white/90 hover:text-accent">
              <Bookmark className={cn("h-5 w-5", post.savedByMe && "fill-accent text-accent")} />
            </button>
          </div>
        </div>
      </div>
    </article>
  );
}
