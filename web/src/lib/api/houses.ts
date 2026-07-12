import type { ApiResponse } from "@/lib/types";
import { bookingApi } from "@/lib/api/bookings";
import type {
  AmenityCatalogItem,
  HotelBookingStatus,
  HotelPage,
  PriceBreakdown,
  PropertyImage,
  PropertyReview,
  PropertyStatus,
} from "@/lib/api/hotels";

export type { HotelPage, PropertyImage, PropertyReview, PriceBreakdown, PropertyStatus, AmenityCatalogItem, HotelBookingStatus };

export type HouseType =
  | "ENTIRE_HOUSE"
  | "APARTMENT"
  | "VILLA"
  | "COTTAGE"
  | "FARM_STAY"
  | "CABIN"
  | "STUDIO"
  | "BUNGALOW"
  | "ENTIRE_HOME"
  | "PRIVATE_ROOM";

export const HOUSE_TYPES: { value: HouseType; label: string }[] = [
  { value: "ENTIRE_HOUSE", label: "Entire House" },
  { value: "APARTMENT", label: "Apartment" },
  { value: "VILLA", label: "Villa" },
  { value: "COTTAGE", label: "Cottage" },
  { value: "FARM_STAY", label: "Farm Stay" },
  { value: "CABIN", label: "Cabin" },
  { value: "STUDIO", label: "Studio" },
  { value: "BUNGALOW", label: "Bungalow" },
];

export function houseTypeLabel(type?: HouseType): string {
  const found = HOUSE_TYPES.find((t) => t.value === type);
  if (found) return found.label;
  if (!type) return "Property";
  return type
    .toLowerCase()
    .split("_")
    .map((p) => p.charAt(0).toUpperCase() + p.slice(1))
    .join(" ");
}

export interface House {
  id: string;
  partnerId: string;
  name: string;
  description?: string;
  houseType: HouseType;
  bedrooms: number;
  bathrooms: number;
  beds: number;
  maxGuests: number;
  baseGuests: number;
  kitchen: boolean;
  parking: boolean;
  wifi: boolean;
  airConditioning: boolean;
  petFriendly: boolean;
  houseRules?: string;
  amenities: string[];
  addressLine1?: string;
  city: string;
  state?: string;
  country: string;
  pincode?: string;
  latitude?: number;
  longitude?: number;
  mapsLink?: string;
  contactNumber?: string;
  contactEmail?: string;
  checkInTime?: string;
  checkOutTime?: string;
  cancellationPolicy?: string;
  basePrice: number;
  weekendPrice?: number;
  cleaningFee?: number;
  securityDeposit?: number;
  extraGuestFee?: number;
  discountPercent?: number;
  currency: string;
  minStayNights: number;
  maxStayNights?: number;
  instantBook: boolean;
  coverImageUrl?: string;
  status: PropertyStatus;
  featured: boolean;
  moderationNote?: string;
  averageRating?: number;
  reviewCount: number;
  images: PropertyImage[];
  createdAt?: string;
  updatedAt?: string;
}

export interface HouseSummary {
  id: string;
  name: string;
  city: string;
  country: string;
  houseType: HouseType;
  thumbnailUrl?: string;
  amenities: string[];
  bedrooms: number;
  bathrooms: number;
  beds: number;
  maxGuests: number;
  startingPrice?: number;
  currency?: string;
  averageRating?: number;
  reviewCount: number;
  featured: boolean;
  instantBook: boolean;
  status: PropertyStatus;
  distanceKm?: number;
  createdAt?: string;
}

export interface HouseDetail {
  house: House;
  images: PropertyImage[];
  amenities: AmenityCatalogItem[];
  averageRating?: number;
  reviewCount: number;
  recentReviews: PropertyReview[];
}

export interface HouseBooking {
  id: string;
  userId: string;
  houseId: string;
  houseName?: string;
  status: HotelBookingStatus;
  checkIn: string;
  checkOut: string;
  nights: number;
  guestCount: number;
  guestName?: string;
  guestEmail?: string;
  notes?: string;
  currency: string;
  pricing: PriceBreakdown;
  confirmedAt?: string;
  cancelledAt?: string;
  cancellationReason?: string;
  checkedInAt?: string;
  checkedOutAt?: string;
  holdExpiresAt?: string;
  createdAt?: string;
  refundId?: string;
  refundStatus?: string;
  refundAmount?: number | string;
  refundPolicyNote?: string;
}

export interface HouseCalendarDay {
  date: string;
  available: boolean;
  booked: boolean;
  blocked: boolean;
  cleaningDay: boolean;
  maintenance: boolean;
  past: boolean;
  price: number;
  rateType: string;
}

