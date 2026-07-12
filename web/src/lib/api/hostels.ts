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
  RoomAvailability,
} from "@/lib/api/hotels";

export type { HotelPage, PropertyImage, PropertyReview, PriceBreakdown, PropertyStatus, RoomAvailability, AmenityCatalogItem };

export type GenderPolicy = "MALE" | "FEMALE" | "MIXED";
export type HostelBookingType = "BED" | "PRIVATE_ROOM";
export type HostelRoomType = "SINGLE" | "DOUBLE" | "FAMILY";
export type BedStatus = "AVAILABLE" | "OCCUPIED" | "RESERVED" | "MAINTENANCE";

export interface HostelBed {
  id: string;
  dormId: string;
  label: string;
  status: BedStatus;
  price?: number;
}

export interface HostelDorm {
  id: string;
  hostelId: string;
  name: string;
  description?: string;
  genderPolicy: GenderPolicy;
  capacity: number;
  pricePerBed: number;
  weekendPrice?: number;
  seasonalPrice?: number;
  discountPercent?: number;
  currency: string;
  minStayNights: number;
  maxStayNights?: number;
  amenities: string[];
  active: boolean;
  visible: boolean;
  bedCount: number;
  beds: HostelBed[];
}

export interface HostelPrivateRoom {
  id: string;
  hostelId: string;
  name: string;
  description?: string;
  roomType: HostelRoomType;
  maxGuests: number;
  basePrice: number;
  weekendPrice?: number;
  seasonalPrice?: number;
  discountPercent?: number;
  currency: string;
  minStayNights: number;
  maxStayNights?: number;
  amenities: string[];
  quantity: number;
  availableQuantity: number;
  active: boolean;
  visible: boolean;
  images: PropertyImage[];
}

export interface Hostel {
  id: string;
  partnerId: string;
  name: string;
  description?: string;
  genderPolicy: GenderPolicy;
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
  receptionHours?: string;
  checkInTime?: string;
  checkOutTime?: string;
  cancellationPolicy?: string;
  houseRules?: string;
  amenities: string[];
  coverImageUrl?: string;
  status: PropertyStatus;
  featured: boolean;
  moderationNote?: string;
  dormCount: number;
  privateRoomCount: number;
  bedCount: number;
  averageRating?: number;
  reviewCount: number;
  images: PropertyImage[];
  dorms: HostelDorm[];
  privateRooms: HostelPrivateRoom[];
  createdAt?: string;
  updatedAt?: string;
}

export interface HostelSummary {
  id: string;
  name: string;
  city: string;
  country: string;
  genderPolicy: GenderPolicy;
  thumbnailUrl?: string;
  amenities: string[];
  startingPrice?: number;
  currency?: string;
  averageRating?: number;
  reviewCount: number;
  featured: boolean;
  hasDorms: boolean;
  hasPrivateRooms: boolean;
  status: PropertyStatus;
  distanceKm?: number;
  createdAt?: string;
}

export interface HostelDetail {
  hostel: Hostel;
  dorms: HostelDorm[];
  privateRooms: HostelPrivateRoom[];
  images: PropertyImage[];
  amenities: AmenityCatalogItem[];
  averageRating?: number;
  reviewCount: number;
  recentReviews: PropertyReview[];
}

