import axios from "axios";
import type { ApiResponse } from "@/lib/types";
import { attachForbiddenHandler } from "@/lib/api/axios-auth";
import { attachAuthInterceptors } from "@/lib/api/attach-auth";

const TRIP_API = process.env.NEXT_PUBLIC_TRIP_API_URL ?? "http://localhost:8082";

export const tripApi = axios.create({ baseURL: TRIP_API });
attachForbiddenHandler(tripApi);
attachAuthInterceptors(tripApi);

export type TripStatus = "DRAFT" | "PLANNED" | "ACTIVE" | "COMPLETED" | "CANCELLED";
export type BudgetType = "LOW" | "MEDIUM" | "LUXURY";
export type TransportType =
  | "TAXI"
  | "BIKE_RENTAL"
  | "CAR_RENTAL"
  | "BUS"
  | "TRAIN"
  | "FLIGHT"
  | "PERSONAL_VEHICLE";
export type IdProofType = "AADHAAR" | "PASSPORT";
export type EmergencyType = "HOSPITAL" | "POLICE" | "GARAGE" | "PHARMACY";

export interface TripSummary {
  id: string;
  title?: string;
  status: TripStatus;
  destinationCity: string;
  startDate: string;
  endDate: string;
  budgetAmount: number;
  totalEstimatedCost?: number;
  withinBudget?: boolean;
}

export interface TripMember {
  id: string;
  fullName: string;
  age?: number;
  gender?: string;
  idProofUploaded?: boolean;
}

export interface SavedMember {
  id: string;
  fullName: string;
  idProofType?: IdProofType;
  idNumber?: string;
  age?: number;
  gender?: string;
}

export interface BudgetAnalysis {
  budgetAmount: number;
  totalCost: number;
  budgetRemaining: number;
  withinBudget: boolean;
  transportCost: number;
  stayCost: number;
  foodCost: number;
  entryFees: number;
  petrolCost: number;
  rentalCost?: number;
  tollCost?: number;
  parkingCost?: number;
  emergencyBuffer?: number;
  travelerCount?: number;
  perPersonCost?: number;
  transportPerPerson?: number;
  stayPerPerson?: number;
  foodPerPerson?: number;
  roomsRequired?: number;
  stayPlanNote?: string;
  transportPlanNote?: string;
  optimizationOptions?: {
    code?: string;
    title: string;
    description: string;
    estimatedSavings: number;
  }[];
}

export interface PlaceStop {
  id?: string;
  externalPlaceId?: string;
  placeName: string;
  placeSlug?: string;
  arrivalTime?: string;
  departureTime?: string;
  visitDurationMinutes?: number;
  distanceFromPrevKm?: number;
  entryFee?: number;
  sequenceOrder?: number;
}

export interface ItineraryDay {
  dayNumber: number;
  planDate: string;
  title: string;
  totalDistanceKm?: number;
  places: PlaceStop[];
}

export interface WeatherDay {
  forecastDate: string;
  tempMin?: number;
  tempMax?: number;
  description?: string;
  alertType?: string;
  alertMessage?: string;
}

export interface TripDetail extends TripSummary {
  destinationState?: string;
  destinationLat?: number;
  destinationLng?: number;
  budgetType: BudgetType;
  memberCount: number;
  preferenceSlugs?: string[];
  transportType?: TransportType;
  budget?: BudgetAnalysis;
  itinerary?: { totalDistanceKm: number; days: ItineraryDay[] };
  weather?: WeatherDay[];
  members?: TripMember[];
  shareToken?: string;
}

export interface PageResult<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
}

export interface EmergencyLocation {
  id?: string;
  name: string;
  distanceKm: number;
  phone?: string;
  locationType: string;
  latitude?: number;
  longitude?: number;
  /** @deprecated use latitude/longitude */
  lat?: number;
  /** @deprecated use latitude/longitude */
  lng?: number;
  source?: string;
  phoneVerified?: boolean;
  address?: string;
}

export interface EmergencyHelpline {
  name: string;
  number: string;
  countryCode?: string;
  source?: string;
}

export interface EmergencySearchResult {
  locations: EmergencyLocation[];
  helplines: EmergencyHelpline[];
  source?: string;
  notice?: string;
}

const PREFERENCE_OPTIONS = [
  { slug: "temples", label: "Temples", emoji: "🛕" },
  { slug: "treks", label: "Trekking", emoji: "🥾" },
  { slug: "snow-activities", label: "Snow", emoji: "❄️" },
  { slug: "cafes", label: "Cafes", emoji: "☕" },
  { slug: "adventure-sports", label: "Adventure", emoji: "🧗" },
  { slug: "beaches", label: "Beaches", emoji: "🏖️" },
  { slug: "historical-places", label: "Historical", emoji: "🏛️" },
  { slug: "waterfalls", label: "Waterfalls", emoji: "💧" },
  { slug: "wildlife-parks", label: "Wildlife", emoji: "🦌" },
  { slug: "clubs-bars", label: "Nightlife", emoji: "🌙" },
] as const;

