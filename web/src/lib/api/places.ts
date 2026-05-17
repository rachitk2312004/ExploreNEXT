import axios from "axios";
import type { ApiResponse } from "@/lib/types";
import { attachForbiddenHandler } from "@/lib/api/axios-auth";
import { attachAuthInterceptors } from "@/lib/api/attach-auth";

const PLACE_API = process.env.NEXT_PUBLIC_PLACE_API_URL ?? "http://localhost:8081";

/** Authenticated client (submit, reviews, admin). */
export const placeApi = axios.create({ baseURL: PLACE_API });
attachForbiddenHandler(placeApi);
attachAuthInterceptors(placeApi);

/** Public read client — no Bearer token (avoids 403 when token is stale on open GET routes). */
const placePublicApi = axios.create({ baseURL: PLACE_API });
attachForbiddenHandler(placePublicApi);

export interface PlaceCard {
  id: string;
  name: string;
  slug: string;
  shortDescription?: string;
  city: string;
  state?: string;
  averageRating: number;
  totalReviews: number;
  categoryNames: string[];
  coverImageUrl?: string;
  verified: boolean;
  freeEntry: boolean;
  distanceKm?: number;
  openNow?: boolean;
  latitude?: number;
  longitude?: number;
  hasVideo?: boolean;
  status?: string;
}

export interface PlaceReview {
  id: string;
  userId: string;
  rating: number;
  title?: string;
  content: string;
  status: string;
  createdAt: string;
}

export interface PlaceDetail {
  id: string;
  name: string;
  slug: string;
  shortDescription?: string;
  fullDescription?: string;
  address?: string;
  landmark?: string;
  city: string;
  state?: string;
  country?: string;
  latitude?: number;
  longitude?: number;
  verified: boolean;
  averageRating: number;
  totalReviews: number;
  googleMapsLink?: string;
  websiteUrl?: string;
  contactNumber?: string;
  media?: { id?: string; url: string; type: string; thumbnailUrl?: string; order?: number }[];
  categories?: { id?: string; name: string; slug: string; iconUrl?: string }[];
  similarPlaces?: PlaceCard[];
  nearbyPlaces?: PlaceCard[];
  reviews?: PlaceReview[];
  openNow?: boolean;
  ticket?: { freeEntry: boolean; adultPrice?: number; childPrice?: number; currency?: string };
  timing?: {
    openingTime?: string;
    closingTime?: string;
    closedDays?: string;
    bestVisitTime?: string;
    recommendedDuration?: string;
  };
  restriction?: {
    minAge?: number;
    maxAge?: number;
    genderRestriction?: string;
    petsAllowed?: boolean;
  };
}

export interface PageResult<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface Category {
  id: string;
  name: string;
  slug: string;
  description?: string;
  iconUrl?: string;
  placeCount?: number;
  active?: boolean;
}

export interface AdminPlacePayload {
  name: string;
  shortDescription?: string;
  fullDescription?: string;
  address?: string;
  landmark?: string;
  city: string;
  district?: string;
  state?: string;
  country?: string;
  postalCode?: string;
  latitude: number;
  longitude: number;
  googleMapsLink?: string;
  websiteUrl?: string;
  contactNumber?: string;
  categoryIds: string[];
  familyFriendly?: boolean;
  adventureLevel?: number;
  timing?: {
    openingTime?: string;
    closingTime?: string;
    closedDays?: string;
    bestVisitTime?: string;
    recommendedDuration?: string;
  };
  ticket?: {
    freeEntry: boolean;
    currency?: string;
    adultPrice?: number;
    childPrice?: number;
    foreignTouristPrice?: number;
  };
}

export interface CategoryPayload {
  name: string;
  description?: string;
  iconUrl?: string;
  active?: boolean;
}

export interface PlaceSearchParams {
  city?: string;
  q?: string;
  categories?: string[];
  ids?: string[];
  lat?: number;
  lng?: number;
  radiusKm?: number;
  minRating?: number;
  freeOnly?: boolean;
  familyFriendly?: boolean;
  page?: number;
  size?: number;
}

function buildSearchParams(params: PlaceSearchParams): Record<string, string | number | boolean | string[]> {
  const { categories, ids, ...rest } = params;
  const out: Record<string, string | number | boolean | string[]> = {};
  Object.entries(rest).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") out[k] = v as number | boolean | string;
  });
  if (categories?.length) out.categories = categories;
  if (ids?.length) out.ids = ids;
  return out;
}

export async function searchPlaces(params: PlaceSearchParams) {
  const { data } = await placePublicApi.get<ApiResponse<PageResult<PlaceCard>>>("/api/v1/places/search", {
    params: buildSearchParams(params),
    paramsSerializer: { indexes: null },
  });
  return data;
}

export async function getTrendingPlaces(city?: string) {
  try {
    const { data } = await placePublicApi.get<ApiResponse<PlaceCard[]>>("/api/v1/places/trending", {
      params: city ? { city } : {},
    });
    return data;
  } catch {
    const fallback = await searchPlaces({ city, page: 0, size: 10 });
    return {
      ...fallback,
      data: fallback.data?.content ?? [],
      message: "Trending places",
    } as ApiResponse<PlaceCard[]>;
  }
}

