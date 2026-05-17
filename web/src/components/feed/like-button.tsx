"use client";

import { useState } from "react";
import { Heart } from "lucide-react";
import { cn } from "@/lib/utils";

export function LikeButton({
  count,
  liked,
  onToggle,
}: {
  count: number;
  liked?: boolean;
  onToggle: () => void;
}) {
  const [burst, setBurst] = useState(false);
  const [displayCount, setDisplayCount] = useState(count);
  const [isLiked, setIsLiked] = useState(!!liked);

  const handleClick = (e: React.MouseEvent) => {
    e.stopPropagation();
    const next = !isLiked;
    setIsLiked(next);
    setDisplayCount((c) => (next ? c + 1 : Math.max(0, c - 1)));
    if (next) {
      setBurst(true);
      setTimeout(() => setBurst(false), 450);
    }
    onToggle();
  };

  return (
    <button
      type="button"
      onClick={handleClick}
      className="flex items-center gap-1 text-white/90 transition-colors hover:text-white"
    >
      <Heart
        className={cn(
          "h-5 w-5 transition-colors",
          isLiked && "fill-danger text-danger",
          burst && "animate-heart-burst"
        )}
      />
      <span className="text-sm font-medium">{displayCount}</span>
    </button>
  );
}