export { PREFERENCE_OPTIONS };

export async function createTrip(payload: Record<string, unknown>) {
  const { data } = await tripApi.post<ApiResponse<TripSummary>>("/api/v1/trips", payload);
  return data;
}

export async function getTrip(id: string) {
  const { data } = await tripApi.get<ApiResponse<TripDetail>>(`/api/v1/trips/${id}`);
  return data;
}

export async function getSharedTrip(token: string) {
  const { data } = await tripApi.get<ApiResponse<TripDetail>>(`/api/v1/trips/shared/${token}`);
  return data;
}

export async function listTrips(page = 0) {
  const { data } = await tripApi.get<ApiResponse<PageResult<TripSummary>>>("/api/v1/trips", {
    params: { page, size: 20 },
  });
  return data;
}

export async function addMember(
  tripId: string,
  member: {
    fullName: string;
    age?: number;
    gender?: string;
    idProofType?: IdProofType;
    idNumber?: string;
    savedMemberId?: string;
  }
) {
  const { data } = await tripApi.post<ApiResponse<TripMember>>(`/api/v1/trips/${tripId}/members`, member);
  return data;
}

export async function removeMember(tripId: string, memberId: string) {
  const { data } = await tripApi.delete<ApiResponse<void>>(`/api/v1/trips/${tripId}/members/${memberId}`);
  return data;
}

export async function uploadMemberIdProof(tripId: string, memberId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  // Do NOT set Content-Type manually — axios must auto-generate it with the multipart boundary
  const { data } = await tripApi.post<ApiResponse<string>>(
    `/api/v1/trips/${tripId}/members/${memberId}/id-proof`,
    form
  );
  return data;
}

export async function listSavedMembers() {
  const { data } = await tripApi.get<ApiResponse<SavedMember[]>>("/api/v1/saved-members");
  return data;
}

export async function saveTransport(tripId: string, transport: Record<string, unknown>) {
  const { data } = await tripApi.put(`/api/v1/trips/${tripId}/transport`, transport);
  return data;
}

export async function generateItinerary(
  tripId: string,
  options?: { selectedPlaceIds?: string[]; searchRadiusKm?: number }
) {
  const { data } = await tripApi.post<ApiResponse<{ tripId: string; days: ItineraryDay[]; totalDistanceKm?: number }>>(
    `/api/v1/trips/${tripId}/itinerary/generate`,
    {
      selectedPlaceIds: options?.selectedPlaceIds,
      searchRadiusKm: options?.searchRadiusKm ?? 100,
    }
  );
  return data;
}

export async function addItineraryPlace(tripId: string, externalPlaceId: string, dayNumber: number) {
  const { data } = await tripApi.post<ApiResponse<{ days: ItineraryDay[] }>>(
    `/api/v1/trips/${tripId}/itinerary/places`,
    { externalPlaceId, dayNumber }
  );
  return data;
}

export async function deleteTrip(tripId: string) {
  const { data } = await tripApi.delete<ApiResponse<void>>(`/api/v1/trips/${tripId}`);
  return data;
}

export function canDeleteTrip(status: TripStatus) {
  return status !== "ACTIVE" && status !== "COMPLETED";
}

export async function removeItineraryPlace(tripId: string, placeId: string) {
  const { data } = await tripApi.delete<ApiResponse<{ days: ItineraryDay[]; totalDistanceKm?: number }>>(
    `/api/v1/trips/${tripId}/itinerary/places/${placeId}`
  );
  return data;
}

export async function getBudget(tripId: string) {
  const { data } = await tripApi.get<ApiResponse<BudgetAnalysis>>(`/api/v1/trips/${tripId}/budget`);
  return data;
}

export async function recalculateBudget(tripId: string) {
  const { data } = await tripApi.post<ApiResponse<BudgetAnalysis>>(`/api/v1/trips/${tripId}/budget/recalculate`);
  return data;
}

export async function refreshWeather(tripId: string) {
  const { data } = await tripApi.post<ApiResponse<WeatherDay[]>>(`/api/v1/trips/${tripId}/weather/refresh`);
  return data;
}

export async function getEmergency(tripId: string, type: EmergencyType) {
  const { data } = await tripApi.get<ApiResponse<EmergencySearchResult>>(`/api/v1/trips/${tripId}/emergency`, {
    params: { type },
  });
  return data;
}

export async function getEmergencyHelplines(tripId: string) {
  const { data } = await tripApi.get<ApiResponse<EmergencyHelpline[]>>(
    `/api/v1/trips/${tripId}/emergency/helplines`
  );
  return data;
}

export async function duplicateTrip(tripId: string) {
  const { data } = await tripApi.post<ApiResponse<TripSummary>>(`/api/v1/trips/${tripId}/duplicate`);
  return data;
}
