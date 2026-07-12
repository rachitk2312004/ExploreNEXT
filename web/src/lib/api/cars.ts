import type { ApiResponse } from "@/lib/types";
import { bookingApi } from "@/lib/api/bookings";
import type { HotelPage, PropertyImage, PropertyReview, PropertyStatus } from "@/lib/api/hotels";

export type { HotelPage, PropertyImage, PropertyReview, PropertyStatus };

export type CarCategory =
  | "HATCHBACK"
  | "SEDAN"
  | "SUV"
  | "LUXURY"
  | "ELECTRIC"
  | "HYBRID";
export type CarFleetStatus = "ACTIVE" | "INACTIVE" | "MAINTENANCE";
export type CarBookingStatus =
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

export const CAR_CATEGORIES: { value: CarCategory; label: string }[] = [
  { value: "HATCHBACK", label: "Hatchback" },
  { value: "SEDAN", label: "Sedan" },
  { value: "SUV", label: "SUV" },
  { value: "LUXURY", label: "Luxury" },
  { value: "ELECTRIC", label: "Electric" },
  { value: "HYBRID", label: "Hybrid" },
];

export const CAR_RENTAL_TYPES: { value: RentalType; label: string }[] = [
  { value: "HOURLY", label: "Hourly" },
  { value: "FULL_DAY", label: "Daily" },
  { value: "WEEKLY", label: "Weekly" },
  { value: "MONTHLY", label: "Monthly" },
];

export const FUEL_POLICIES: { value: FuelPolicy; label: string }[] = [
  { value: "FULL_TO_FULL", label: "Full to full" },
  { value: "SAME_TO_SAME", label: "Same to same" },
  { value: "PREPAID_FUEL", label: "Prepaid fuel" },
];

export const CAR_SORTS = [
  { value: "FEATURED", label: "Featured" },
  { value: "PRICE_ASC", label: "Price: low to high" },
  { value: "PRICE_DESC", label: "Price: high to low" },
  { value: "RATING", label: "Top rated" },
];

