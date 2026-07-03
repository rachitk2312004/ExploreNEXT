import type { ApiResponse } from "@/lib/types";
import { bookingApi } from "@/lib/api/bookings";

export interface HotelPage<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export type PropertyStatus = "DRAFT" | "PENDING" | "APPROVED" | "REJECTED" | "SUSPENDED";
export type HotelBookingStatus =
  | "PENDING"
  | "CONFIRMED"
  | "CHECKED_IN"
  | "CHECKED_OUT"
  | "CANCELLED"
  | "REFUNDED"
  | "EXPIRED";

export interface PropertyImage {
  id: string;
  url: string;
  sortOrder: number;
  thumbnail: boolean;
}

export interface HotelRoom {
  id: string;
  hotelId: string;
  name: string;
  category?: string;
  description?: string;
  adults: number;
  children: number;
  maxGuests: number;
  beds: number;
  bathrooms: number;
  areaSqft?: number;
  smokingAllowed: boolean;
  currency: string;
  basePrice: number;
  weekendPrice?: number;
  seasonalPrice?: number;
  extraBedPrice?: number;
  extraGuestPrice?: number;
  securityDeposit?: number;
  discountPercent: number;
  quantity: number;
  availableQuantity: number;
  minStayNights: number;
  maxStayNights?: number;
  amenities: string[];
  visible: boolean;
  active: boolean;
  images: PropertyImage[];
}

export interface Hotel {
  id: string;
  partnerId: string;
  name: string;
  description?: string;
  starRating?: number;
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
  website?: string;
  gstNumber?: string;
  panNumber?: string;
  checkInTime?: string;
  checkOutTime?: string;
  cancellationPolicy?: string;
  propertyRules?: string;
  amenities: string[];
  languages: string[];
  logoUrl?: string;
  coverImageUrl?: string;
  status: PropertyStatus;
  featured: boolean;
  moderationNote?: string;
  roomCount: number;
  averageRating?: number;
  reviewCount: number;
  images: PropertyImage[];
  rooms: HotelRoom[];
  createdAt?: string;
  updatedAt?: string;
}

export interface HotelSummary {
  id: string;
  name: string;
  city: string;
  country: string;
  starRating?: number;
  thumbnailUrl?: string;
  amenities: string[];
  startingPrice?: number;
  currency?: string;
  averageRating?: number;
  reviewCount: number;
  featured: boolean;
  status: PropertyStatus;
  distanceKm?: number;
}

export interface NightlyRate {
  date: string;
  rate: number;
  rateType: string;
}

export interface PriceBreakdown {
  currency: string;
  nights: number;
  rooms: number;
  guests: number;
  extraBeds: number;
  nightlyRates: NightlyRate[];
  roomSubtotal: number;
  discountAmount: number;
  couponCode?: string;
  couponAmount: number;
  extraGuestAmount: number;
  extraBedAmount: number;
  cleaningFee: number;
  serviceFee: number;
  platformFee: number;
  taxAmount: number;
  taxPercent: number;
  securityDeposit: number;
  total: number;
  totalPayableWithDeposit: number;
}

export interface AvailabilityDay {
  date: string;
  totalUnits: number;
  bookedUnits: number;
  availableUnits: number;
  blocked: boolean;
  maintenance: boolean;
  past: boolean;
  price: number;
  rateType: string;
}

export interface RoomAvailability {
  roomId: string;
  roomName: string;
  totalQuantity: number;
  from: string;
  to: string;
  days: AvailabilityDay[];
}

export interface HotelBooking {
  id: string;
  userId: string;
  hotelId: string;
  hotelName?: string;
  roomId: string;
  roomName?: string;
  status: HotelBookingStatus;
  checkIn: string;
  checkOut: string;
  nights: number;
  roomsCount: number;
  guestCount: number;
  extraBeds: number;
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
}

export interface PropertyReview {
  id: string;
  userId: string;
  guestName?: string;
  rating: number;
  comment?: string;
  partnerReply?: string;
  createdAt?: string;
}

