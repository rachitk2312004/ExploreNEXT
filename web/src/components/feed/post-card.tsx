"use client";

import Link from "next/link";
import { Heart, MessageCircle, Bookmark, Share2, MapPin } from "lucide-react";
import type { Post } from "@/lib/api/social";

interface PostCardProps {
  post: Post;
  onLike?: () => void;
  onSave?: () => void;
  onShare?: () => void;
}

export function PostCard({ post, onLike, onSave, onShare }: PostCardProps) {
  const cover = post.media?.[0]?.url;

  return (
    <article className="glass overflow-hidden rounded-2xl">
      <header className="flex items-center gap-3 p-4">
        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-accent/30 text-sm font-bold text-accent">
          {post.authorName.charAt(0)}
        </div>
        <div>
          <p className="font-semibold text-primary">{post.authorName}</p>
          <p className="text-xs text-text-secondary">{new Date(post.createdAt).toLocaleDateString()}</p>
        </div>
      </header>

      {cover && (
        <div className="relative aspect-square bg-background">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={cover} alt="" className="h-full w-full object-cover" />
        </div>
      )}

      <div className="p-4">
        <div className="flex gap-4">
          <button type="button" onClick={onLike} className="flex items-center gap-1 text-text-secondary hover:text-danger">
            <Heart className="h-5 w-5" /> {post.likeCount}
          </button>
          <span className="flex items-center gap-1 text-text-secondary">
            <MessageCircle className="h-5 w-5" /> {post.commentCount}
          </span>
          <button type="button" onClick={onSave} className="flex items-center gap-1 text-text-secondary hover:text-accent">
            <Bookmark className="h-5 w-5" /> {post.saveCount}
          </button>
          <button type="button" onClick={onShare} className="flex items-center gap-1 text-text-secondary hover:text-accent">
            <Share2 className="h-5 w-5" />
          </button>
        </div>

        {post.caption && <p className="mt-3 text-sm text-text-primary">{post.caption}</p>}

        {post.taggedPlaceSlug && (
          <Link href={`/places/${post.taggedPlaceSlug}`} className="mt-2 flex items-center gap-1 text-sm link-accent">
            <MapPin className="h-4 w-4" /> {post.taggedPlaceName}
          </Link>
        )}

        {post.hashtags && post.hashtags.length > 0 && (
          <p className="mt-2 text-xs text-text-secondary">{post.hashtags.map((h) => `#${h}`).join(" ")}</p>
        )}
      </div>
    </article>
  );
}
