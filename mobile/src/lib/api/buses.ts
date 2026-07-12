import { bookingClient } from "./booking-client";
import type { ApiResponse, PageResult } from "./types";
import type { PaymentCheckoutDetails } from "../checkout";

export type SeatClass = "SEATER" | "SLEEPER" | "SEMI_SLEEPER" | "LUXURY";

export interface SeatDefinition {
  number: string;
  row: number;
  col: number;
  seatClass: SeatClass;
  window: boolean;
  ladies: boolean;
  reserved: boolean;
  booked?: boolean;
}

export interface BusTrip {
  id: string;
  operatorId: string;
  operatorName?: string;
  origin: string;
  destination: string;
  busName?: string;
  departureAt: string;
  arrivalAt: string;
  baseFare?: number;
  sleeperFare?: number;
  seaterFare?: number;
  totalSeats: number;
  availableSeats: number;
  status: string;
}

export interface BusTripDetail {
  trip: BusTrip;
  seats: SeatDefinition[];
  bookedSeatNumbers: string[];
}

/** Matches SeatSelectionRequest — no passengerAge/passengerGender on backend. */
export interface SeatSelectionPayload {
  seatNumber: string;
  seatClass?: SeatClass;
  passengerName?: string;
}

export interface BusFareQuotePayload {
  tripId: string;
  seats: SeatSelectionPayload[];
  couponCode?: string;
}

export interface BusFareQuote {
  currency: string;
  total: number;
  fareSubtotal?: number;
  seatLines?: { seatNumber: string; amount: number }[];
}

export interface BusBookingPayload {
  tripId: string;
  seats: SeatSelectionPayload[];
  boardingPoint?: string;
  droppingPoint?: string;
  couponCode?: string;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  /** Stable key for one booking attempt; reused on network retries. */
  idempotencyKey?: string;
}

export interface BusSearchParams {
  origin?: string;
  destination?: string;
  travelDate?: string;
  size?: number;
  page?: number;
}

export async function searchBusTrips(params: BusSearchParams) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<BusTrip>>>("/api/v1/buses/search", {
    params,
  });
  return data;
}

export async function getBusTripDetail(id: string) {
  const { data } = await bookingClient.get<ApiResponse<BusTripDetail>>(`/api/v1/buses/trips/${id}`);
  return data;
}

export async function quoteBusFare(payload: BusFareQuotePayload) {
  const { data } = await bookingClient.post<ApiResponse<BusFareQuote>>("/api/v1/buses/quote", payload);
  return data;
}

export async function createBusBooking(payload: BusBookingPayload) {
  const { data } = await bookingClient.post<
    ApiResponse<{ id: string; status?: string; checkout?: PaymentCheckoutDetails }>
  >("/api/v1/bus-bookings", payload);
  return data;
}
