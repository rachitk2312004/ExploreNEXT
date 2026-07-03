import { bookingClient } from "./booking-client";
import type { ApiResponse, PageResult } from "./types";

export interface ListingSummary {
  id: string;
  name: string;
  city: string;
  thumbnailUrl?: string;
  startingPrice?: number;
  currency?: string;
  averageRating?: number;
  reviewCount?: number;
  featured?: boolean;
}

export type VerticalPath = "hostels" | "houses" | "taxis" | "buses" | "bikes" | "cars";

export async function searchVertical(
  vertical: VerticalPath,
  params: Record<string, string | number | undefined>
) {
  const path =
    vertical === "buses"
      ? "/api/v1/buses/search"
      : vertical === "bikes"
        ? "/api/v1/bikes/search"
        : vertical === "cars"
          ? "/api/v1/cars/search"
          : `/api/v1/${vertical}/search`;
  const { data } = await bookingClient.get<ApiResponse<PageResult<ListingSummary>>>(path, { params });
  return data;
}

export async function getVerticalDetail(vertical: VerticalPath, id: string) {
  const { data } = await bookingClient.get<ApiResponse<Record<string, unknown>>>(`/api/v1/${vertical}/${id}`);
  return data;
}

export async function listMyBookings(vertical: string, page = 0, size = 20) {
  const path = `/api/v1/${vertical}-bookings/mine?page=${page}&size=${size}`;
  const { data } = await bookingClient.get<ApiResponse<PageResult<Record<string, unknown>>>>(path);
  return data;
}

export async function createVerticalBooking(vertical: string, payload: Record<string, unknown>) {
  const { data } = await bookingClient.post<ApiResponse<{ id: string }>>(
    `/api/v1/${vertical}-bookings`,
    payload
  );
  return data;
}