export interface HostelBooking {
  id: string;
  userId: string;
  hostelId: string;
  hostelName?: string;
  bookingType: HostelBookingType;
  dormId?: string;
  dormName?: string;
  privateRoomId?: string;
  privateRoomName?: string;
  bedIds: string[];
  bedsCount: number;
  roomsCount: number;
  guestGender?: GenderPolicy;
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

export interface BedCalendarDay {
  date: string;
  totalBeds: number;
  bookedBeds: number;
  maintenanceBeds: number;
  availableBeds: number;
  past: boolean;
  price: number;
  rateType: string;
}

export interface BedCalendar {
  dormId: string;
  dormName: string;
  totalBeds: number;
  from: string;
  to: string;
  beds: HostelBed[];
  days: BedCalendarDay[];
}

export interface HostelDashboard {
  totalBeds: number;
  availableBeds: number;
  occupiedBeds: number;
  occupancyPercent: number;
  totalPrivateRooms: number;
  todayCheckIns: number;
  todayCheckOuts: number;
  revenue: number;
  cancellationRate: number;
  totalBookings: number;
  upcomingBookingsCount: number;
  upcomingBookings: HostelBooking[];
  recentReviews: PropertyReview[];
  revenueSeries: { label: string; revenue: number; bookings: number }[];
}

export interface HostelUpsertPayload {
  name: string;
  description?: string;
  genderPolicy?: GenderPolicy;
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
  receptionHours?: string;
  checkInTime?: string;
  checkOutTime?: string;
  cancellationPolicy?: string;
  houseRules?: string;
  amenities?: string[];
  coverImageUrl?: string;
}

export interface DormUpsertPayload {
  name: string;
  description?: string;
  genderPolicy: GenderPolicy;
  capacity: number;
  pricePerBed: number;
  weekendPrice?: number;
  seasonalPrice?: number;
  discountPercent?: number;
  currency?: string;
  minStayNights?: number;
  maxStayNights?: number;
  amenities?: string[];
  autoGenerateBeds?: boolean;
  visible?: boolean;
}

export interface BedUpsertPayload {
  label: string;
  status?: BedStatus;
  price?: number;
}

export interface PrivateRoomUpsertPayload {
  name: string;
  description?: string;
  roomType: HostelRoomType;
  maxGuests: number;
  basePrice: number;
  weekendPrice?: number;
  seasonalPrice?: number;
  discountPercent?: number;
  currency?: string;
  quantity: number;
  minStayNights?: number;
  maxStayNights?: number;
  amenities?: string[];
  visible?: boolean;
}

// ── Public / guest ──────────────────────────────────────────────────────────

export async function listHostelAmenities() {
  const { data } = await bookingApi.get<ApiResponse<AmenityCatalogItem[]>>("/api/v1/hostels/amenities");
  return data;
}

export interface HostelSearchParams {
  city?: string;
  country?: string;
  gender?: GenderPolicy;
  checkIn?: string;
  checkOut?: string;
  guests?: number;
  minPrice?: number;
  maxPrice?: number;
  minRating?: number;
  dorm?: boolean;
  privateRoom?: boolean;
  amenities?: string;
  sort?: string;
  lat?: number;
  lng?: number;
  page?: number;
  size?: number;
}

export async function searchHostels(params: HostelSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HostelSummary>>>("/api/v1/hostels/search", { params });
  return data;
}

export async function getHostelDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<HostelDetail>>(`/api/v1/hostels/${id}`);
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
  const { data } = await bookingApi.post<ApiResponse<PriceBreakdown>>("/api/v1/hostels/quote", payload);
  return data;
}

export async function listHostelReviews(id: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/hostels/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}

// ── Guest bookings ──────────────────────────────────────────────────────────

export async function createHostelBooking(payload: {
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
}) {
  const { data } = await bookingApi.post<ApiResponse<HostelBooking>>("/api/v1/hostel-bookings", payload);
  return data;
}

export async function myHostelBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HostelBooking>>>("/api/v1/hostel-bookings", {
    params: { page, size },
  });
  return data;
}

export async function getMyHostelBooking(id: string) {
  const { data } = await bookingApi.get<ApiResponse<HostelBooking>>(`/api/v1/hostel-bookings/${id}`);
  return data;
}

export async function cancelMyHostelBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<HostelBooking>>(`/api/v1/hostel-bookings/${id}/cancel`, { reason });
  return data;
}

export async function reviewHostel(
  hostelId: string,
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
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(`/api/v1/hostels/${hostelId}/reviews`, payload);
  return data;
}

// ── Partner: hostels ─────────────────────────────────────────────────────────

export async function listMyHostels() {
  const { data } = await bookingApi.get<ApiResponse<Hostel[]>>("/api/v1/partner/hostels");
  return data;
}

export async function getMyHostel(id: string) {
  const { data } = await bookingApi.get<ApiResponse<Hostel>>(`/api/v1/partner/hostels/${id}`);
  return data;
}

export async function createHostel(payload: HostelUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<Hostel>>("/api/v1/partner/hostels", payload);
  return data;
}