export interface HotelDetail {
  hotel: Hotel;
  rooms: HotelRoom[];
  images: PropertyImage[];
  amenities: { key: string; label: string; category?: string; icon?: string }[];
  averageRating?: number;
  reviewCount: number;
  recentReviews: PropertyReview[];
}

export interface HotelDashboard {
  totalRooms: number;
  availableRooms: number;
  occupiedRooms: number;
  occupancyPercent: number;
  todayCheckIns: number;
  todayCheckOuts: number;
  revenue: number;
  adr: number;
  revPar: number;
  cancellationRate: number;
  totalBookings: number;
  upcomingBookingsCount: number;
  upcomingBookings: HotelBooking[];
  recentReviews: PropertyReview[];
  revenueSeries: { label: string; revenue: number; bookings: number }[];
}

export interface AmenityCatalogItem {
  key: string;
  label: string;
  category?: string;
  icon?: string;
}

export interface HotelUpsertPayload {
  name: string;
  description?: string;
  starRating?: number;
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
  website?: string;
  gstNumber?: string;
  panNumber?: string;
  checkInTime?: string;
  checkOutTime?: string;
  cancellationPolicy?: string;
  propertyRules?: string;
  amenities?: string[];
  languages?: string[];
  logoUrl?: string;
  coverImageUrl?: string;
}

export interface RoomUpsertPayload {
  name: string;
  category?: string;
  description?: string;
  adults: number;
  children: number;
  maxGuests: number;
  beds: number;
  bathrooms: number;
  areaSqft?: number;
  smokingAllowed: boolean;
  currency?: string;
  basePrice: number;
  weekendPrice?: number;
  seasonalPrice?: number;
  extraBedPrice?: number;
  extraGuestPrice?: number;
  securityDeposit?: number;
  discountPercent?: number;
  quantity: number;
  minStayNights: number;
  maxStayNights?: number;
  amenities?: string[];
  visible?: boolean;
}

// ── Public / guest ──────────────────────────────────────────────────────────

export async function listAmenities() {
  const { data } = await bookingApi.get<ApiResponse<AmenityCatalogItem[]>>("/api/v1/hotels/amenities");
  return data;
}

export interface HotelSearchParams {
  city?: string;
  country?: string;
  checkIn?: string;
  checkOut?: string;
  guests?: number;
  rooms?: number;
  minPrice?: number;
  maxPrice?: number;
  minStar?: number;
  amenities?: string;
  sort?: string;
  page?: number;
  size?: number;
}

export async function searchHotels(params: HotelSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HotelSummary>>>("/api/v1/hotels/search", {
    params,
  });
  return data;
}

export async function getHotelDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<HotelDetail>>(`/api/v1/hotels/${id}`);
  return data;
}

export async function quoteRoom(payload: {
  roomId: string;
  checkIn: string;
  checkOut: string;
  rooms: number;
  guests: number;
  extraBeds?: number;
  couponCode?: string;
}) {
  const { data } = await bookingApi.post<ApiResponse<PriceBreakdown>>("/api/v1/hotels/quote", payload);
  return data;
}

export async function listHotelReviews(id: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/hotels/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}

// ── Guest bookings ──────────────────────────────────────────────────────────

export async function createHotelBooking(payload: {
  roomId: string;
  checkIn: string;
  checkOut: string;
  rooms: number;
  guests: number;
  extraBeds?: number;
  couponCode?: string;
  guestName?: string;
  guestEmail?: string;
  notes?: string;
}) {
  const { data } = await bookingApi.post<ApiResponse<HotelBooking>>("/api/v1/hotel-bookings", payload);
  return data;
}

export async function myHotelBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HotelBooking>>>("/api/v1/hotel-bookings", {
    params: { page, size },
  });
  return data;
}

export async function cancelMyHotelBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelBooking>>(`/api/v1/hotel-bookings/${id}/cancel`, {
    reason,
  });
  return data;
}

