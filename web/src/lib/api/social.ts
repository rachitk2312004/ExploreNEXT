import axios from "axios";
import type { ApiResponse } from "@/lib/types";
import { attachForbiddenHandler } from "@/lib/api/axios-auth";
import { attachAuthInterceptors } from "@/lib/api/attach-auth";

const SOCIAL_API = process.env.NEXT_PUBLIC_SOCIAL_API_URL ?? "http://localhost:8084";

export const socialApi = axios.create({ baseURL: SOCIAL_API });
attachForbiddenHandler(socialApi);
attachAuthInterceptors(socialApi);

export interface PostMedia {
  url: string;
  type: string;
  thumbnailUrl?: string;
}

export interface Post {
  id: string;
  userId: string;
  authorName: string;
  caption?: string;
  hashtags?: string[];
  media?: PostMedia[];
  taggedPlaceName?: string;
  taggedPlaceSlug?: string;
  likeCount: number;
  commentCount: number;
  saveCount: number;
  shareCount: number;
  createdAt: string;
  likedByMe?: boolean;
  savedByMe?: boolean;
  verifiedTraveler?: boolean;
}

export interface CursorFeed {
  content: Post[];
  nextCursor?: string;
  hasMore: boolean;
}

export interface Comment {
  id: string;
  authorName: string;
  content: string;
  likeCount: number;
  createdAt: string;
  replies?: Comment[];
}

export interface VerifiedReview {
  id: string;
  userId?: string;
  placeName?: string;
  placeSlug?: string;
  rating: number;
  title?: string;
  body?: string;
  status?: string;
  verifiedTraveler?: boolean;
  createdAt?: string;
  rejectionReason?: string;
}

export interface ContentReport {
  id: string;
  reporterId?: string;
  entityType: string;
  entityId: string;
  reason: string;
  priority?: string;
  status?: string;
  createdAt?: string;
}

export interface AdminAnalytics {
  period: string;
  metrics: Record<string, number>;
  liveCounts: Record<string, number>;
}

export type FeedMode = "following" | "trending" | "nearby" | "latest";

export async function getFeed(cursor?: string, size = 20) {
  const { data } = await socialApi.get<ApiResponse<CursorFeed>>("/api/v1/feed", {
    params: { cursor, size },
  });
  return data;
}

export async function getTrendingFeed(size = 20) {
  const { data } = await socialApi.get<ApiResponse<CursorFeed>>("/api/v1/feed/trending", {
    params: { size },
  });
  return data;
}

export async function fetchFeedByMode(mode: FeedMode, cursor?: string) {
  if (mode === "trending") return getTrendingFeed();
  const res = await getFeed(cursor);
  if (mode === "latest" && res.data?.content) {
    res.data.content = [...res.data.content].sort(
      (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    );
  }
  return res;
}

export async function createPost(
  post: {
    caption: string;
    authorName: string;
    hashtags?: string[];
    taggedPlaceName?: string;
    taggedPlaceSlug?: string;
    isPublic?: boolean;
  },
  files?: File[]
) {
  const form = new FormData();
  form.append("post", new Blob([JSON.stringify(post)], { type: "application/json" }));
  files?.forEach((f) => form.append("media", f));
  const { data } = await socialApi.post<ApiResponse<Post>>("/api/v1/posts", form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function likePost(postId: string) {
  const { data } = await socialApi.post(`/api/v1/posts/${postId}/like`, {
    targetId: postId,
    targetType: "POST",
    postId,
  });
  return data;
}

export async function unlikePost(postId: string) {
  const { data } = await socialApi.delete(`/api/v1/posts/${postId}/like`, {
    data: { targetId: postId, targetType: "POST" },
  });
  return data;
}

export async function savePost(postId: string, collectionName?: string) {
  const { data } = await socialApi.post(`/api/v1/posts/${postId}/save`, { collectionName });
  return data;
}

export async function sharePost(postId: string) {
  const { data } = await socialApi.post(`/api/v1/posts/${postId}/share`, { shareType: "INTERNAL" });
  return data;
}

export async function getComments(postId: string) {
  const { data } = await socialApi.get<ApiResponse<Comment[]>>(`/api/v1/posts/${postId}/comments`);
  return data;
}

export async function addComment(postId: string, content: string, authorName: string) {
  const { data } = await socialApi.post(`/api/v1/posts/${postId}/comments`, { content, authorName });
  return data;
}

export async function getAdminAnalytics(period = "DAYS_30") {
  const { data } = await socialApi.get<ApiResponse<AdminAnalytics>>("/api/v1/admin/analytics", {
    params: { period },
  });
  return data;
}

export async function getModerationQueue(page = 0) {
  const { data } = await socialApi.get<ApiResponse<{ content: VerifiedReview[] }>>(
    "/api/v1/admin/moderation/queue",
    { params: { page } }
  );
  return data;
}

export async function approveReview(id: string) {
  const { data } = await socialApi.post<ApiResponse<VerifiedReview>>(`/api/v1/admin/reviews/${id}/approve`);
  return data;
}

export async function rejectReview(id: string, rejectionReason?: string) {
  const { data } = await socialApi.post<ApiResponse<VerifiedReview>>(`/api/v1/admin/reviews/${id}/reject`, {
    rejectionReason,
  });
  return data;
}

export async function removePost(postId: string) {
  const { data } = await socialApi.delete<ApiResponse<void>>(`/api/v1/admin/posts/${postId}`);
  return data;
}

export async function suspendUserAdmin(userId: string, reason: string) {
  const { data } = await socialApi.post<ApiResponse<void>>(`/api/v1/admin/users/${userId}/suspend`, { reason });
  return data;
}

export async function getReportsQueue(page = 0) {
  const { data } = await socialApi.get<ApiResponse<{ content: ContentReport[] }>>(
    "/api/v1/admin/reports/queue",
    { params: { page } }
  );
  return data;
}

export async function reportContent(payload: { entityType: string; entityId: string; reason: string }) {
  const { data } = await socialApi.post("/api/v1/reports", payload);
  return data;
}

export async function getNotifications() {
  const { data } = await socialApi.get<ApiResponse<{ content: unknown[] }>>("/api/v1/notifications");
  return data;
}
