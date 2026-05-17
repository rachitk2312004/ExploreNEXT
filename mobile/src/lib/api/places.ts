import axios from "axios";
import { getAccessToken } from "../api";

const PLACE_API = process.env.EXPO_PUBLIC_PLACE_API_URL ?? "http://localhost:8081";

export const placeClient = axios.create({ baseURL: PLACE_API });

placeClient.interceptors.request.use(async (config) => {
  const token = await getAccessToken();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

export type PlaceCard = {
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
};

export type PlaceCategory = {
  id: string;
  name: string;
  slug: string;
  description?: string;
  iconUrl?: string;
  placeCount?: number;
};

export type PlaceDetail = PlaceCard & {
  fullDescription?: string;
  address?: string;
  landmark?: string;
  district?: string;
  country?: string;
  latitude?: number;
  longitude?: number;
  googleMapsLink?: string;
  websiteUrl?: string;
  contactNumber?: string;
  media?: { id?: string; url: string; type: string; thumbnailUrl?: string; order?: number }[];
  categories?: PlaceCategory[];
  similarPlaces?: PlaceCard[];
  nearbyPlaces?: PlaceCard[];
  reviews?: {
    id: string;
    userId: string;
    rating: number;
    title?: string;
    content: string;
    status: string;
    createdAt: string;
  }[];
  ratingDistribution?: { r1: number; r2: number; r3: number; r4: number; r5: number };
  timing?: {
    openingTime?: string;
    closingTime?: string;
    closedDays?: string;
    bestVisitTime?: string;
    recommendedDuration?: string;
  };
  ticket?: {
    freeEntry: boolean;
    adultPrice?: number;
    childPrice?: number;
    currency?: string;
  };
  restriction?: {
    minAge?: number;
    maxAge?: number;
    genderRestriction?: string;
    petsAllowed?: boolean;
  };
};

export type PlaceSearchParams = {
  city?: string;
  q?: string;
  categories?: string[];
  lat?: number;
  lng?: number;
  radiusKm?: number;
  minRating?: number;
  freeOnly?: boolean;
  familyFriendly?: boolean;
  page?: number;
  size?: number;
};

function buildParams(params: PlaceSearchParams) {
  const { categories, ...rest } = params;
  const out: Record<string, string | number | boolean | string[]> = {};
  Object.entries(rest).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") out[k] = v as number | boolean | string;
  });
  if (categories?.length) out.categories = categories;
  return out;
}

export async function searchPlaces(params: PlaceSearchParams) {
  const { data } = await placeClient.get("/api/v1/places/search", {
    params: buildParams(params),
    paramsSerializer: { indexes: null },
  });
  return data.data as {
    content: PlaceCard[];
    totalElements: number;
    page: number;
    size: number;
    last: boolean;
  };
}

export async function getTrendingPlaces(city?: string) {
  const { data } = await placeClient.get("/api/v1/places/trending", { params: city ? { city } : {} });
  return (data.data ?? []) as PlaceCard[];
}

export async function getPlace(slug: string, lat?: number, lng?: number) {
  const { data } = await placeClient.get(`/api/v1/places/${slug}`, { params: { lat, lng } });
  return data.data as PlaceDetail;
}

export async function getCategories(city?: string) {
  const url = city ? `/api/v1/categories/available?city=${encodeURIComponent(city)}` : "/api/v1/categories";
  const { data } = await placeClient.get(url);
  return (data.data ?? []) as PlaceCategory[];
}

export type SubmitPlacePayload = {
  name: string;
  shortDescription?: string;
  fullDescription: string;
  city: string;
  state?: string;
  latitude: number;
  longitude: number;
  categoryIds: string[];
  submissionNotes?: string;
  timing?: { openingTime?: string; closingTime?: string; bestVisitTime?: string };
  ticket?: { freeEntry: boolean; adultPrice?: number; currency?: string };
};

export async function submitPlace(payload: SubmitPlacePayload) {
  const { data } = await placeClient.post("/api/v1/places/submit", payload);
  return data.data as PlaceCard;
}

export async function uploadPlaceMedia(placeId: string, uri: string, fileName: string, mimeType: string, order = 0) {
  const form = new FormData();
  form.append("file", { uri, name: fileName, type: mimeType } as never);
  form.append("order", String(order));
  const { data } = await placeClient.post(`/api/v1/places/${placeId}/media`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function createPlaceReview(
  placeId: string,
  payload: { rating: number; title?: string; content: string }
) {
  const { data } = await placeClient.post(`/api/v1/places/${placeId}/reviews`, payload);
  return data.data;
}

export async function getPendingPlaces(page = 0) {
  const { data } = await placeClient.get("/api/v1/admin/places/pending", { params: { page, size: 20 } });
  return (data.data?.content ?? data.data ?? []) as PlaceCard[];
}

export async function moderatePlace(id: string, approved: boolean, reason?: string) {
  const { data } = await placeClient.put(`/api/v1/admin/places/${id}/moderate`, {
    approved,
    rejectionReason: reason,
  });
  return data.data as PlaceCard;
}
