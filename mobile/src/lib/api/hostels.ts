import { bookingClient } from "./booking-client";
import type { ApiResponse } from "./types";
import type { PaymentCheckoutDetails } from "../checkout";

export type GenderPolicy = "MALE" | "FEMALE" | "MIXED";
export type HostelBookingType = "BED" | "PRIVATE_ROOM";

export interface HostelDorm {
  id: string;
  name: string;
  genderPolicy: GenderPolicy;
  capacity: number;
  pricePerBed: number;
  currency: string;
  active: boolean;
  visible: boolean;
  bedCount: number;
}

export interface HostelPrivateRoom {
  id: string;
  name: string;
  maxGuests: number;
  basePrice: number;
  currency: string;
  availableQuantity: number;
  active: boolean;
  visible: boolean;
}

export interface Hostel {
  id: string;
  name: string;
  city: string;
  description?: string;
  genderPolicy: GenderPolicy;
  coverImageUrl?: string;
  latitude?: number;
  longitude?: number;
}

export interface HostelDetail {
  hostel: Hostel;
  dorms: HostelDorm[];
  privateRooms: HostelPrivateRoom[];
}

export interface PriceBreakdown {
  currency?: string;
  total?: number;
  subtotal?: number;
  nights?: number;
}

export interface HostelBookingRequest {
  bookingType: HostelBookingType;
  dormId?: string;
  privateRoomId?: string;
  checkIn: string;
  checkOut: string;
  beds?: number;
  rooms?: number;
  guests?: number;
  guestGender?: GenderPolicy;
  couponCode?: string;
  guestName?: string;
  guestEmail?: string;
  notes?: string;
  idempotencyKey?: string;
}

export async function getHostelDetail(id: string) {
  const { data } = await bookingClient.get<ApiResponse<HostelDetail>>(`/api/v1/hostels/${id}`);
  return data;
}

export async function quoteHostel(payload: {
  bookingType: HostelBookingType;
  dormId?: string;
  privateRoomId?: string;
  checkIn: string;
  checkOut: string;
  beds?: number;
  rooms?: number;
  guests?: number;
  couponCode?: string;
}) {
  const { data } = await bookingClient.post<ApiResponse<PriceBreakdown>>("/api/v1/hostels/quote", payload);
  return data;
}

export async function createHostelBooking(payload: HostelBookingRequest) {
  const { data } = await bookingClient.post<
    ApiResponse<{ id: string; status?: string; checkout?: PaymentCheckoutDetails }>
  >("/api/v1/hostel-bookings", payload);
  return data;
}
