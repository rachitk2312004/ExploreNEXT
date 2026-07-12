import type { ApiResponse } from "@/lib/types";
import { bookingApi } from "@/lib/api/bookings";
import type { HotelPage, PropertyImage, PropertyReview, PropertyStatus } from "@/lib/api/hotels";

export type { HotelPage, PropertyImage, PropertyReview, PropertyStatus };

export type BikeCategory =
  | "SCOOTER"
  | "COMMUTER"
  | "CRUISER"
  | "SPORTS"
  | "ADVENTURE"
  | "ELECTRIC";
export type BikeFleetStatus = "ACTIVE" | "INACTIVE" | "MAINTENANCE";
export type BikeBookingStatus =
  | "REQUESTED"
  | "CONFIRMED"
  | "PICKED_UP"
  | "RETURNED"
  | "CANCELLED"
  | "REFUNDED";
export type RentalType = "HOURLY" | "HALF_DAY" | "FULL_DAY" | "WEEKLY" | "MONTHLY";
export type FuelType = "PETROL" | "DIESEL" | "ELECTRIC" | "CNG";
export type TransmissionType = "MANUAL" | "AUTOMATIC";
export type FuelPolicy = "FULL_TO_FULL" | "SAME_TO_SAME" | "PREPAID_FUEL";

export const BIKE_CATEGORIES: { value: BikeCategory; label: string }[] = [
  { value: "SCOOTER", label: "Scooter" },
  { value: "COMMUTER", label: "Commuter" },
  { value: "CRUISER", label: "Cruiser" },
  { value: "SPORTS", label: "Sports" },
  { value: "ADVENTURE", label: "Adventure" },
  { value: "ELECTRIC", label: "Electric" },
];

export const RENTAL_TYPES: { value: RentalType; label: string }[] = [
  { value: "HOURLY", label: "Hourly" },
  { value: "HALF_DAY", label: "Half day" },
  { value: "FULL_DAY", label: "Full day" },
  { value: "WEEKLY", label: "Weekly" },
  { value: "MONTHLY", label: "Monthly" },
];

export const FUEL_POLICIES: { value: FuelPolicy; label: string }[] = [
  { value: "FULL_TO_FULL", label: "Full to full" },
  { value: "SAME_TO_SAME", label: "Same to same" },
  { value: "PREPAID_FUEL", label: "Prepaid fuel" },
];

export const BIKE_SORTS = [
  { value: "FEATURED", label: "Featured" },
  { value: "PRICE_ASC", label: "Price: low to high" },
  { value: "PRICE_DESC", label: "Price: high to low" },
  { value: "RATING", label: "Top rated" },
];

export const BIKE_BOOKING_STATUS_LABEL: Record<BikeBookingStatus, string> = {
  REQUESTED: "Requested",
  CONFIRMED: "Confirmed",
  PICKED_UP: "Picked up",
  RETURNED: "Returned",
  CANCELLED: "Cancelled",
  REFUNDED: "Refunded",
};

export function labelize(value?: string): string {
  if (!value) return "";
  return value
    .toLowerCase()
    .split("_")
    .map((p) => p.charAt(0).toUpperCase() + p.slice(1))
    .join(" ");
}

export interface BikeOperator {
  id: string;
  partnerId: string;
  name: string;
  description?: string;
  operatingLocations: string[];
  baseCity: string;
  country: string;
  businessHours?: string;
  contactNumber?: string;
  contactEmail?: string;
  gstNumber?: string;
  licenseNumber?: string;
  insuranceNumber?: string;
  currency: string;
  fuelPolicy?: string;
  hourlyRate: number;
  halfDayRate: number;
  fullDayRate: number;
  weeklyRate: number;
  monthlyRate: number;
  weekendSurchargePercent: number;
  seasonalMultiplier: number;
  depositAmount: number;
  depositPercent: number;
  lateFeePerHour: number;
  damageFeeFlat: number;
  includedKmPerDay: number;
  extraKmRate: number;
  platformFeePercent: number;
  gstPercent: number;
  coverImageUrl?: string;
  status: PropertyStatus;
  featured: boolean;
  bikeCount: number;
  averageRating?: number;
  reviewCount: number;
  images: PropertyImage[];
  moderationNote?: string;
  createdAt: string;
  updatedAt: string;
}

