import { bookingClient } from "./booking-client";
import type { ApiResponse, PageResult } from "./types";

export interface ListingSummary {
  id: string;
  /** Optional — bus trips use operatorName; some fleets omit city. */
  name?: string;
  city?: string;
  baseCity?: string;
  operatorName?: string;
  origin?: string;
  destination?: string;
  thumbnailUrl?: string;
  startingPrice?: number;
  baseFare?: number;
  seaterFare?: number;
  sleeperFare?: number;
  currency?: string;
  averageRating?: number;
  reviewCount?: number;
  featured?: boolean;
}

export type VerticalPath = "hostels" | "houses" | "taxis" | "buses" | "bikes" | "cars";

/** Shared refund fields returned on vertical booking cancel/list responses. */
export interface VerticalBooking {
  id: string;
  status: string;
  listingName?: string;
  hotelName?: string;
  houseName?: string;
  name?: string;
  checkIn?: string;
  checkOut?: string;
  startDate?: string;
  endDate?: string;
  pickupAt?: string;
  returnAt?: string;
  currency?: string;
  totalAmount?: number;
  amount?: number;
  refundId?: string;
  refundStatus?: string;
  refundAmount?: number | string;
  refundPolicyNote?: string;
  [key: string]: unknown;
}

/** Maps browse path → booking resource stem used by booking-service. */
const BOOKING_STEM: Record<VerticalPath, string> = {
  hostels: "hostel",
  houses: "house",
  taxis: "taxi",
  buses: "bus",
  bikes: "bike",
  cars: "car",
};

/** Stay + taxi list endpoints omit `/mine`; bus/bike/car include it. */
const LIST_USES_MINE: Record<VerticalPath, boolean> = {
  hostels: false,
  houses: false,
  taxis: false,
  buses: true,
  bikes: true,
  cars: true,
};

/** Verticals that can be booked from the simplified mobile detail CTA. */
export const MOBILE_QUICK_BOOKABLE: ReadonlySet<VerticalPath | "hotels"> = new Set([
  "hotels",
  "houses",
]);

export function bookingStem(vertical: VerticalPath): string {
  return BOOKING_STEM[vertical];
}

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
  const path =
    vertical === "buses"
      ? `/api/v1/buses/trips/${id}`
      : `/api/v1/${vertical}/${id}`;
  const { data } = await bookingClient.get<ApiResponse<Record<string, unknown>>>(path);
  return data;
}

export async function listMyBookings(vertical: VerticalPath, page = 0, size = 20) {
  const stem = bookingStem(vertical);
  const base = `/api/v1/${stem}-bookings`;
  const path = LIST_USES_MINE[vertical]
    ? `${base}/mine?page=${page}&size=${size}`
    : `${base}?page=${page}&size=${size}`;
  const { data } = await bookingClient.get<ApiResponse<PageResult<VerticalBooking>>>(path);
  return data;
}

export async function createHouseBooking(payload: {
  houseId: string;
  checkIn: string;
  checkOut: string;
  guests: number;
  guestName?: string;
  guestEmail?: string;
  couponCode?: string;
  notes?: string;
  idempotencyKey?: string;
}) {
  const { data } = await bookingClient.post<
    ApiResponse<{ id: string; status?: string; checkout?: import("../checkout").PaymentCheckoutDetails }>
  >("/api/v1/house-bookings", payload);
  return data;
}

export async function cancelVerticalBooking(
  vertical: VerticalPath,
  bookingId: string,
  reason?: string
) {
  const stem = bookingStem(vertical);
  const path = `/api/v1/${stem}-bookings/${bookingId}/cancel`;
  // Bus/bike/car use query param; stay/taxi use JSON body — send both safely.
  const { data } = await bookingClient.post<ApiResponse<VerticalBooking>>(
    path,
    { reason },
    { params: reason ? { reason } : undefined }
  );
  return data;
}

/**
 * @deprecated Do not use for create — payloads differ per vertical.
 * Kept only so accidental callers fail loudly at type-check time via VerticalDetailScreen.
 */
export async function createVerticalBooking(
  _vertical: string,
  _payload: Record<string, unknown>
): Promise<never> {
  throw new Error(
    "Generic vertical booking is disabled. Use a per-vertical API with a contract-matching payload."
  );
}
