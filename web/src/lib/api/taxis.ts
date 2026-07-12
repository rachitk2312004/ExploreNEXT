import type { ApiResponse } from "@/lib/types";
import { bookingApi } from "@/lib/api/bookings";
import type { HotelPage, PropertyImage, PropertyReview, PropertyStatus } from "@/lib/api/hotels";

export type { HotelPage, PropertyImage, PropertyReview, PropertyStatus };

// ── Enums ─────────────────────────────────────────────────────────────────────

export type VehicleCategory = "MINI" | "SEDAN" | "SUV" | "LUXURY" | "ELECTRIC";
export type VehicleStatus = "ACTIVE" | "INACTIVE" | "MAINTENANCE";
export type FuelType = "PETROL" | "DIESEL" | "CNG" | "ELECTRIC" | "HYBRID";
export type TransmissionType = "MANUAL" | "AUTOMATIC";
export type DriverVerificationStatus = "PENDING" | "VERIFIED" | "REJECTED";
export type RideServiceType =
  | "CITY_RIDE"
  | "AIRPORT_PICKUP"
  | "AIRPORT_DROP"
  | "HOURLY_RENTAL"
  | "OUTSTATION"
  | "ONE_WAY"
  | "ROUND_TRIP";
export type RideStatus =
  | "REQUESTED"
  | "ACCEPTED"
  | "DRIVER_ASSIGNED"
  | "DRIVER_ARRIVING"
  | "RIDE_STARTED"
  | "RIDE_COMPLETED"
  | "CANCELLED"
  | "REFUNDED";

export const VEHICLE_CATEGORIES: { value: VehicleCategory; label: string }[] = [
  { value: "MINI", label: "Mini" },
  { value: "SEDAN", label: "Sedan" },
  { value: "SUV", label: "SUV" },
  { value: "LUXURY", label: "Luxury" },
  { value: "ELECTRIC", label: "Electric" },
];

export const RIDE_SERVICE_TYPES: { value: RideServiceType; label: string }[] = [
  { value: "CITY_RIDE", label: "City Ride" },
  { value: "AIRPORT_PICKUP", label: "Airport Pickup" },
  { value: "AIRPORT_DROP", label: "Airport Drop" },
  { value: "HOURLY_RENTAL", label: "Hourly Rental" },
  { value: "OUTSTATION", label: "Outstation" },
  { value: "ONE_WAY", label: "One Way" },
  { value: "ROUND_TRIP", label: "Round Trip" },
];

export const FUEL_TYPES: FuelType[] = ["PETROL", "DIESEL", "CNG", "ELECTRIC", "HYBRID"];
export const TRANSMISSION_TYPES: TransmissionType[] = ["MANUAL", "AUTOMATIC"];

export function labelize(value?: string): string {
  if (!value) return "";
  return value
    .toLowerCase()
    .split("_")
    .map((p) => p.charAt(0).toUpperCase() + p.slice(1))
    .join(" ");
}

export const RIDE_STATUS_LABEL: Record<RideStatus, string> = {
  REQUESTED: "Requested",
  ACCEPTED: "Accepted",
  DRIVER_ASSIGNED: "Driver Assigned",
  DRIVER_ARRIVING: "Driver Arriving",
  RIDE_STARTED: "In Progress",
  RIDE_COMPLETED: "Completed",
  CANCELLED: "Cancelled",
  REFUNDED: "Refunded",
};

// ── Models ────────────────────────────────────────────────────────────────────

export interface Vehicle {
  id: string;
  operatorId: string;
  name: string;
  registrationNumber: string;
  category: VehicleCategory;
  fuelType?: FuelType;
  transmission?: TransmissionType;
  seats: number;
  luggageCapacity: number;
  airConditioning: boolean;
  color?: string;
  baseFare: number;
  perKmRate: number;
  perMinuteRate: number;
  status: VehicleStatus;
  visible: boolean;
  coverImageUrl?: string;
  images: PropertyImage[];
  createdAt?: string;
  updatedAt?: string;
}

