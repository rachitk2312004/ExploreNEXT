import { bookingClient } from "./booking-client";
import type { ApiResponse } from "./types";
import type { PaymentCheckoutDetails } from "../checkout";

export type RideServiceType = "CITY_RIDE" | "AIRPORT_PICKUP" | "AIRPORT_DROP" | "HOURLY_RENTAL" | "OUTSTATION" | "ONE_WAY" | "ROUND_TRIP";
export type VehicleCategory = "MINI" | "SEDAN" | "SUV" | "LUXURY" | "ELECTRIC";

export interface TaxiOperator {
  id: string;
  name: string;
  baseCity: string;
  description?: string;
  coverImageUrl?: string;
  currency?: string;
  latitude?: number;
  longitude?: number;
}

export interface TaxiOperatorDetail {
  operator: TaxiOperator;
  vehicles?: { id: string; name: string; category: VehicleCategory; seats: number }[];
}

export interface FareBreakdown {
  currency: string;
  total: number;
  fareSubtotal?: number;
}

export interface FareEstimate {
  operatorId: string;
  vehicleId?: string;
  vehicleName?: string;
  serviceType: RideServiceType;
  fare: FareBreakdown;
}

export interface FareEstimatePayload {
  operatorId: string;
  vehicleId?: string;
  requestedCategory?: VehicleCategory;
  serviceType: RideServiceType;
  pickupLat?: number;
  pickupLng?: number;
  destinationLat?: number;
  destinationLng?: number;
  distanceKm?: number;
  scheduledAt?: string;
  rentalHours?: number;
  couponCode?: string;
}

export interface TaxiBookingPayload {
  operatorId: string;
  vehicleId?: string;
  requestedCategory?: VehicleCategory;
  serviceType: RideServiceType;
  pickupAddress: string;
  pickupLat?: number;
  pickupLng?: number;
  destinationAddress?: string;
  destinationLat?: number;
  destinationLng?: number;
  distanceKm?: number;
  scheduledAt?: string;
  scheduleNow: boolean;
  passengers: number;
  rentalHours?: number;
  couponCode?: string;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  /** Stable key for one booking attempt; reused on network retries. */
  idempotencyKey?: string;
}

export async function getTaxiDetail(id: string) {
  const { data } = await bookingClient.get<ApiResponse<TaxiOperatorDetail>>(`/api/v1/taxis/${id}`);
  return data;
}

export async function estimateFare(payload: FareEstimatePayload) {
  const { data } = await bookingClient.post<ApiResponse<FareEstimate>>("/api/v1/taxis/fare-estimate", payload);
  return data;
}

export async function createTaxiBooking(payload: TaxiBookingPayload) {
  const { data } = await bookingClient.post<
    ApiResponse<{ id: string; status?: string; checkout?: PaymentCheckoutDetails }>
  >("/api/v1/taxi-bookings", payload);
  return data;
}
