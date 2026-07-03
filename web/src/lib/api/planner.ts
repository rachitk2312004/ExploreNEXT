import { tripApi } from "@/lib/api/trips";
import type { ApiResponse } from "@/lib/types";
import type { PageResult } from "@/lib/api/trips";

export type AiSessionStatus = "ACTIVE" | "COMPLETED";
export type AccommodationPreference = "HOTEL" | "HOSTEL" | "HOUSE" | "ANY";
export type AiEntityType = "HOTEL" | "HOSTEL" | "HOUSE" | "TAXI" | "BUS" | "BIKE" | "CAR";

export interface TravelIntent {
  destination: string;
  budget: number;
  startDate: string;
  endDate: string;
  groupSize: number;
  durationDays: number;
  accommodationPreference: AccommodationPreference;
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
  items?: { label: string; amount: number; percent: number }[];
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
  partnerId?: string;
  entityType: AiEntityType;
  title: string;
  description?: string;
  city?: string;
  pricePerNight?: number;
  totalPrice?: number;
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
  updatedAt: string;
}

export interface PlannerChatResponse {
  reply: string;
  session: PlannerSession;
}

export interface AiAnalytics {
  popularDestinations: { destination: string; count: number }[];
  popularPrompts: { prompt: string; count: number }[];
  totalSessions: number;
  successfulPlans: number;
  recommendationImpressions: number;
  bookingConversions: number;
}

export async function createPlannerSession(prompt: string) {
  const { data } = await tripApi.post<ApiResponse<PlannerSession>>("/api/v1/planner/sessions", { prompt });
  return data;
}

export async function planSession(sessionId: string) {
  const { data } = await tripApi.post<ApiResponse<PlannerSession>>(`/api/v1/planner/sessions/${sessionId}/plan`);
  return data;
}

export async function chatPlanner(sessionId: string, message: string) {
  const { data } = await tripApi.post<ApiResponse<PlannerChatResponse>>(
    `/api/v1/planner/sessions/${sessionId}/chat`,
    { message }
  );
  return data;
}

export async function getPlannerSession(sessionId: string) {
  const { data } = await tripApi.get<ApiResponse<PlannerSession>>(`/api/v1/planner/sessions/${sessionId}`);
  return data;
}

export async function getMyPlannerSessions(page = 0, size = 20) {
  const { data } = await tripApi.get<ApiResponse<PageResult<PlannerSession>>>(
    `/api/v1/planner/sessions/mine?page=${page}&size=${size}`
  );
  return data;
}

export async function duplicatePlannerSession(sessionId: string) {
  const { data } = await tripApi.post<ApiResponse<PlannerSession>>(
    `/api/v1/planner/sessions/${sessionId}/duplicate`
  );
  return data;
}

export async function exportPlannerHtml(sessionId: string) {
  const { data } = await tripApi.get<string>(`/api/v1/planner/sessions/${sessionId}/export/html`, {
    responseType: "text" as const,
  });
  return data;
}

export async function getSharedPlan(token: string) {
  const { data } = await tripApi.get<ApiResponse<PlannerSession>>(`/api/v1/planner/shared/${token}`);
  return data;
}

export async function getAdminAiAnalytics() {
  const { data } = await tripApi.get<ApiResponse<AiAnalytics>>("/api/v1/admin/ai/analytics");
  return data;
}

export const EXAMPLE_PROMPTS = [
  "I want a 5-day trip to Manali for under ₹25,000 with a bike rental and a hotel near Mall Road.",
  "Plan a budget hostel trip to Goa for 3 friends next month.",
  "Weekend in Jaipur with a taxi and homestay under ₹15,000.",
];