export interface HouseCalendar {
  houseId: string;
  houseName: string;
  from: string;
  to: string;
  days: HouseCalendarDay[];
}

export interface HouseDashboard {
  totalProperties: number;
  liveProperties: number;
  occupancyPercent: number;
  bookedNightsNext30: number;
  availableNightsNext30: number;
  revenue: number;
  cancellationRate: number;
  totalBookings: number;
  todayCheckIns: number;
  todayCheckOuts: number;
  upcomingStaysCount: number;
  upcomingStays: HouseBooking[];
  cleaningSchedule: {
    bookingId: string;
    houseId: string;
    houseName: string;
    date: string;
    guestName?: string;
  }[];
  recentReviews: PropertyReview[];
  revenueSeries: { label: string; revenue: number; bookings: number }[];
}

export interface HouseUpsertPayload {
  name: string;
  description?: string;
  houseType: HouseType;
  bedrooms: number;
  bathrooms: number;
  beds: number;
  maxGuests: number;
  baseGuests: number;
  kitchen?: boolean;
  parking?: boolean;
  wifi?: boolean;
  airConditioning?: boolean;
  petFriendly?: boolean;
  houseRules?: string;
  amenities?: string[];
  addressLine1?: string;
  city: string;
  state?: string;
  country?: string;
  pincode?: string;
  latitude?: number;
  longitude?: number;
  mapsLink?: string;
  contactNumber?: string;
  contactEmail?: string;
  checkInTime?: string;
  checkOutTime?: string;
  cancellationPolicy?: string;
  basePrice: number;
  weekendPrice?: number;
  cleaningFee?: number;
  securityDeposit?: number;
  extraGuestFee?: number;
  discountPercent?: number;
  currency?: string;
  minStayNights: number;
  maxStayNights?: number;
  instantBook?: boolean;
  coverImageUrl?: string;
}

// ── Public / guest ──────────────────────────────────────────────────────────

export async function listHouseAmenities() {
  const { data } = await bookingApi.get<ApiResponse<AmenityCatalogItem[]>>("/api/v1/houses/amenities");
  return data;
}

export interface HouseSearchParams {
  city?: string;
  country?: string;
  checkIn?: string;
  checkOut?: string;
  guests?: number;
  minBedrooms?: number;
  minBathrooms?: number;
  minPrice?: number;
  maxPrice?: number;
  minRating?: number;
  propertyType?: HouseType;
  instantBook?: boolean;
  amenities?: string;
  sort?: string;
  lat?: number;
  lng?: number;
  page?: number;
  size?: number;
}

export async function searchHouses(params: HouseSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HouseSummary>>>("/api/v1/houses/search", { params });
  return data;
}

export async function getHouseDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<HouseDetail>>(`/api/v1/houses/${id}`);
  return data;
}

export async function quoteHouse(payload: {
  houseId: string;
  checkIn: string;
  checkOut: string;
  guests?: number;
  couponCode?: string;
}) {
  const { data } = await bookingApi.post<ApiResponse<PriceBreakdown>>("/api/v1/houses/quote", payload);
  return data;
}

export async function listHouseReviews(id: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/houses/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}

// ── Guest bookings ──────────────────────────────────────────────────────────

export async function createHouseBooking(payload: {
  houseId: string;
  checkIn: string;
  checkOut: string;
  guests?: number;
  couponCode?: string;
  guestName?: string;
  guestEmail?: string;
  notes?: string;
  idempotencyKey?: string;
}) {
  const { data } = await bookingApi.post<ApiResponse<HouseBooking>>("/api/v1/house-bookings", payload);
  return data;
}

export async function myHouseBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HouseBooking>>>("/api/v1/house-bookings", {
    params: { page, size },
  });
  return data;
}

export async function getMyHouseBooking(id: string) {
  const { data } = await bookingApi.get<ApiResponse<HouseBooking>>(`/api/v1/house-bookings/${id}`);
  return data;
}

export async function cancelMyHouseBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<HouseBooking>>(`/api/v1/house-bookings/${id}/cancel`, { reason });
  return data;
}

export async function reviewHouse(
  houseId: string,
  payload: {
    rating: number;
    comment?: string;
    cleanliness?: number;
    location?: number;
    staff?: number;
    facilities?: number;
    value?: number;
    photos?: string[];
  }
) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(`/api/v1/houses/${houseId}/reviews`, payload);
  return data;
}

// ── Partner: houses ───────────────────────────────────────────────────────────

export async function listMyHouses() {
  const { data } = await bookingApi.get<ApiResponse<House[]>>("/api/v1/partner/houses");
  return data;
}