export interface Driver {
  id: string;
  operatorId: string;
  name: string;
  licenseNumber: string;
  phone?: string;
  languages: string[];
  experienceYears: number;
  rating?: number;
  assignedVehicleId?: string;
  assignedVehicleName?: string;
  verificationStatus: DriverVerificationStatus;
  available: boolean;
  active: boolean;
  photoUrl?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface TaxiOperator {
  id: string;
  partnerId: string;
  name: string;
  description?: string;
  operatingCities: string[];
  baseCity: string;
  country: string;
  operatingHours?: string;
  contactNumber?: string;
  contactEmail?: string;
  gstNumber?: string;
  licenseNumber?: string;
  insuranceNumber?: string;
  latitude?: number;
  longitude?: number;
  currency: string;
  nightSurchargePercent: number;
  nightStartHour: number;
  nightEndHour: number;
  airportSurcharge?: number;
  waitingChargePerMinute?: number;
  surgeMultiplier: number;
  minimumFare?: number;
  instantBook: boolean;
  coverImageUrl?: string;
  status: PropertyStatus;
  featured: boolean;
  moderationNote?: string;
  vehicleCount: number;
  driverCount: number;
  averageRating?: number;
  reviewCount: number;
  images: PropertyImage[];
  createdAt?: string;
  updatedAt?: string;
}

export interface TaxiOperatorSummary {
  id: string;
  name: string;
  baseCity: string;
  country: string;
  operatingCities: string[];
  categories: VehicleCategory[];
  maxSeats: number;
  startingPerKmRate?: number;
  currency?: string;
  thumbnailUrl?: string;
  averageRating?: number;
  reviewCount: number;
  availableDrivers: number;
  featured: boolean;
  status: PropertyStatus;
  distanceKm?: number;
  createdAt?: string;
}

export interface TaxiOperatorDetail {
  operator: TaxiOperator;
  vehicles: Vehicle[];
  averageRating?: number;
  reviewCount: number;
  recentReviews: PropertyReview[];
}

export interface FareBreakdown {
  currency: string;
  distanceKm?: number;
  durationMinutes: number;
  baseFare: number;
  distanceFare: number;
  timeFare: number;
  surgeMultiplier: number;
  surgeAmount: number;
  nightCharge: number;
  airportCharge: number;
  waitingCharge: number;
  tollAmount: number;
  fareSubtotal: number;
  couponCode?: string;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  taxPercent?: number;
  total: number;
}

export interface RouteEstimate {
  distanceKm?: number;
  durationMinutes: number;
  provider: string;
}

export interface FareEstimate {
  operatorId: string;
  vehicleId: string;
  vehicleName: string;
  serviceType: RideServiceType;
  nightRide: boolean;
  route: RouteEstimate;
  fare: FareBreakdown;
}

export interface TaxiBooking {
  id: string;
  userId: string;
  operatorId: string;
  operatorName?: string;
  vehicleId?: string;
  vehicleName?: string;
  vehicleCategory?: VehicleCategory;
  driverId?: string;
  driverName?: string;
  driverPhone?: string;
  serviceType: RideServiceType;
  requestedCategory?: VehicleCategory;
  status: RideStatus;
  pickupAddress: string;
  pickupLat?: number;
  pickupLng?: number;
  destinationAddress?: string;
  destinationLat?: number;
  destinationLng?: number;
  scheduledAt: string;
  scheduledNow: boolean;
  passengers: number;
  rentalHours?: number;
  estimatedDistanceKm?: number;
  estimatedDurationMinutes?: number;
  currency: string;
  totalAmount: number;
  fare: FareBreakdown;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  acceptedAt?: string;
  assignedAt?: string;
  arrivingAt?: string;
  startedAt?: string;
  completedAt?: string;
  cancelledAt?: string;
  cancellationReason?: string;
  createdAt?: string;
  refundId?: string;
  refundStatus?: string;
  refundAmount?: number | string;
  refundPolicyNote?: string;
}

export interface TaxiDashboard {
  totalVehicles: number;
  activeVehicles: number;
  totalDrivers: number;
  availableDrivers: number;
  tripsToday: number;
  upcomingTrips: number;
  cancelledTrips: number;
  completedTrips: number;
  inProgressTrips: number;
  revenue: number;
  revenueToday: number;
  vehicleUtilization: number;
  driverUtilization: number;
  cancellationRate: number;
  averageRating?: number;
  reviewCount: number;
  upcoming: TaxiBooking[];
  recentReviews: PropertyReview[];
  revenueSeries: { label: string; revenue: number; trips: number }[];
}

// ── Payloads ────────────────────────────────────────────────────────────────

export interface TaxiOperatorUpsertPayload {
  name: string;
  description?: string;
  operatingCities?: string[];
  baseCity: string;
  country?: string;
  operatingHours?: string;
  contactNumber?: string;
  contactEmail?: string;
  gstNumber?: string;
  licenseNumber?: string;
  insuranceNumber?: string;
  latitude?: number;
  longitude?: number;
  currency?: string;
  nightSurchargePercent?: number;
  nightStartHour?: number;
  nightEndHour?: number;
  airportSurcharge?: number;
  waitingChargePerMinute?: number;
  surgeMultiplier?: number;
  minimumFare?: number;
  instantBook?: boolean;
  coverImageUrl?: string;
}

export interface VehicleUpsertPayload {
  name: string;
  registrationNumber: string;
  category: VehicleCategory;
  fuelType?: FuelType;
  transmission?: TransmissionType;
  seats: number;
  luggageCapacity: number;
  airConditioning: boolean;
  color?: string;
  baseFare: number;
  perKmRate: number;
  perMinuteRate?: number;
  status?: VehicleStatus;
  visible: boolean;
  coverImageUrl?: string;
}

export interface DriverUpsertPayload {
  name: string;
  licenseNumber: string;
  phone?: string;
  languages?: string[];
  experienceYears: number;
  rating?: number;
  assignedVehicleId?: string;
  verificationStatus?: DriverVerificationStatus;
  available: boolean;
  active: boolean;
  photoUrl?: string;
}

export interface FareEstimatePayload {
  operatorId: string;
  vehicleId?: string;
  requestedCategory?: VehicleCategory;
  serviceType: RideServiceType;
  pickupLat?: number;
  pickupLng?: number;
  destinationLat?: number;
  destinationLng?: number;
  distanceKm?: number;
  scheduledAt?: string;
  rentalHours?: number;
  waitingMinutes?: number;
  tollAmount?: number;
  couponCode?: string;
}

export interface TaxiBookingPayload {
  operatorId: string;
  vehicleId?: string;
  requestedCategory?: VehicleCategory;
  serviceType: RideServiceType;
  pickupAddress: string;
  pickupLat?: number;
  pickupLng?: number;
  destinationAddress?: string;
  destinationLat?: number;
  destinationLng?: number;
  distanceKm?: number;
  scheduledAt?: string;
  scheduleNow: boolean;
  passengers: number;
  rentalHours?: number;
  waitingMinutes?: number;
  tollAmount?: number;
  couponCode?: string;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  idempotencyKey?: string;
}

export interface TaxiSearchParams {
  city?: string;
  country?: string;
  serviceType?: RideServiceType;
  category?: VehicleCategory;
  minSeats?: number;
  minRating?: number;
  availableOnly?: boolean;
  lat?: number;
  lng?: number;
  sort?: string;
  page?: number;
  size?: number;
}

// ── Public / guest ──────────────────────────────────────────────────────────

export async function searchTaxis(params: TaxiSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<TaxiOperatorSummary>>>("/api/v1/taxis/search", { params });
  return data;
}

export async function getTaxiDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<TaxiOperatorDetail>>(`/api/v1/taxis/${id}`);
  return data;
}

