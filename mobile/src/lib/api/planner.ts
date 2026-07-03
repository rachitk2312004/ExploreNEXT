import { createAuthenticatedClient } from "../api";
import type { ApiResponse, PageResult } from "./types";

const TRIP_API = process.env.EXPO_PUBLIC_TRIP_API_URL ?? "http://localhost:8082";

export const tripClient = createAuthenticatedClient(TRIP_API);

export type AiSessionStatus = "ACTIVE" | "COMPLETED";

export interface TravelIntent {
  destination: string;
  budget: number;
  startDate: string;
  endDate: string;
  groupSize: number;
  durationDays: number;
  accommodationPreference: string;
  transportPreferences: string[];
  activities: string[];
  landmarks: string[];
}

export interface BudgetBreakdown {
  totalBudget: number;
  accommodation: number;
  transport: number;
  activities: number;
  food: number;
  taxesAndFees: number;
}

export interface ItineraryActivity {
  type: string;
  time: string;
  title: string;
  description?: string;
  bookingLink?: string;
}

export interface ItineraryDayPlan {
  dayNumber: number;
  date: string;
  title: string;
  activities: ItineraryActivity[];
}

export interface PlannerListingCard {
  id: string;
  entityType: string;
  title: string;
  city?: string;
  totalPrice?: number;
  pricePerNight?: number;
  rating?: number;
  bookingLink?: string;
  imageUrl?: string;
}

export interface PlannerSession {
  id: string;
  tripId?: string;
  status: AiSessionStatus;
  rawPrompt: string;
  intent?: TravelIntent;
  budget?: BudgetBreakdown;
  itinerary?: ItineraryDayPlan[];
  recommendations?: PlannerListingCard[];
  shareToken?: string;
  createdAt: string;
}

export async function createPlannerSession(prompt: string) {
  const { data } = await tripClient.post<ApiResponse<PlannerSession>>("/api/v1/planner/sessions", { prompt });
  return data;
}

export async function planSession(sessionId: string) {
  const { data } = await tripClient.post<ApiResponse<PlannerSession>>(`/api/v1/planner/sessions/${sessionId}/plan`);
  return data;
}

export async function chatPlanner(sessionId: string, message: string) {
  const { data } = await tripClient.post<ApiResponse<{ reply: string; session: PlannerSession }>>(
    `/api/v1/planner/sessions/${sessionId}/chat`,
    { message }
  );
  return data;
}

export async function getPlannerSession(sessionId: string) {
  const { data } = await tripClient.get<ApiResponse<PlannerSession>>(`/api/v1/planner/sessions/${sessionId}`);
  return data;
}

export async function getMyPlannerSessions(page = 0, size = 20) {
  const { data } = await tripClient.get<ApiResponse<PageResult<PlannerSession>>>(
    `/api/v1/planner/sessions/mine?page=${page}&size=${size}`
  );
  return data;
}

export async function getSharedPlan(token: string) {
  const { data } = await tripClient.get<ApiResponse<PlannerSession>>(`/api/v1/planner/shared/${token}`);
  return data;
}

export async function getAdminAiAnalytics() {
  const { data } = await tripClient.get<ApiResponse<Record<string, unknown>>>("/api/v1/admin/ai/analytics");
  return data;
}

export interface AiImpression {
  listingId: string;
  listingTitle: string;
  entityType: string;
  impressions: number;
  conversions: number;
}

export async function getPartnerAiImpressions(partnerId: string) {
  const { data } = await tripClient.get<ApiResponse<AiImpression[]>>(
    `/api/v1/partner/ai/impressions?partnerId=${partnerId}`
  );
  return data;
}