export async function getMyHouse(id: string) {
  const { data } = await bookingApi.get<ApiResponse<House>>(`/api/v1/partner/houses/${id}`);
  return data;
}

export async function createHouse(payload: HouseUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<House>>("/api/v1/partner/houses", payload);
  return data;
}

export async function updateHouse(id: string, payload: HouseUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<House>>(`/api/v1/partner/houses/${id}`, payload);
  return data;
}

export async function deleteHouse(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/houses/${id}`);
  return data;
}

export async function setHouseStatus(id: string, status: PropertyStatus) {
  const { data } = await bookingApi.patch<ApiResponse<House>>(`/api/v1/partner/houses/${id}/status`, { status });
  return data;
}

export async function houseDashboard() {
  const { data } = await bookingApi.get<ApiResponse<HouseDashboard>>("/api/v1/partner/houses/dashboard");
  return data;
}

// ── Partner: availability ─────────────────────────────────────────────────────

export async function getHouseAvailability(houseId: string, from?: string, to?: string) {
  const { data } = await bookingApi.get<ApiResponse<HouseCalendar>>(`/api/v1/partner/houses/${houseId}/availability`, {
    params: { from, to },
  });
  return data;
}

export async function blockHouseDates(
  houseId: string,
  payload: { from: string; to: string; reason?: string; cleaning?: boolean; maintenance?: boolean }
) {
  const { data } = await bookingApi.post<ApiResponse<HouseCalendar>>(
    `/api/v1/partner/houses/${houseId}/availability/block`,
    payload
  );
  return data;
}

export async function reopenHouseDates(houseId: string, payload: { from: string; to: string }) {
  const { data } = await bookingApi.post<ApiResponse<HouseCalendar>>(
    `/api/v1/partner/houses/${houseId}/availability/reopen`,
    payload
  );
  return data;
}

// ── Partner: images ─────────────────────────────────────────────────────────

export async function listHouseImages(houseId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/houses/${houseId}/images`);
  return data;
}

export async function uploadHouseImage(houseId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(`/api/v1/partner/houses/${houseId}/images`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function deleteHouseImage(houseId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/houses/${houseId}/images/${imageId}`);
  return data;
}

export async function setHouseThumbnail(houseId: string, imageId: string) {
  const { data } = await bookingApi.put<ApiResponse<PropertyImage[]>>(
    `/api/v1/partner/houses/${houseId}/images/${imageId}/thumbnail`,
    {}
  );
  return data;
}

// ── Partner: bookings & reviews ───────────────────────────────────────────────

export async function partnerHouseBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HouseBooking>>>("/api/v1/partner/house-bookings", {
    params: { page, size },
  });
  return data;
}

export async function confirmHouseBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HouseBooking>>(`/api/v1/partner/house-bookings/${id}/confirm`, {});
  return data;
}

export async function cancelPartnerHouseBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<HouseBooking>>(`/api/v1/partner/house-bookings/${id}/cancel`, {
    reason,
  });
  return data;
}

export async function checkInHouseBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HouseBooking>>(`/api/v1/partner/house-bookings/${id}/check-in`, {});
  return data;
}

export async function checkOutHouseBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HouseBooking>>(`/api/v1/partner/house-bookings/${id}/check-out`, {});
  return data;
}

export async function listPartnerHouseReviews(houseId: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(
    `/api/v1/partner/houses/${houseId}/reviews`,
    { params: { page, size } }
  );
  return data;
}

export async function replyToHouseReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/partner/house-reviews/${reviewId}/reply`,
    { reply }
  );
  return data;
}

// ── Admin: house moderation ───────────────────────────────────────────────────

export async function adminListHouses(status: PropertyStatus | undefined, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<House>>>("/api/v1/admin/houses", {
    params: { status, page, size },
  });
  return data;
}

export async function adminGetHouse(id: string) {
  const { data } = await bookingApi.get<ApiResponse<House>>(`/api/v1/admin/houses/${id}`);
  return data;
}

export async function adminApproveHouse(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<House>>(`/api/v1/admin/houses/${id}/approve`, { note });
  return data;
}

export async function adminRejectHouse(id: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<House>>(`/api/v1/admin/houses/${id}/reject`, { note });
  return data;
}

export async function adminSuspendHouse(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<House>>(`/api/v1/admin/houses/${id}/suspend`, { note });
  return data;
}

export async function adminRestoreHouse(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<House>>(`/api/v1/admin/houses/${id}/restore`, { note });
  return data;
}

export async function adminHouseBookings(id: string, page = 0, size = 50) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HouseBooking>>>(`/api/v1/admin/houses/${id}/bookings`, {
    params: { page, size },
  });
  return data;
}

export async function adminHouseReviews(id: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/admin/houses/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}
