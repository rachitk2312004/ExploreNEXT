import type { PlaceCard } from "../../lib/api/places";
import { formatOpening, formatReviewCount } from "../../constants/place-categories";

export function placeLocation(p: PlaceCard): string {
  return [p.city, p.state].filter(Boolean).join(", ");
}

export function placeRating(p: PlaceCard): string {
  return Number(p.averageRating || 0).toFixed(1);
}

export function placeReviewsLabel(p: PlaceCard): string {
  return `${formatReviewCount(p.totalReviews)} reviews`;
}

export function placeEntryLabel(p: PlaceCard): string {
  return p.freeEntry ? "🎟️ Free entry" : "🎟️ Paid entry";
}

export function placeHoursLabel(p: PlaceCard): string {
  if (p.openNow === true) return "🕐 Open now";
  if (p.openNow === false) return "🕐 Closed";
  return "🕐 See hours";
}

export function placeCategory(p: PlaceCard): string {
  return p.categoryNames?.[0] ?? "Place";
}