export interface BikeOperatorSummary {
  id: string;
  name: string;
  baseCity: string;
  thumbnailUrl?: string;
  featured: boolean;
  averageRating?: number;
  reviewCount: number;
  categories: BikeCategory[];
  startingRate: number;
  availableBikes: number;
}

export interface BikeOperatorDetail {
  operator: BikeOperator;
  fleet: Bike[];
}

export interface Bike {
  id: string;
  operatorId: string;
  name: string;
  brand?: string;
  model?: string;
  year?: number;
  registrationNumber?: string;
  category: BikeCategory;
  engineCc?: number;
  fuelType?: FuelType;
  transmission?: TransmissionType;
  helmetIncluded: boolean;
  topBox: boolean;
  mobileHolder: boolean;
  abs: boolean;
  mileage?: number;
  color?: string;
  hourlyRate?: number;
  halfDayRate?: number;
  fullDayRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  status: BikeFleetStatus;
  visible: boolean;
  maintenanceUntil?: string;
  coverImageUrl?: string;
  images: PropertyImage[];
  createdAt: string;
}

export interface BikeFareQuote {
  currency: string;
  rentalType: RentalType;
  baseRental: number;
  weekendSurcharge: number;
  seasonalSurcharge: number;
  extraKmCharge: number;
  fareSubtotal: number;
  couponCode?: string;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  depositAmount: number;
  total: number;
}

export interface BikeBooking {
  id: string;
  bikeId: string;
  operatorId: string;
  operatorName: string;
  bikeName: string;
  pickupLocation?: string;
  returnLocation?: string;
  rentalType: RentalType;
  status: BikeBookingStatus;
  pickupAt: string;
  returnAt: string;
  actualReturnAt?: string;
  currency: string;
  baseRental: number;
  weekendSurcharge: number;
  seasonalSurcharge: number;
  extraKmCharge: number;
  fareSubtotal: number;
  couponCode?: string;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  depositAmount: number;
  lateFee: number;
  damageFee: number;
  fuelCharge: number;
  totalAmount: number;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  damageNotes?: string;
  odometerPickup?: number;
  odometerReturn?: number;
  fuelLevelPickup?: string;
  fuelLevelReturn?: string;
  confirmedAt?: string;
  pickedUpAt?: string;
  returnedAt?: string;
  cancelledAt?: string;
  createdAt: string;
  refundId?: string;
  refundStatus?: string;
  refundAmount?: number | string;
  refundPolicyNote?: string;
}

export interface BikeDashboard {
  revenue: number;
  revenueToday: number;
  utilizationPercent: number;
  cancellationRate: number;
  activeRentals: number;
  upcomingRentals: number;
  lateReturns: number;
  maintenanceCount: number;
  averageRating?: number;
  reviewCount: number;
  completedRentals: number;
  cancelledRentals: number;
  upcoming: BikeBooking[];
  revenueSeries: { label: string; revenue: number; trips: number }[];
  recentReviews: PropertyReview[];
}

export interface BikeSearchParams {
  city?: string;
  category?: BikeCategory;
  fuelType?: FuelType;
  electricOnly?: boolean;
  helmetIncluded?: boolean;
  maxPrice?: number;
  pickupAt?: string;
  returnAt?: string;
  sort?: string;
  page?: number;
  size?: number;
}

