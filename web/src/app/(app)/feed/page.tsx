"use client";

import { useState } from "react";
import Link from "next/link";
import { useInfiniteQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { FeedFilters } from "@/components/feed/feed-filters";
import { MasonryPostCard } from "@/components/feed/masonry-post-card";
import { PostDetailModal } from "@/components/feed/post-detail-modal";
import {
  fetchFeedByMode,
  likePost,
  savePost,
  type FeedMode,
  type Post,
} from "@/lib/api/social";
import { Plus } from "lucide-react";

export default function FeedPage() {
  const qc = useQueryClient();
  const [mode, setMode] = useState<FeedMode>("following");
  const [selected, setSelected] = useState<Post | null>(null);

  const { data, fetchNextPage, hasNextPage, isFetchingNextPage, isLoading } = useInfiniteQuery({
    queryKey: ["feed", mode],
    queryFn: ({ pageParam }) => fetchFeedByMode(mode, pageParam as string | undefined),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => (last.data?.hasMore ? last.data.nextCursor : undefined),
  });

  const posts = data?.pages.flatMap((p) => p.data?.content ?? []) ?? [];

  const invalidate = () => qc.invalidateQueries({ queryKey: ["feed"] });

  const like = useMutation({
    mutationFn: (id: string) => likePost(id),
    onSuccess: invalidate,
  });

  const save = useMutation({
    mutationFn: (id: string) => savePost(id),
    onSuccess: invalidate,
  });

  return (
    <div className="relative pb-24">
      <main className="mx-auto max-w-6xl">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="font-display text-3xl font-semibold text-primary">Travel feed</h1>
            <p className="mt-1 text-text-secondary">Stories from explorers like you</p>
          </div>
          <Link href="/feed/create">
            <Button className="hidden gap-2 sm:inline-flex">
              <Plus className="h-4 w-4" /> Create post
            </Button>
          </Link>
        </div>
        <div className="mt-6">
          <FeedFilters value={mode} onChange={setMode} />
        </div>
        {isLoading ? (
          <p className="mt-16 text-center text-text-secondary">Loading feed…</p>
        ) : (
          <div className="masonry-grid stagger-group mt-8">
            {posts.map((post) => (
              <MasonryPostCard
                key={post.id}
                post={post}
                onOpen={() => setSelected(post)}
                onLike={() => like.mutate(post.id)}
                onSave={() => save.mutate(post.id)}
              />
            ))}
          </div>
        )}
        {hasNextPage && (
          <Button
            className="mt-10 w-full"
            variant="outline"
            onClick={() => fetchNextPage()}
            disabled={isFetchingNextPage}
          >
            {isFetchingNextPage ? "Loading…" : "Load more"}
          </Button>
        )}
      </main>
      <Link
        href="/feed/create"
        className="fixed bottom-8 right-8 z-30 flex h-14 w-14 items-center justify-center rounded-full bg-accent text-white shadow-[var(--shadow-elevated)] transition-transform hover:scale-105"
        aria-label="Create post"
      >
        <Plus className="h-7 w-7" />
      </Link>
      <PostDetailModal
        post={selected}
        open={!!selected}
        onClose={() => setSelected(null)}
        onLike={() => selected && like.mutate(selected.id)}
      />
    </div>
  );
}
