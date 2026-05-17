import axios from "axios";
import { getAccessToken } from "../api";

const SOCIAL_API = process.env.EXPO_PUBLIC_SOCIAL_API_URL ?? "http://localhost:8084";

export const socialClient = axios.create({ baseURL: SOCIAL_API });

socialClient.interceptors.request.use(async (config) => {
  const token = await getAccessToken();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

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
  placeName?: string;
  placeSlug?: string;
  rating: number;
  title?: string;
  body?: string;
  status?: string;
  verifiedTraveler?: boolean;
  createdAt?: string;
  rejectionReason?: string;
  authorName?: string;
}

export interface ContentReport {
  id: string;
  entityType: string;
  entityId: string;
  reason: string;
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
  const { data } = await socialClient.get("/api/v1/feed", { params: { cursor, size } });
  return data.data as CursorFeed;
}

export async function getTrendingFeed(size = 20) {
  const { data } = await socialClient.get("/api/v1/feed/trending", { params: { size } });
  return data.data as CursorFeed;
}

export async function fetchFeedByMode(mode: FeedMode, cursor?: string): Promise<CursorFeed> {
  if (mode === "trending") return getTrendingFeed();
  const feed = await getFeed(cursor);
  if (mode === "latest") {
    feed.content = [...feed.content].sort(
      (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    );
  }
  return feed;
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
  mediaUris?: { uri: string; name: string; type: string }[]
) {
  const form = new FormData();
  form.append(
    "post",
    {
      uri: `data:application/json,${encodeURIComponent(JSON.stringify(post))}`,
      type: "application/json",
      name: "post.json",
    } as never
  );
  mediaUris?.forEach((m) => form.append("media", { uri: m.uri, name: m.name, type: m.type } as never));
  const { data } = await socialClient.post("/api/v1/posts", form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data.data as Post;
}

export async function likePost(postId: string) {
  await socialClient.post(`/api/v1/posts/${postId}/like`, {
    targetId: postId,
    targetType: "POST",
    postId,
  });
}

export async function unlikePost(postId: string) {
  await socialClient.delete(`/api/v1/posts/${postId}/like`, {
    data: { targetId: postId, targetType: "POST" },
  });
}

export async function savePost(postId: string) {
  await socialClient.post(`/api/v1/posts/${postId}/save`, {});
}

export async function sharePost(postId: string) {
  await socialClient.post(`/api/v1/posts/${postId}/share`, { shareType: "INTERNAL" });
}

export async function getComments(postId: string) {
  const { data } = await socialClient.get(`/api/v1/posts/${postId}/comments`);
  return (data.data?.content ?? data.data ?? []) as Comment[];
}

export async function addComment(postId: string, content: string, authorName: string) {
  const { data } = await socialClient.post(`/api/v1/posts/${postId}/comments`, { content, authorName });
  return data.data as Comment;
}

export async function reportContent(payload: { entityType: string; entityId: string; reason: string }) {
  await socialClient.post("/api/v1/reports", payload);
}

export async function getUnreadNotificationCount() {
  const { data } = await socialClient.get("/api/v1/notifications/unread-count");
  return Number(data.data ?? 0);
}

export async function getAdminAnalytics(period = "DAYS_30") {
  const { data } = await socialClient.get("/api/v1/admin/analytics", { params: { period } });
  return data.data as AdminAnalytics;
}

export async function getModerationQueue(page = 0) {
  const { data } = await socialClient.get("/api/v1/admin/moderation/queue", { params: { page } });
  return (data.data?.content ?? []) as VerifiedReview[];
}

export async function approveReview(id: string) {
  const { data } = await socialClient.post(`/api/v1/admin/reviews/${id}/approve`);
  return data.data as VerifiedReview;
}

export async function rejectReview(id: string, rejectionReason?: string) {
  const { data } = await socialClient.post(`/api/v1/admin/reviews/${id}/reject`, { rejectionReason });
  return data.data as VerifiedReview;
}

export async function removePost(postId: string) {
  await socialClient.delete(`/api/v1/admin/posts/${postId}`);
}

export async function suspendUserAdmin(userId: string, reason: string) {
  await socialClient.post(`/api/v1/admin/users/${userId}/suspend`, { reason });
}

export async function getReportsQueue(page = 0) {
  const { data } = await socialClient.get("/api/v1/admin/reports/queue", { params: { page } });
  return (data.data?.content ?? []) as ContentReport[];
}