export interface BikeOperatorUpsertPayload {
  name: string;
  description?: string;
  operatingLocations?: string[];
  baseCity: string;
  country?: string;
  businessHours?: string;
  contactNumber?: string;
  contactEmail?: string;
  gstNumber?: string;
  licenseNumber?: string;
  insuranceNumber?: string;
  currency?: string;
  hourlyRate?: number;
  halfDayRate?: number;
  fullDayRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  weekendSurchargePercent?: number;
  seasonalMultiplier?: number;
  depositAmount?: number;
  depositPercent?: number;
  lateFeePerHour?: number;
  damageFeeFlat?: number;
  fuelPolicy?: FuelPolicy;
  includedKmPerDay?: number;
  extraKmRate?: number;
  platformFeePercent?: number;
  gstPercent?: number;
  coverImageUrl?: string;
}

export interface BikeUpsertPayload {
  name: string;
  brand?: string;
  model?: string;
  year?: number;
  registrationNumber?: string;
  category?: BikeCategory;
  engineCc?: number;
  fuelType?: FuelType;
  transmission?: TransmissionType;
  helmetIncluded?: boolean;
  topBox?: boolean;
  mobileHolder?: boolean;
  abs?: boolean;
  mileage?: number;
  color?: string;
  hourlyRate?: number;
  halfDayRate?: number;
  fullDayRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  status?: BikeFleetStatus;
  visible?: boolean;
  maintenanceUntil?: string;
  coverImageUrl?: string;
}

export interface BikeFareQuotePayload {
  bikeId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  couponCode?: string;
}

export interface BikeBookingPayload {
  bikeId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  pickupLocation?: string;
  returnLocation?: string;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  couponCode?: string;
  idempotencyKey?: string;
}

export interface InspectionPayload {
  odometer?: number;
  fuelLevel?: string;
  damageNotes?: string;
  photoUrls?: string[];
  inspectorNotes?: string;
}

export interface BikeReturnPayload {
  inspection?: InspectionPayload;
  extraKm?: number;
  damageFee?: number;
  damageNotes?: string;
}

// ── Public / guest ──────────────────────────────────────────────────────────

export async function searchBikes(params: BikeSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<Bike>>>("/api/v1/bikes/search", { params });
  return data;
}

export async function searchBikeOperators(params: BikeSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BikeOperatorSummary>>>(
    "/api/v1/bikes/operators/search",
    { params }
  );
  return data;
}

export async function getBikeOperatorDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BikeOperatorDetail>>(`/api/v1/bikes/operators/${id}`);
  return data;
}

export async function getBikeDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<Bike>>(`/api/v1/bikes/${id}`);
  return data;
}

export async function quoteBikeFare(payload: BikeFareQuotePayload) {
  const { data } = await bookingApi.post<ApiResponse<BikeFareQuote>>("/api/v1/bikes/quote", payload);
  return data;
}

export async function listBikeReviews(operatorId: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(
    `/api/v1/bikes/operators/${operatorId}/reviews`,
    { params: { page, size } }
  );
  return data;
}

// ── Guest bookings ──────────────────────────────────────────────────────────

export async function createBikeBooking(payload: BikeBookingPayload) {
  const { data } = await bookingApi.post<ApiResponse<BikeBooking>>("/api/v1/bike-bookings", payload);
  return data;
}

export async function myBikeBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BikeBooking>>>("/api/v1/bike-bookings/mine", {
    params: { page, size },
  });
  return data;
}

export async function cancelMyBikeBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<BikeBooking>>(`/api/v1/bike-bookings/${id}/cancel`, null, {
    params: reason ? { reason } : undefined,
  });
  return data;
}

export async function reviewBikeOperator(
  operatorId: string,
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
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/bike-reviews/operators/${operatorId}`,
    payload
  );
  return data;
}

// ── Partner ───────────────────────────────────────────────────────────────────

export async function listMyBikeOperators() {
  const { data } = await bookingApi.get<ApiResponse<BikeOperator[]>>("/api/v1/partner/bikes");
  return data;
}

export async function getMyBikeOperator(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BikeOperator>>(`/api/v1/partner/bikes/${id}`);
  return data;
}

export async function createBikeOperator(payload: BikeOperatorUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<BikeOperator>>("/api/v1/partner/bikes", payload);
  return data;
}

export async function updateBikeOperator(id: string, payload: BikeOperatorUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<BikeOperator>>(`/api/v1/partner/bikes/${id}`, payload);
  return data;
}

export async function deleteBikeOperator(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/bikes/${id}`);
  return data;
}