export const CAR_BOOKING_STATUS_LABEL: Record<CarBookingStatus, string> = {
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

export interface CarOperator {
  id: string;
  partnerId: string;
  name: string;
  description?: string;
  operatingCities: string[];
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
  dailyRate: number;
  weeklyRate: number;
  monthlyRate: number;
  weekendSurchargePercent: number;
  seasonalMultiplier: number;
  airportPickupSurcharge: number;
  airportReturnSurcharge: number;
  insuranceFeeFlat: number;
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
  carCount: number;
  averageRating?: number;
  reviewCount: number;
  images: PropertyImage[];
  moderationNote?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CarOperatorSummary {
  id: string;
  name: string;
  baseCity: string;
  thumbnailUrl?: string;
  featured: boolean;
  averageRating?: number;
  reviewCount: number;
  categories: CarCategory[];
  startingRate: number;
  availableCars: number;
}

export interface CarOperatorDetail {
  operator: CarOperator;
  fleet: Car[];
}

export interface Car {
  id: string;
  operatorId: string;
  name: string;
  brand?: string;
  model?: string;
  year?: number;
  registrationNumber?: string;
  category: CarCategory;
  fuelType?: FuelType;
  transmission?: TransmissionType;
  seats: number;
  doors: number;
  luggageCapacity?: number;
  airConditioning: boolean;
  gps: boolean;
  bluetooth: boolean;
  childSeat: boolean;
  color?: string;
  hourlyRate?: number;
  dailyRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  status: CarFleetStatus;
  visible: boolean;
  maintenanceUntil?: string;
  coverImageUrl?: string;
  images: PropertyImage[];
  createdAt: string;
}

export interface CarFareQuote {
  currency: string;
  rentalType: RentalType;
  baseRental: number;
  weekendSurcharge: number;
  seasonalSurcharge: number;
  airportSurcharge: number;
  insuranceAmount: number;
  extraKmCharge: number;
  fareSubtotal: number;
  couponCode?: string;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  depositAmount: number;
  total: number;
}

export interface CarBooking {
  id: string;
  carId: string;
  operatorId: string;
  operatorName: string;
  carName: string;
  pickupLocation?: string;
  dropoffLocation?: string;
  airportPickup: boolean;
  airportReturn: boolean;
  rentalType: RentalType;
  status: CarBookingStatus;
  pickupAt: string;
  returnAt: string;
  actualReturnAt?: string;
  currency: string;
  baseRental: number;
  weekendSurcharge: number;
  seasonalSurcharge: number;
  airportSurcharge: number;
  insuranceAmount: number;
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

export interface CarDashboard {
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
  upcoming: CarBooking[];
  revenueSeries: { label: string; revenue: number; trips: number }[];
  recentReviews: PropertyReview[];
}

export interface CarSearchParams {
  city?: string;
  category?: CarCategory;
  fuelType?: FuelType;
  transmission?: TransmissionType;
  electricOnly?: boolean;
  minSeats?: number;
  maxPrice?: number;
  pickupAt?: string;
  returnAt?: string;
  sort?: string;
  page?: number;
  size?: number;
}

export interface CarOperatorUpsertPayload {
  name: string;
  description?: string;
  operatingCities?: string[];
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
  dailyRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  weekendSurchargePercent?: number;
  seasonalMultiplier?: number;
  airportPickupSurcharge?: number;
  airportReturnSurcharge?: number;
  insuranceFeeFlat?: number;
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

export interface CarUpsertPayload {
  name: string;
  brand?: string;
  model?: string;
  year?: number;
  registrationNumber?: string;
  category?: CarCategory;
  fuelType?: FuelType;
  transmission?: TransmissionType;
  seats?: number;
  doors?: number;
  luggageCapacity?: number;
  airConditioning?: boolean;
  gps?: boolean;
  bluetooth?: boolean;
  childSeat?: boolean;
  color?: string;
  hourlyRate?: number;
  dailyRate?: number;
  weeklyRate?: number;
  monthlyRate?: number;
  status?: CarFleetStatus;
  visible?: boolean;
  maintenanceUntil?: string;
  coverImageUrl?: string;
}

export interface CarFareQuotePayload {
  carId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  airportPickup?: boolean;
  airportReturn?: boolean;
  includeInsurance?: boolean;
  couponCode?: string;
}

export interface CarBookingPayload {
  carId: string;
  rentalType: RentalType;
  pickupAt: string;
  returnAt: string;
  pickupLocation?: string;
  dropoffLocation?: string;
  airportPickup?: boolean;
  airportReturn?: boolean;
  includeInsurance?: boolean;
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

export interface CarReturnPayload {
  inspection?: InspectionPayload;
  extraKm?: number;
  damageFee?: number;
  damageNotes?: string;
}

// ── Public / guest ──────────────────────────────────────────────────────────

export async function searchCars(params: CarSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<Car>>>("/api/v1/cars/search", { params });
  return data;
}

export async function searchCarOperators(params: CarSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<CarOperatorSummary>>>(
    "/api/v1/cars/operators/search",
    { params }
  );
  return data;
}

export async function getCarOperatorDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<CarOperatorDetail>>(`/api/v1/cars/operators/${id}`);
  return data;
}

export async function getCarDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<Car>>(`/api/v1/cars/${id}`);
  return data;
}

export async function quoteCarFare(payload: CarFareQuotePayload) {
  const { data } = await bookingApi.post<ApiResponse<CarFareQuote>>("/api/v1/cars/quote", payload);
  return data;
}

export async function listCarReviews(operatorId: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(
    `/api/v1/cars/operators/${operatorId}/reviews`,
    { params: { page, size } }
  );
  return data;
}

// ── Guest bookings ──────────────────────────────────────────────────────────

export async function createCarBooking(payload: CarBookingPayload) {
  const { data } = await bookingApi.post<ApiResponse<CarBooking>>("/api/v1/car-bookings", payload);
  return data;
}

export async function myCarBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<CarBooking>>>("/api/v1/car-bookings/mine", {
    params: { page, size },
  });
  return data;
}

export async function cancelMyCarBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<CarBooking>>(`/api/v1/car-bookings/${id}/cancel`, null, {
    params: reason ? { reason } : undefined,
  });
  return data;
}

export async function reviewCarOperator(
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
    `/api/v1/car-reviews/operators/${operatorId}`,
    payload
  );
  return data;
}