export async function updateHostel(id: string, payload: HostelUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<Hostel>>(`/api/v1/partner/hostels/${id}`, payload);
  return data;
}

export async function deleteHostel(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/hostels/${id}`);
  return data;
}

export async function setHostelStatus(id: string, status: PropertyStatus) {
  const { data } = await bookingApi.patch<ApiResponse<Hostel>>(`/api/v1/partner/hostels/${id}/status`, { status });
  return data;
}

export async function hostelDashboard() {
  const { data } = await bookingApi.get<ApiResponse<HostelDashboard>>("/api/v1/partner/hostels/dashboard");
  return data;
}

// ── Partner: dorms & beds ─────────────────────────────────────────────────────

export async function listDorms(hostelId: string) {
  const { data } = await bookingApi.get<ApiResponse<HostelDorm[]>>(`/api/v1/partner/hostels/${hostelId}/dorms`);
  return data;
}

export async function createDorm(hostelId: string, payload: DormUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<HostelDorm>>(`/api/v1/partner/hostels/${hostelId}/dorms`, payload);
  return data;
}

export async function updateDorm(dormId: string, payload: DormUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<HostelDorm>>(`/api/v1/partner/dorms/${dormId}`, payload);
  return data;
}

export async function deleteDorm(dormId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/dorms/${dormId}`);
  return data;
}

export async function setDormVisibility(dormId: string, visible: boolean) {
  const { data } = await bookingApi.patch<ApiResponse<HostelDorm>>(
    `/api/v1/partner/dorms/${dormId}/visibility`,
    {},
    { params: { visible } }
  );
  return data;
}

export async function listBeds(dormId: string) {
  const { data } = await bookingApi.get<ApiResponse<HostelBed[]>>(`/api/v1/partner/dorms/${dormId}/beds`);
  return data;
}

export async function createBed(dormId: string, payload: BedUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<HostelBed>>(`/api/v1/partner/dorms/${dormId}/beds`, payload);
  return data;
}

export async function updateBed(bedId: string, payload: BedUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<HostelBed>>(`/api/v1/partner/beds/${bedId}`, payload);
  return data;
}

export async function deleteBed(bedId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/beds/${bedId}`);
  return data;
}

export async function setBedStatus(bedId: string, status: BedStatus) {
  const { data } = await bookingApi.patch<ApiResponse<HostelBed>>(
    `/api/v1/partner/beds/${bedId}/status`,
    {},
    { params: { status } }
  );
  return data;
}

export async function getDormAvailability(dormId: string, from?: string, to?: string) {
  const { data } = await bookingApi.get<ApiResponse<BedCalendar>>(`/api/v1/partner/dorms/${dormId}/availability`, {
    params: { from, to },
  });
  return data;
}

export async function blockDormDates(
  dormId: string,
  payload: { from: string; to: string; reason?: string; maintenance?: boolean }
) {
  const { data } = await bookingApi.post<ApiResponse<BedCalendar>>(
    `/api/v1/partner/dorms/${dormId}/availability/block`,
    payload
  );
  return data;
}

export async function reopenDormDates(dormId: string, payload: { from: string; to: string }) {
  const { data } = await bookingApi.post<ApiResponse<BedCalendar>>(
    `/api/v1/partner/dorms/${dormId}/availability/reopen`,
    payload
  );
  return data;
}

// ── Partner: private rooms ─────────────────────────────────────────────────────

export async function listPrivateRooms(hostelId: string) {
  const { data } = await bookingApi.get<ApiResponse<HostelPrivateRoom[]>>(
    `/api/v1/partner/hostels/${hostelId}/private-rooms`
  );
  return data;
}

export async function createPrivateRoom(hostelId: string, payload: PrivateRoomUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<HostelPrivateRoom>>(
    `/api/v1/partner/hostels/${hostelId}/private-rooms`,
    payload
  );
  return data;
}

export async function updatePrivateRoom(roomId: string, payload: PrivateRoomUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<HostelPrivateRoom>>(
    `/api/v1/partner/private-rooms/${roomId}`,
    payload
  );
  return data;
}

export async function deletePrivateRoom(roomId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/private-rooms/${roomId}`);
  return data;
}