export async function estimateFare(payload: FareEstimatePayload) {
  const { data } = await bookingApi.post<ApiResponse<FareEstimate>>("/api/v1/taxis/fare-estimate", payload);
  return data;
}

export async function listTaxiReviews(id: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/taxis/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}

// ── Guest bookings ──────────────────────────────────────────────────────────

export async function createTaxiBooking(payload: TaxiBookingPayload) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>("/api/v1/taxi-bookings", payload);
  return data;
}

export async function myTaxiBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<TaxiBooking>>>("/api/v1/taxi-bookings", {
    params: { page, size },
  });
  return data;
}

export async function getMyTaxiBooking(id: string) {
  const { data } = await bookingApi.get<ApiResponse<TaxiBooking>>(`/api/v1/taxi-bookings/${id}`);
  return data;
}

export async function cancelMyTaxiBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>(`/api/v1/taxi-bookings/${id}/cancel`, { reason });
  return data;
}

export async function reviewTaxi(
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
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(`/api/v1/taxis/${operatorId}/reviews`, payload);
  return data;
}

// ── Partner: operators ────────────────────────────────────────────────────────

export async function listMyTaxis() {
  const { data } = await bookingApi.get<ApiResponse<TaxiOperator[]>>("/api/v1/partner/taxis");
  return data;
}

