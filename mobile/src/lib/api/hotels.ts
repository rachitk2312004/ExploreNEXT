import { bookingClient } from "./booking-client";
import type { ApiResponse, PageResult } from "./types";

export interface HotelSummary {
  id: string;
  name: string;
  city: string;
  country?: string;
  starRating?: number;
  thumbnailUrl?: string;
  startingPrice?: number;
  currency?: string;
  averageRating?: number;
  reviewCount: number;
  featured: boolean;
}

export interface HotelDetail extends HotelSummary {
  description?: string;
  amenities: string[];
  images: { id: string; url: string }[];
  rooms: {
    id: string;
    name: string;
    maxGuests: number;
    basePrice: number;
    currency: string;
    availableQuantity: number;
    images: { url: string }[];
  }[];
}

export async function searchHotels(params: Record<string, string | number | undefined>) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<HotelSummary>>>("/api/v1/hotels/search", {
    params,
  });
  return data;
}

export async function getHotelDetail(id: string) {
  const { data } = await bookingClient.get<ApiResponse<HotelDetail>>(`/api/v1/hotels/${id}`);
  return data;
}

export async function quoteHotelRoom(payload: {
  roomId: string;
  checkIn: string;
  checkOut: string;
  rooms: number;
  guests: number;
  extraBeds?: number;
  couponCode?: string;
}) {
  const { data } = await bookingClient.post<ApiResponse<Record<string, unknown>>>("/api/v1/hotels/quote", payload);
  return data;
}

/** Matches HotelBookingRequest — no hotelId field. */
export async function createHotelBooking(payload: {
  roomId: string;
  checkIn: string;
  checkOut: string;
  rooms: number;
  guests: number;
  extraBeds?: number;
  guestName?: string;
  guestEmail?: string;
  couponCode?: string;
  notes?: string;
  idempotencyKey?: string;
}) {
  const { data } = await bookingClient.post<
    ApiResponse<{ id: string; status?: string; checkout?: import("../checkout").PaymentCheckoutDetails }>
  >("/api/v1/hotel-bookings", payload);
  return data;
}

export interface HotelBooking {
  id: string;
  status: string;
  hotelName?: string;
  listingName?: string;
  checkIn?: string;
  checkOut?: string;
  currency?: string;
  totalAmount?: number;
  amount?: number;
  refundId?: string;
  refundStatus?: string;
  refundAmount?: number | string;
  refundPolicyNote?: string;
}

/** Backend lists the current user's bookings on GET /hotel-bookings (no /mine). */
export async function listMyHotelBookings(page = 0, size = 20) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<HotelBooking>>>(
    "/api/v1/hotel-bookings",
    { params: { page, size } }
  );
  return data;
}

export async function cancelMyHotelBooking(id: string, reason?: string) {
  const { data } = await bookingClient.post<ApiResponse<HotelBooking>>(
    `/api/v1/hotel-bookings/${id}/cancel`,
    { reason }
  );
  return data;
}
