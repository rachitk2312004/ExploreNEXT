import { createAuthenticatedClient } from "../api";
import type { ApiResponse } from "./types";

const TRIP_API = process.env.EXPO_PUBLIC_TRIP_API_URL ?? "http://localhost:8082";

export const tripClient = createAuthenticatedClient(TRIP_API);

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
  destinationState?: string;
  startDate: string;
  endDate: string;
  budgetAmount: number;
  totalEstimatedCost?: number;
  budgetRemaining?: number;
  withinBudget?: boolean;
  memberCount?: number;
  totalDistanceKm?: number;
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
  petrolCost?: number;
  rentalCost?: number;
  emergencyBuffer?: number;
  optimizationOptions?: {
    code?: string;
    title: string;
    description: string;
    estimatedSavings: number;
  }[];
}

export interface PlaceStop {
  id?: string;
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
}

export interface TripDetail extends TripSummary {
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

export interface EmergencyLocation {
  id?: string;
  name: string;
  distanceKm: number;
  phone?: string;
  locationType: string;
  latitude?: number;
  longitude?: number;
  lat?: number;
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

export interface PageResult<T> {
  content: T[];
  totalElements: number;
}

export async function createTrip(payload: Record<string, unknown>) {
  const { data } = await tripClient.post("/api/v1/trips", payload);
  return data.data as TripSummary;
}

export async function getTrip(id: string) {
  const { data } = await tripClient.get(`/api/v1/trips/${id}`);
  return data.data as TripDetail;
}

export async function listTrips(page = 0) {
  const { data } = await tripClient.get("/api/v1/trips", { params: { page, size: 20 } });
  return (data.data?.content ?? []) as TripSummary[];
}

export async function listTripHistory(page = 0) {
  const { data } = await tripClient.get("/api/v1/trips/history", { params: { page, size: 20 } });
  return (data.data?.content ?? []) as TripSummary[];
}

export async function addMember(
  tripId: string,
  member: {
    fullName: string;
    age?: number;
    gender?: string;
    idProofType?: IdProofType;
    idNumber?: string;
  }
) {
  const { data } = await tripClient.post(`/api/v1/trips/${tripId}/members`, member);
  return data.data as TripMember;
}

export async function listSavedMembers() {
  const { data } = await tripClient.get("/api/v1/saved-members");
  return (data.data ?? []) as SavedMember[];
}

export async function saveTransport(tripId: string, transportType: TransportType) {
  const { data } = await tripClient.put(`/api/v1/trips/${tripId}/transport`, {
    transportType,
    preferred: true,
  });
  return data;
}

export async function generateItinerary(tripId: string) {
  const { data } = await tripClient.post(`/api/v1/trips/${tripId}/itinerary/generate`, {});
  return data.data;
}

export async function getBudget(tripId: string) {
  const { data } = await tripClient.get(`/api/v1/trips/${tripId}/budget`);
  return data.data as BudgetAnalysis;
}

export async function refreshWeather(tripId: string) {
  const { data } = await tripClient.post(`/api/v1/trips/${tripId}/weather/refresh`);
  return (data.data ?? []) as WeatherDay[];
}

export async function getEmergency(tripId: string, type: EmergencyType) {
  const { data } = await tripClient.get(`/api/v1/trips/${tripId}/emergency`, { params: { type } });
  return data.data as EmergencySearchResult;
}

export async function getEmergencyHelplines(tripId: string) {
  const { data } = await tripClient.get(`/api/v1/trips/${tripId}/emergency/helplines`);
  return (data.data ?? []) as EmergencyHelpline[];
}

export async function uploadMemberIdProof(tripId: string, memberId: string, uri: string, name: string, type: string) {
  const form = new FormData();
  form.append("file", { uri, name, type } as never);
  const { data } = await tripClient.post(`/api/v1/trips/${tripId}/members/${memberId}/id-proof`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data.data as string;
}