export async function getMyTaxi(id: string) {
  const { data } = await bookingApi.get<ApiResponse<TaxiOperator>>(`/api/v1/partner/taxis/${id}`);
  return data;
}

export async function createTaxi(payload: TaxiOperatorUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<TaxiOperator>>("/api/v1/partner/taxis", payload);
  return data;
}

export async function updateTaxi(id: string, payload: TaxiOperatorUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<TaxiOperator>>(`/api/v1/partner/taxis/${id}`, payload);
  return data;
}

export async function deleteTaxi(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/taxis/${id}`);
  return data;
}

export async function setTaxiStatus(id: string, status: PropertyStatus) {
  const { data } = await bookingApi.patch<ApiResponse<TaxiOperator>>(`/api/v1/partner/taxis/${id}/status`, { status });
  return data;
}

export async function taxiDashboard() {
  const { data } = await bookingApi.get<ApiResponse<TaxiDashboard>>("/api/v1/partner/taxis/dashboard");
  return data;
}

// ── Partner: operator images ────────────────────────────────────────────────

export async function listTaxiImages(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/taxis/${operatorId}/images`);
  return data;
}

export async function uploadTaxiImage(operatorId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(`/api/v1/partner/taxis/${operatorId}/images`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function deleteTaxiImage(operatorId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/taxis/${operatorId}/images/${imageId}`);
  return data;
}

export async function setTaxiThumbnail(operatorId: string, imageId: string) {
  const { data } = await bookingApi.put<ApiResponse<PropertyImage[]>>(
    `/api/v1/partner/taxis/${operatorId}/images/${imageId}/thumbnail`,
    {}
  );
  return data;
}

// ── Partner: vehicles ─────────────────────────────────────────────────────────

export async function listVehicles(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<Vehicle[]>>(`/api/v1/partner/taxis/${operatorId}/vehicles`);
  return data;
}

export async function createVehicle(operatorId: string, payload: VehicleUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<Vehicle>>(`/api/v1/partner/taxis/${operatorId}/vehicles`, payload);
  return data;
}

export async function updateVehicle(operatorId: string, vehicleId: string, payload: VehicleUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<Vehicle>>(
    `/api/v1/partner/taxis/${operatorId}/vehicles/${vehicleId}`,
    payload
  );
  return data;
}

export async function deleteVehicle(operatorId: string, vehicleId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/taxis/${operatorId}/vehicles/${vehicleId}`
  );
  return data;
}

export async function uploadVehicleImage(operatorId: string, vehicleId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/taxis/${operatorId}/vehicles/${vehicleId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteVehicleImage(operatorId: string, vehicleId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/taxis/${operatorId}/vehicles/${vehicleId}/images/${imageId}`
  );
  return data;
}

// ── Partner: drivers ──────────────────────────────────────────────────────────

export async function listDrivers(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<Driver[]>>(`/api/v1/partner/taxis/${operatorId}/drivers`);
  return data;
}

export async function createDriver(operatorId: string, payload: DriverUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<Driver>>(`/api/v1/partner/taxis/${operatorId}/drivers`, payload);
  return data;
}

export async function updateDriver(operatorId: string, driverId: string, payload: DriverUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<Driver>>(
    `/api/v1/partner/taxis/${operatorId}/drivers/${driverId}`,
    payload
  );
  return data;
}

export async function setDriverAvailability(operatorId: string, driverId: string, available: boolean) {
  const { data } = await bookingApi.patch<ApiResponse<Driver>>(
    `/api/v1/partner/taxis/${operatorId}/drivers/${driverId}/availability`,
    { available }
  );
  return data;
}

export async function deleteDriver(operatorId: string, driverId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/taxis/${operatorId}/drivers/${driverId}`
  );
  return data;
}

// ── Partner: trips ──────────────────────────────────────────────────────────

export async function partnerTaxiBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<TaxiBooking>>>("/api/v1/partner/taxi-bookings", {
    params: { page, size },
  });
  return data;
}

export async function getPartnerTaxiBooking(id: string) {
  const { data } = await bookingApi.get<ApiResponse<TaxiBooking>>(`/api/v1/partner/taxi-bookings/${id}`);
  return data;
}

export async function acceptRide(id: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>(`/api/v1/partner/taxi-bookings/${id}/accept`, {});
  return data;
}

export async function assignRide(id: string, vehicleId: string, driverId: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>(`/api/v1/partner/taxi-bookings/${id}/assign`, {
    vehicleId,
    driverId,
  });
  return data;
}

export async function markRideArriving(id: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>(`/api/v1/partner/taxi-bookings/${id}/arriving`, {});
  return data;
}

export async function startRide(id: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>(`/api/v1/partner/taxi-bookings/${id}/start`, {});
  return data;
}

export async function completeRide(id: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>(`/api/v1/partner/taxi-bookings/${id}/complete`, {});
  return data;
}

export async function cancelPartnerRide(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiBooking>>(`/api/v1/partner/taxi-bookings/${id}/cancel`, {
    reason,
  });
  return data;
}

export async function listPartnerTaxiReviews(operatorId: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(
    `/api/v1/partner/taxis/${operatorId}/reviews`,
    { params: { page, size } }
  );
  return data;
}

export async function replyToTaxiReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/partner/taxi-reviews/${reviewId}/reply`,
    { reply }
  );
  return data;
}

// ── Admin ─────────────────────────────────────────────────────────────────────

export async function adminListTaxis(status: PropertyStatus | undefined, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<TaxiOperator>>>("/api/v1/admin/taxis", {
    params: { status, page, size },
  });
  return data;
}

export async function adminGetTaxi(id: string) {
  const { data } = await bookingApi.get<ApiResponse<TaxiOperator>>(`/api/v1/admin/taxis/${id}`);
  return data;
}

export async function adminApproveTaxi(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiOperator>>(`/api/v1/admin/taxis/${id}/approve`, { note });
  return data;
}

export async function adminRejectTaxi(id: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiOperator>>(`/api/v1/admin/taxis/${id}/reject`, { note });
  return data;
}

export async function adminSuspendTaxi(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiOperator>>(`/api/v1/admin/taxis/${id}/suspend`, { note });
  return data;
}

export async function adminRestoreTaxi(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<TaxiOperator>>(`/api/v1/admin/taxis/${id}/restore`, { note });
  return data;
}

export async function adminTaxiBookings(id: string, page = 0, size = 50) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<TaxiBooking>>>(`/api/v1/admin/taxis/${id}/bookings`, {
    params: { page, size },
  });
  return data;
}

export async function adminTaxiReviews(id: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/admin/taxis/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}
