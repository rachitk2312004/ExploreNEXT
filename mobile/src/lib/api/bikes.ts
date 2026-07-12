import { bookingClient } from "./booking-client";
import type { ApiResponse } from "./types";
import type { PaymentCheckoutDetails } from "../checkout";

export type RentalType = "HOURLY" | "HALF_DAY" | "FULL_DAY" | "WEEKLY" | "MONTHLY";

export interface Bike {
  id: string;
  operatorId: string;
  name: string;
  brand?: string;
  model?: string;
  category?: string;
  fullDayRate?: number;
  hourlyRate?: number;
  coverImageUrl?: string;
  status?: string;
}

export interface BikeFareQuote {
  currency: string;
  rentalType: RentalType;
  total: number;
  depositAmount?: number;
  fareSubtotal?: number;
}

export interface BikeFareQuotePayload {
  bikeId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  couponCode?: string;
}

export interface BikeBookingPayload {
  bikeId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  pickupLocation?: string;
  returnLocation?: string;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  couponCode?: string;
  /** Stable key for one booking attempt; reused on network retries. */
  idempotencyKey?: string;
}

export async function getBikeDetail(id: string) {
  const { data } = await bookingClient.get<ApiResponse<Bike>>(`/api/v1/bikes/${id}`);
  return data;
}

export async function quoteBikeFare(payload: BikeFareQuotePayload) {
  const { data } = await bookingClient.post<ApiResponse<BikeFareQuote>>("/api/v1/bikes/quote", payload);
  return data;
}

export async function createBikeBooking(payload: BikeBookingPayload) {
  const { data } = await bookingClient.post<
    ApiResponse<{ id: string; status?: string; checkout?: PaymentCheckoutDetails }>
  >("/api/v1/bike-bookings", payload);
  return data;
}