export async function reviewHotel(hotelId: string, payload: { rating: number; comment?: string }) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(`/api/v1/hotels/${hotelId}/reviews`, payload);
  return data;
}

// ── Partner: hotels ─────────────────────────────────────────────────────────

export async function listMyHotels() {
  const { data } = await bookingApi.get<ApiResponse<Hotel[]>>("/api/v1/partner/hotels");
  return data;
}

export async function getMyHotel(id: string) {
  const { data } = await bookingApi.get<ApiResponse<Hotel>>(`/api/v1/partner/hotels/${id}`);
  return data;
}

export async function createHotel(payload: HotelUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<Hotel>>("/api/v1/partner/hotels", payload);
  return data;
}

export async function updateHotel(id: string, payload: HotelUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<Hotel>>(`/api/v1/partner/hotels/${id}`, payload);
  return data;
}

export async function deleteHotel(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/hotels/${id}`);
  return data;
}

export async function setHotelStatus(id: string, status: PropertyStatus) {
  const { data } = await bookingApi.patch<ApiResponse<Hotel>>(`/api/v1/partner/hotels/${id}/status`, { status });
  return data;
}

export async function hotelDashboard() {
  const { data } = await bookingApi.get<ApiResponse<HotelDashboard>>("/api/v1/partner/hotels/dashboard");
  return data;
}

// ── Partner: rooms ──────────────────────────────────────────────────────────

export async function listRooms(hotelId: string) {
  const { data } = await bookingApi.get<ApiResponse<HotelRoom[]>>(`/api/v1/partner/hotels/${hotelId}/rooms`);
  return data;
}

export async function createRoom(hotelId: string, payload: RoomUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<HotelRoom>>(`/api/v1/partner/hotels/${hotelId}/rooms`, payload);
  return data;
}

export async function updateRoom(roomId: string, payload: RoomUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<HotelRoom>>(`/api/v1/partner/rooms/${roomId}`, payload);
  return data;
}

export async function deleteRoom(roomId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/rooms/${roomId}`);
  return data;
}

export async function duplicateRoom(roomId: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelRoom>>(`/api/v1/partner/rooms/${roomId}/duplicate`, {});
  return data;
}

export async function archiveRoom(roomId: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelRoom>>(`/api/v1/partner/rooms/${roomId}/archive`, {});
  return data;
}

export async function restoreRoom(roomId: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelRoom>>(`/api/v1/partner/rooms/${roomId}/restore`, {});
  return data;
}

export async function setRoomVisibility(roomId: string, visible: boolean) {
  const { data } = await bookingApi.patch<ApiResponse<HotelRoom>>(
    `/api/v1/partner/rooms/${roomId}/visibility`,
    {},
    { params: { visible } }
  );
  return data;
}

// ── Partner: images ─────────────────────────────────────────────────────────

export async function listHotelImages(hotelId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/hotels/${hotelId}/images`);
  return data;
}

export async function uploadHotelImage(hotelId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/hotels/${hotelId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteHotelImage(hotelId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/hotels/${hotelId}/images/${imageId}`
  );
  return data;
}

export async function setHotelThumbnail(hotelId: string, imageId: string) {
  const { data } = await bookingApi.put<ApiResponse<PropertyImage[]>>(
    `/api/v1/partner/hotels/${hotelId}/images/${imageId}/thumbnail`,
    {}
  );
  return data;
}

export async function listRoomImages(roomId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/rooms/${roomId}/images`);
  return data;
}

export async function uploadRoomImage(roomId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/rooms/${roomId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteRoomImage(roomId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/rooms/${roomId}/images/${imageId}`);
  return data;
}

// ── Partner: availability ───────────────────────────────────────────────────

export async function getRoomAvailability(roomId: string, from?: string, to?: string) {
  const { data } = await bookingApi.get<ApiResponse<RoomAvailability>>(
    `/api/v1/partner/rooms/${roomId}/availability`,
    { params: { from, to } }
  );
  return data;
}