export async function setBikeOperatorStatus(id: string, status: PropertyStatus) {
  const { data } = await bookingApi.patch<ApiResponse<BikeOperator>>(`/api/v1/partner/bikes/${id}/status`, { status });
  return data;
}

export async function bikeDashboard() {
  const { data } = await bookingApi.get<ApiResponse<BikeDashboard>>("/api/v1/partner/bikes/dashboard");
  return data;
}

export async function listBikeOperatorImages(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/bikes/${operatorId}/images`);
  return data;
}

export async function uploadBikeOperatorImage(operatorId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/bikes/${operatorId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteBikeOperatorImage(operatorId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/bikes/${operatorId}/images/${imageId}`
  );
  return data;
}

export async function listBikeFleet(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<Bike[]>>(`/api/v1/partner/bikes/${operatorId}/fleet`);
  return data;
}

export async function createBike(operatorId: string, payload: BikeUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<Bike>>(`/api/v1/partner/bikes/${operatorId}/fleet`, payload);
  return data;
}

export async function updateBike(operatorId: string, bikeId: string, payload: BikeUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<Bike>>(
    `/api/v1/partner/bikes/${operatorId}/fleet/${bikeId}`,
    payload
  );
  return data;
}

export async function deleteBike(operatorId: string, bikeId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/bikes/${operatorId}/fleet/${bikeId}`
  );
  return data;
}

export async function uploadBikeFleetImage(operatorId: string, bikeId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/bikes/${operatorId}/fleet/${bikeId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function partnerBikeBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BikeBooking>>>("/api/v1/partner/bike-bookings", {
    params: { page, size },
  });
  return data;
}

export async function pickupBikeBooking(id: string, inspection?: InspectionPayload) {
  const { data } = await bookingApi.post<ApiResponse<BikeBooking>>(`/api/v1/partner/bike-bookings/${id}/pickup`, inspection ?? {});
  return data;
}

export async function returnBikeBooking(id: string, payload?: BikeReturnPayload) {
  const { data } = await bookingApi.post<ApiResponse<BikeBooking>>(`/api/v1/partner/bike-bookings/${id}/return`, payload ?? {});
  return data;
}

export async function listPartnerBikeReviews(operatorId: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(
    `/api/v1/partner/bikes/${operatorId}/reviews`,
    { params: { page, size } }
  );
  return data;
}

export async function replyBikeReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/partner/bike-reviews/${reviewId}/reply`,
    reply,
    { headers: { "Content-Type": "text/plain" } }
  );
  return data;
}

// ── Admin ─────────────────────────────────────────────────────────────────────

export async function adminListBikes(status: PropertyStatus | undefined, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BikeOperator>>>("/api/v1/admin/bikes", {
    params: { status, page, size },
  });
  return data;
}

export async function adminGetBike(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BikeOperator>>(`/api/v1/admin/bikes/${id}`);
  return data;
}

export async function adminApproveBike(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<BikeOperator>>(`/api/v1/admin/bikes/${id}/approve`, { note });
  return data;
}

export async function adminRejectBike(id: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<BikeOperator>>(`/api/v1/admin/bikes/${id}/reject`, { note });
  return data;
}

export async function adminSuspendBike(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<BikeOperator>>(`/api/v1/admin/bikes/${id}/suspend`, { note });
  return data;
}

export async function adminRestoreBike(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<BikeOperator>>(`/api/v1/admin/bikes/${id}/restore`, { note });
  return data;
}

export async function adminListBikeReviews(id: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/admin/bikes/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}