export async function setPrivateRoomVisibility(roomId: string, visible: boolean) {
  const { data } = await bookingApi.patch<ApiResponse<HostelPrivateRoom>>(
    `/api/v1/partner/private-rooms/${roomId}/visibility`,
    {},
    { params: { visible } }
  );
  return data;
}

export async function getPrivateRoomAvailability(roomId: string, from?: string, to?: string) {
  const { data } = await bookingApi.get<ApiResponse<RoomAvailability>>(
    `/api/v1/partner/private-rooms/${roomId}/availability`,
    { params: { from, to } }
  );
  return data;
}

// ── Partner: images ─────────────────────────────────────────────────────────

export async function listHostelImages(hostelId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/hostels/${hostelId}/images`);
  return data;
}

export async function uploadHostelImage(hostelId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/hostels/${hostelId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteHostelImage(hostelId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/hostels/${hostelId}/images/${imageId}`);
  return data;
}

export async function setHostelThumbnail(hostelId: string, imageId: string) {
  const { data } = await bookingApi.put<ApiResponse<PropertyImage[]>>(
    `/api/v1/partner/hostels/${hostelId}/images/${imageId}/thumbnail`,
    {}
  );
  return data;
}

export async function listPrivateRoomImages(roomId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(
    `/api/v1/partner/private-rooms/${roomId}/images`
  );
  return data;
}

export async function uploadPrivateRoomImage(roomId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/private-rooms/${roomId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deletePrivateRoomImage(roomId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/private-rooms/${roomId}/images/${imageId}`
  );
  return data;
}

export async function setPrivateRoomThumbnail(roomId: string, imageId: string) {
  const { data } = await bookingApi.put<ApiResponse<PropertyImage[]>>(
    `/api/v1/partner/private-rooms/${roomId}/images/${imageId}/thumbnail`,
    {}
  );
  return data;
}

// ── Partner: bookings ───────────────────────────────────────────────────────

export async function partnerHostelBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HostelBooking>>>("/api/v1/partner/hostel-bookings", {
    params: { page, size },
  });
  return data;
}

export async function confirmHostelBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HostelBooking>>(`/api/v1/partner/hostel-bookings/${id}/confirm`, {});
  return data;
}

export async function cancelPartnerHostelBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<HostelBooking>>(`/api/v1/partner/hostel-bookings/${id}/cancel`, {
    reason,
  });
  return data;
}

export async function checkInHostelBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HostelBooking>>(`/api/v1/partner/hostel-bookings/${id}/check-in`, {});
  return data;
}

export async function checkOutHostelBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<HostelBooking>>(
    `/api/v1/partner/hostel-bookings/${id}/check-out`,
    {}
  );
  return data;
}

export async function replyToHostelReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/partner/hostel-reviews/${reviewId}/reply`,
    { reply }
  );
  return data;
}

// ── Admin: hostel moderation ─────────────────────────────────────────────────

export async function adminListHostels(status: PropertyStatus | undefined, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<Hostel>>>("/api/v1/admin/hostels", {
    params: { status, page, size },
  });
  return data;
}

export async function adminGetHostel(id: string) {
  const { data } = await bookingApi.get<ApiResponse<Hostel>>(`/api/v1/admin/hostels/${id}`);
  return data;
}

export async function adminApproveHostel(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<Hostel>>(`/api/v1/admin/hostels/${id}/approve`, { note });
  return data;
}

export async function adminRejectHostel(id: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<Hostel>>(`/api/v1/admin/hostels/${id}/reject`, { note });
  return data;
}

export async function adminSuspendHostel(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<Hostel>>(`/api/v1/admin/hostels/${id}/suspend`, { note });
  return data;
}

export async function adminRestoreHostel(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<Hostel>>(`/api/v1/admin/hostels/${id}/restore`, { note });
  return data;
}

export async function adminHostelBookings(id: string, page = 0, size = 50) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<HostelBooking>>>(`/api/v1/admin/hostels/${id}/bookings`, {
    params: { page, size },
  });
  return data;
}

export async function adminHostelReviews(id: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/admin/hostels/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}