export async function blockRoomDates(
  roomId: string,
  payload: { from: string; to: string; reason?: string; maintenance?: boolean }
) {
  const { data } = await bookingApi.post<ApiResponse<RoomAvailability>>(
    `/api/v1/partner/rooms/${roomId}/availability/block`,
    payload
  );
  return data;
}

export async function reopenRoomDates(roomId: string, payload: { from: string; to: string }) {
  const { data } = await bookingApi.post<ApiResponse<RoomAvailability>>(
    `/api/v1/partner/rooms/${roomId}/availability/reopen`,
    payload
  );
  return data;
}

// ── Partner: bookings ───────────────────────────────────────────────────────

export async function partnerHotelBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HotelBooking>>>("/api/v1/partner/hotel-bookings", {
    params: { page, size },
  });
  return data;
}

export async function confirmHotelBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelBooking>>(
    `/api/v1/partner/hotel-bookings/${id}/confirm`,
    {}
  );
  return data;
}

export async function cancelPartnerHotelBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelBooking>>(
    `/api/v1/partner/hotel-bookings/${id}/cancel`,
    { reason }
  );
  return data;
}

export async function checkInHotelBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelBooking>>(
    `/api/v1/partner/hotel-bookings/${id}/check-in`,
    {}
  );
  return data;
}

export async function checkOutHotelBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HotelBooking>>(
    `/api/v1/partner/hotel-bookings/${id}/check-out`,
    {}
  );
  return data;
}

export async function replyToReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/partner/hotel-reviews/${reviewId}/reply`,
    { reply }
  );
  return data;
}

// ── Admin: hotel moderation ─────────────────────────────────────────────────

export async function adminListHotels(status: PropertyStatus | undefined, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<Hotel>>>("/api/v1/admin/hotels", {
    params: { status, page, size },
  });
  return data;
}

export async function adminGetHotel(id: string) {
  const { data } = await bookingApi.get<ApiResponse<Hotel>>(`/api/v1/admin/hotels/${id}`);
  return data;
}

export async function adminApproveHotel(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<Hotel>>(`/api/v1/admin/hotels/${id}/approve`, { note });
  return data;
}

export async function adminRejectHotel(id: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<Hotel>>(`/api/v1/admin/hotels/${id}/reject`, { note });
  return data;
}

export async function adminSuspendHotel(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<Hotel>>(`/api/v1/admin/hotels/${id}/suspend`, { note });
  return data;
}

export async function adminRestoreHotel(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<Hotel>>(`/api/v1/admin/hotels/${id}/restore`, { note });
  return data;
}

export async function adminHotelBookings(id: string, page = 0, size = 50) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HotelBooking>>>(`/api/v1/admin/hotels/${id}/bookings`, {
    params: { page, size },
  });
  return data;
}

export async function adminHotelReviews(id: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/admin/hotels/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}

// ── Notifications ───────────────────────────────────────────────────────────

export type NotificationType =
  | "BOOKING_CONFIRMED"
  | "BOOKING_CANCELLED"
  | "NEW_BOOKING"
  | "REVIEW_RECEIVED"
  | "LOW_INVENTORY"
  | "HOTEL_APPROVED"
  | "HOTEL_REJECTED"
  | string;

export interface AppNotification {
  id: string;
  notificationType: NotificationType;
  title: string;
  body: string;
  referenceId?: string;
  read: boolean;
  createdAt?: string;
}

export async function listNotifications(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<AppNotification>>>("/api/v1/notifications", {
    params: { page, size },
  });
  return data;
}

export async function notificationsUnreadCount() {
  const { data } = await bookingApi.get<ApiResponse<{ count: number }>>("/api/v1/notifications/unread-count");
  return data;
}

export async function markNotificationRead(id: string) {
  const { data } = await bookingApi.post<ApiResponse<null>>(`/api/v1/notifications/${id}/read`, {});
  return data;
}
