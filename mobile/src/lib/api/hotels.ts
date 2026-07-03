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

export async function createHotelBooking(payload: {
  hotelId: string;
  roomId: string;
  checkIn: string;
  checkOut: string;
  rooms: number;
  guests: number;
  guestName?: string;
  guestEmail?: string;
  couponCode?: string;
}) {
  const { data } = await bookingClient.post<ApiResponse<{ id: string }>>("/api/v1/hotel-bookings", payload);
  return data;
}

export async function listMyHotelBookings(page = 0, size = 20) {
  const { data } = await bookingClient.get<ApiResponse<PageResult<unknown>>>(
    `/api/v1/hotel-bookings/mine?page=${page}&size=${size}`
  );
  return data;
}
