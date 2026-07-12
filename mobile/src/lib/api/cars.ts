import { bookingClient } from "./booking-client";
import type { ApiResponse } from "./types";
import type { PaymentCheckoutDetails } from "../checkout";

export type RentalType = "HOURLY" | "HALF_DAY" | "FULL_DAY" | "WEEKLY" | "MONTHLY";

export interface Car {
  id: string;
  operatorId: string;
  name: string;
  brand?: string;
  model?: string;
  category?: string;
  seats?: number;
  dailyRate?: number;
  hourlyRate?: number;
  coverImageUrl?: string;
  status?: string;
}

export interface CarFareQuote {
  currency: string;
  rentalType: RentalType;
  total: number;
  depositAmount?: number;
  fareSubtotal?: number;
}

export interface CarFareQuotePayload {
  carId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  airportPickup?: boolean;
  airportReturn?: boolean;
  includeInsurance?: boolean;
  couponCode?: string;
}

export interface CarBookingPayload {
  carId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  pickupLocation?: string;
  dropoffLocation?: string;
  airportPickup?: boolean;
  airportReturn?: boolean;
  includeInsurance?: boolean;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  couponCode?: string;
  /** Stable key for one booking attempt; reused on network retries. */
  idempotencyKey?: string;
}

export async function getCarDetail(id: string) {
  const { data } = await bookingClient.get<ApiResponse<Car>>(`/api/v1/cars/${id}`);
  return data;
}

export async function quoteCarFare(payload: CarFareQuotePayload) {
  const { data } = await bookingClient.post<ApiResponse<CarFareQuote>>("/api/v1/cars/quote", payload);
  return data;
}

export async function createCarBooking(payload: CarBookingPayload) {
  const { data } = await bookingClient.post<
    ApiResponse<{ id: string; status?: string; checkout?: PaymentCheckoutDetails }>
  >("/api/v1/car-bookings", payload);
  return data;
}