export async function getPlace(slug: string, lat?: number, lng?: number) {
  const { data } = await placePublicApi.get<ApiResponse<PlaceDetail>>(`/api/v1/places/${slug}`, {
    params: { lat, lng },
  });
  return data;
}

export async function getCategories(city?: string) {
  const availableUrl = city
    ? `/api/v1/categories/available?city=${encodeURIComponent(city)}`
    : null;
  try {
    if (availableUrl) {
      const { data } = await placePublicApi.get<ApiResponse<Category[]>>(availableUrl);
      return data;
    }
    const { data } = await placePublicApi.get<ApiResponse<Category[]>>("/api/v1/categories");
    return data;
  } catch {
    const { data } = await placePublicApi.get<ApiResponse<Category[]>>("/api/v1/categories");
    return data;
  }
}

export interface SubmitPlacePayload {
  name: string;
  shortDescription?: string;
  fullDescription: string;
  address?: string;
  city: string;
  state?: string;
  latitude: number;
  longitude: number;
  categoryIds: string[];
  submissionNotes?: string;
  timing?: {
    openingTime?: string;
    closingTime?: string;
    bestVisitTime?: string;
  };
  ticket?: {
    freeEntry: boolean;
    adultPrice?: number;
    currency?: string;
  };
}

export async function submitPlace(payload: SubmitPlacePayload) {
  const { data } = await placeApi.post<ApiResponse<PlaceCard>>("/api/v1/places/submit", payload);
  return data;
}

export async function uploadPlaceMedia(placeId: string, file: File, order = 0) {
  const form = new FormData();
  form.append("file", file);
  form.append("order", String(order));
  const { data } = await placeApi.post<ApiResponse<void>>(`/api/v1/places/${placeId}/media`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function uploadAdminPlaceMedia(placeId: string, file: File, order = 0) {
  const form = new FormData();
  form.append("file", file);
  form.append("order", String(order));
  const { data } = await placeApi.post<ApiResponse<void>>(
    `/api/v1/admin/places/${placeId}/media`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteAdminPlaceMedia(placeId: string, mediaId: string) {
  const { data } = await placeApi.delete<ApiResponse<void>>(
    `/api/v1/admin/places/${placeId}/media/${mediaId}`
  );
  return data;
}

/** Upload up to 10 photos/videos after place create or update. */
export async function uploadPlaceMediaBatch(
  placeId: string,
  files: File[],
  startOrder = 0,
  admin = false
) {
  const upload = admin ? uploadAdminPlaceMedia : uploadPlaceMedia;
  for (let i = 0; i < files.length; i++) {
    await upload(placeId, files[i], startOrder + i);
  }
}

export async function createPlaceReview(
  placeId: string,
  payload: { rating: number; title?: string; content: string }
) {
  const { data } = await placeApi.post<ApiResponse<PlaceReview>>(`/api/v1/places/${placeId}/reviews`, payload);
  return data;
}

export async function getPendingPlaces(page = 0) {
  const { data } = await placeApi.get<ApiResponse<PageResult<PlaceCard>>>(
    "/api/v1/admin/places/pending",
    { params: { page } }
  );
  return data;
}

export async function moderatePlace(
  id: string,
  payload: { approved: boolean; rejectionReason?: string; verify?: boolean }
) {
  const { data } = await placeApi.put<ApiResponse<PlaceCard>>(`/api/v1/admin/places/${id}/moderate`, payload);
  return data;
}

export async function listAdminPlaces(params?: { status?: string; page?: number; size?: number }) {
  const { data } = await placeApi.get<ApiResponse<PageResult<PlaceCard>>>("/api/v1/admin/places", {
    params,
  });
  return data;
}

export async function createAdminPlace(payload: AdminPlacePayload) {
  const { data } = await placeApi.post<ApiResponse<PlaceDetail>>("/api/v1/admin/places", payload);
  return data;
}

export async function updateAdminPlace(id: string, payload: AdminPlacePayload) {
  const { data } = await placeApi.put<ApiResponse<PlaceDetail>>(`/api/v1/admin/places/${id}`, payload);
  return data;
}

export async function deleteAdminPlace(id: string) {
  const { data } = await placeApi.delete<ApiResponse<void>>(`/api/v1/admin/places/${id}`);
  return data;
}

export async function listAdminCategories() {
  const { data } = await placeApi.get<ApiResponse<Category[]>>("/api/v1/admin/categories");
  return data;
}

export async function createCategory(payload: CategoryPayload) {
  const { data } = await placeApi.post<ApiResponse<Category>>("/api/v1/admin/categories", payload);
  return data;
}

export async function updateCategory(id: string, payload: CategoryPayload) {
  const { data } = await placeApi.put<ApiResponse<Category>>(`/api/v1/admin/categories/${id}`, payload);
  return data;
}

export async function deleteCategory(id: string) {
  const { data } = await placeApi.delete<ApiResponse<void>>(`/api/v1/admin/categories/${id}`);
  return data;
}