// ── Partner ───────────────────────────────────────────────────────────────────

export async function listMyCarOperators() {
  const { data } = await bookingApi.get<ApiResponse<CarOperator[]>>("/api/v1/partner/cars");
  return data;
}

export async function getMyCarOperator(id: string) {
  const { data } = await bookingApi.get<ApiResponse<CarOperator>>(`/api/v1/partner/cars/${id}`);
  return data;
}

export async function createCarOperator(payload: CarOperatorUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<CarOperator>>("/api/v1/partner/cars", payload);
  return data;
}

export async function updateCarOperator(id: string, payload: CarOperatorUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<CarOperator>>(`/api/v1/partner/cars/${id}`, payload);
  return data;
}

export async function deleteCarOperator(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/cars/${id}`);
  return data;
}

export async function setCarOperatorStatus(id: string, status: PropertyStatus) {
  const { data } = await bookingApi.patch<ApiResponse<CarOperator>>(`/api/v1/partner/cars/${id}/status`, { status });
  return data;
}

export async function carDashboard() {
  const { data } = await bookingApi.get<ApiResponse<CarDashboard>>("/api/v1/partner/cars/dashboard");
  return data;
}

export async function listCarOperatorImages(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/cars/${operatorId}/images`);
  return data;
}

export async function uploadCarOperatorImage(operatorId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/cars/${operatorId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteCarOperatorImage(operatorId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/cars/${operatorId}/images/${imageId}`
  );
  return data;
}

export async function listCarFleet(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<Car[]>>(`/api/v1/partner/cars/${operatorId}/fleet`);
  return data;
}

export async function createCar(operatorId: string, payload: CarUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<Car>>(`/api/v1/partner/cars/${operatorId}/fleet`, payload);
  return data;
}

export async function updateCar(operatorId: string, carId: string, payload: CarUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<Car>>(
    `/api/v1/partner/cars/${operatorId}/fleet/${carId}`,
    payload
  );
  return data;
}

export async function deleteCar(operatorId: string, carId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/cars/${operatorId}/fleet/${carId}`
  );
  return data;
}

export async function uploadCarFleetImage(operatorId: string, carId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/cars/${operatorId}/fleet/${carId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function partnerCarBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<CarBooking>>>("/api/v1/partner/car-bookings", {
    params: { page, size },
  });
  return data;
}

export async function pickupCarBooking(id: string, inspection?: InspectionPayload) {
  const { data } = await bookingApi.post<ApiResponse<CarBooking>>(`/api/v1/partner/car-bookings/${id}/pickup`, inspection ?? {});
  return data;
}

export async function returnCarBooking(id: string, payload?: CarReturnPayload) {
  const { data } = await bookingApi.post<ApiResponse<CarBooking>>(`/api/v1/partner/car-bookings/${id}/return`, payload ?? {});
  return data;
}

export async function listPartnerCarReviews(operatorId: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(
    `/api/v1/partner/cars/${operatorId}/reviews`,
    { params: { page, size } }
  );
  return data;
}

export async function replyCarReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/partner/car-reviews/${reviewId}/reply`,
    reply,
    { headers: { "Content-Type": "text/plain" } }
  );
  return data;
}

// ── Admin ─────────────────────────────────────────────────────────────────────

export async function adminListCars(status: PropertyStatus | undefined, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<CarOperator>>>("/api/v1/admin/cars", {
    params: { status, page, size },
  });
  return data;
}

export async function adminGetCar(id: string) {
  const { data } = await bookingApi.get<ApiResponse<CarOperator>>(`/api/v1/admin/cars/${id}`);
  return data;
}

export async function adminApproveCar(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<CarOperator>>(`/api/v1/admin/cars/${id}/approve`, { note });
  return data;
}

export async function adminRejectCar(id: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<CarOperator>>(`/api/v1/admin/cars/${id}/reject`, { note });
  return data;
}

export async function adminSuspendCar(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<CarOperator>>(`/api/v1/admin/cars/${id}/suspend`, { note });
  return data;
}

export async function adminRestoreCar(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<CarOperator>>(`/api/v1/admin/cars/${id}/restore`, { note });
  return data;
}

export async function adminListCarReviews(id: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/admin/cars/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}
