import type { ApiResponse } from "@/lib/types";
import { bookingApi } from "@/lib/api/bookings";
import type { HotelPage, PropertyImage, PropertyReview, PropertyStatus } from "@/lib/api/hotels";

export type { HotelPage, PropertyImage, PropertyReview, PropertyStatus };

// ── Enums ─────────────────────────────────────────────────────────────────────

export type BusType = "AC" | "NON_AC" | "SLEEPER" | "SEATER" | "SEMI_SLEEPER" | "LUXURY";
export type BusFleetStatus = "ACTIVE" | "INACTIVE" | "MAINTENANCE";
export type SeatLayoutType = "TWO_BY_TWO" | "TWO_BY_ONE" | "SLEEPER" | "MIXED";
export type SeatClass = "SEATER" | "SLEEPER" | "SEMI_SLEEPER" | "LUXURY";
export type RouteFrequency = "DAILY" | "WEEKLY" | "WEEKDAYS" | "WEEKENDS" | "CUSTOM";
export type BusTripStatus = "SCHEDULED" | "BOARDING" | "IN_TRANSIT" | "COMPLETED" | "CANCELLED";
export type BusBookingStatus = "REQUESTED" | "CONFIRMED" | "BOARDED" | "COMPLETED" | "CANCELLED" | "REFUNDED";

export const BUS_TYPES: { value: BusType; label: string }[] = [
  { value: "AC", label: "AC" },
  { value: "NON_AC", label: "Non-AC" },
  { value: "SLEEPER", label: "Sleeper" },
  { value: "SEATER", label: "Seater" },
  { value: "SEMI_SLEEPER", label: "Semi Sleeper" },
  { value: "LUXURY", label: "Luxury" },
];

export const SEAT_LAYOUT_TYPES: { value: SeatLayoutType; label: string }[] = [
  { value: "TWO_BY_TWO", label: "2×2" },
  { value: "TWO_BY_ONE", label: "2×1" },
  { value: "SLEEPER", label: "Sleeper" },
  { value: "MIXED", label: "Mixed" },
];

export const SEAT_CLASSES: { value: SeatClass; label: string }[] = [
  { value: "SEATER", label: "Seater" },
  { value: "SLEEPER", label: "Sleeper" },
  { value: "SEMI_SLEEPER", label: "Semi Sleeper" },
  { value: "LUXURY", label: "Luxury" },
];

export const ROUTE_FREQUENCIES: { value: RouteFrequency; label: string }[] = [
  { value: "DAILY", label: "Daily" },
  { value: "WEEKLY", label: "Weekly" },
  { value: "WEEKDAYS", label: "Weekdays" },
  { value: "WEEKENDS", label: "Weekends" },
  { value: "CUSTOM", label: "Custom" },
];

export const BUS_TRIP_SORTS = [
  { value: "DEPARTURE_ASC", label: "Earliest departure" },
  { value: "PRICE_ASC", label: "Price: low to high" },
  { value: "PRICE_DESC", label: "Price: high to low" },
  { value: "DURATION_ASC", label: "Shortest duration" },
  { value: "RATING", label: "Top rated" },
];

export function labelize(value?: string): string {
  if (!value) return "";
  return value
    .toLowerCase()
    .split("_")
    .map((p) => p.charAt(0).toUpperCase() + p.slice(1))
    .join(" ");
}

export const BUS_BOOKING_STATUS_LABEL: Record<BusBookingStatus, string> = {
  REQUESTED: "Requested",
  CONFIRMED: "Confirmed",
  BOARDED: "Boarded",
  COMPLETED: "Completed",
  CANCELLED: "Cancelled",
  REFUNDED: "Refunded",
};

export const BUS_TRIP_STATUS_LABEL: Record<BusTripStatus, string> = {
  SCHEDULED: "Scheduled",
  BOARDING: "Boarding",
  IN_TRANSIT: "In Transit",
  COMPLETED: "Completed",
  CANCELLED: "Cancelled",
};

// ── Models ────────────────────────────────────────────────────────────────────

export interface SeatDefinition {
  number: string;
  row: number;
  col: number;
  seatClass: SeatClass;
  window: boolean;
  ladies: boolean;
  reserved: boolean;
  booked?: boolean;
}

export interface RouteStop {
  name: string;
  lat?: number;
  lng?: number;
}

export interface BusOperator {
  id: string;
  partnerId: string;
  name: string;
  description?: string;
  operatingRegions: string[];
  baseRegion: string;
  country: string;
  contactNumber?: string;
  contactEmail?: string;
  gstNumber?: string;
  licenseNumber?: string;
  insuranceNumber?: string;
  currency: string;
  baseFare: number;
  perKmRate: number;
  weekendSurchargePercent: number;
  seasonalMultiplier: number;
  platformFeePercent: number;
  gstPercent: number;
  coverImageUrl?: string;
  status: PropertyStatus;
  featured: boolean;
  moderationNote?: string;
  busCount: number;
  routeCount: number;
  averageRating?: number;
  reviewCount: number;
  images: PropertyImage[];
  createdAt?: string;
  updatedAt?: string;
}

export interface BusOperatorSummary {
  id: string;
  name: string;
  baseRegion: string;
  thumbnailUrl?: string;
  featured: boolean;
  averageRating?: number;
  reviewCount: number;
  busTypes: BusType[];
  startingFare?: number;
  upcomingTrips: number;
}

export interface BusOperatorDetail {
  operator: BusOperator;
  routes: BusRoute[];
  fleet: Bus[];
}

export interface Bus {
  id: string;
  operatorId: string;
  name: string;
  registrationNumber: string;
  busType: BusType;
  capacity: number;
  amenities: string[];
  layoutType: SeatLayoutType;
  seats: SeatDefinition[];
  status: BusFleetStatus;
  visible: boolean;
  coverImageUrl?: string;
  images: PropertyImage[];
  createdAt?: string;
}

export interface BusRoute {
  id: string;
  operatorId: string;
  name?: string;
  origin: string;
  destination: string;
  originLat?: number;
  originLng?: number;
  destinationLat?: number;
  destinationLng?: number;
  intermediateStops: RouteStop[];
  distanceKm?: number;
  durationMinutes: number;
  frequency: RouteFrequency;
  active: boolean;
  createdAt?: string;
}

export interface BusTrip {
  id: string;
  routeId: string;
  busId: string;
  operatorId: string;
  operatorName?: string;
  routeName?: string;
  origin: string;
  destination: string;
  busName?: string;
  busType?: BusType;
  amenities?: string[];
  departureAt: string;
  arrivalAt: string;
  baseFare?: number;
  sleeperFare?: number;
  seaterFare?: number;
  totalSeats: number;
  availableSeats: number;
  status: BusTripStatus;
  recurringGroupId?: string;
  createdAt?: string;
}

export interface BusTripDetail {
  trip: BusTrip;
  seats: SeatDefinition[];
  bookedSeatNumbers: string[];
}

export interface SeatFareLine {
  seatNumber: string;
  amount: number;
}

export interface BusFareQuote {
  currency: string;
  baseFare: number;
  distanceFare: number;
  seatClassSurcharge: number;
  weekendSurcharge: number;
  seasonalSurcharge: number;
  fareSubtotal: number;
  couponCode?: string;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  total: number;
  seatLines: SeatFareLine[];
}

export interface BookedSeat {
  seatNumber: string;
  seatClass: SeatClass;
  passengerName?: string;
}

export interface BusBooking {
  id: string;
  tripId: string;
  operatorId: string;
  operatorName?: string;
  origin: string;
  destination: string;
  departureAt: string;
  arrivalAt: string;
  status: BusBookingStatus;
  boardingPoint?: string;
  droppingPoint?: string;
  passengerCount: number;
  currency: string;
  baseFare: number;
  distanceFare: number;
  seatClassSurcharge: number;
  weekendSurcharge: number;
  seasonalSurcharge: number;
  fareSubtotal: number;
  couponCode?: string;
  couponAmount: number;
  platformFee: number;
  taxAmount: number;
  totalAmount: number;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  seats: BookedSeat[];
  confirmedAt?: string;
  boardedAt?: string;
  completedAt?: string;
  cancelledAt?: string;
  createdAt?: string;
  refundId?: string;
  refundStatus?: string;
  refundAmount?: number | string;
  refundPolicyNote?: string;
}

export interface PopularRoute {
  origin: string;
  destination: string;
  tripCount: number;
  revenue: number;
}

export interface BusDashboard {
  revenue: number;
  revenueToday: number;
  tripsToday: number;
  completedTrips: number;
  cancelledTrips: number;
  occupancyPercent: number;
  cancellationRate: number;
  averageRating?: number;
  reviewCount: number;
  popularRoutes: PopularRoute[];
  upcomingTrips: BusTrip[];
  revenueSeries: { label: string; revenue: number; trips: number }[];
  recentReviews: PropertyReview[];
}

// ── Payloads ────────────────────────────────────────────────────────────────

export interface BusOperatorUpsertPayload {
  name: string;
  description?: string;
  operatingRegions?: string[];
  baseRegion: string;
  country?: string;
  contactNumber?: string;
  contactEmail?: string;
  gstNumber?: string;
  licenseNumber?: string;
  insuranceNumber?: string;
  currency?: string;
  baseFare?: number;
  perKmRate?: number;
  weekendSurchargePercent?: number;
  seasonalMultiplier?: number;
  platformFeePercent?: number;
  gstPercent?: number;
  coverImageUrl?: string;
}

export interface BusUpsertPayload {
  name: string;
  registrationNumber: string;
  busType?: BusType;
  capacity: number;
  amenities?: string[];
  layoutType?: SeatLayoutType;
  seats?: Omit<SeatDefinition, "booked">[];
  status?: BusFleetStatus;
  visible?: boolean;
  coverImageUrl?: string;
}

export interface BusRouteUpsertPayload {
  name?: string;
  origin: string;
  destination: string;
  originLat?: number;
  originLng?: number;
  destinationLat?: number;
  destinationLng?: number;
  intermediateStops?: RouteStop[];
  distanceKm?: number;
  durationMinutes?: number;
  frequency?: RouteFrequency;
  active?: boolean;
}

export interface RecurringTripPayload {
  daysOfWeek?: number[];
  departureTime?: string;
  untilDate?: string;
}

export interface BusTripUpsertPayload {
  routeId: string;
  busId: string;
  departureAt: string;
  arrivalAt: string;
  baseFare?: number;
  sleeperFare?: number;
  seaterFare?: number;
  recurring?: RecurringTripPayload;
}

export interface SeatSelectionPayload {
  seatNumber: string;
  seatClass?: SeatClass;
  passengerName?: string;
}

export interface BusFareQuotePayload {
  tripId: string;
  seats: SeatSelectionPayload[];
  couponCode?: string;
}

export interface BusBookingPayload {
  tripId: string;
  seats: SeatSelectionPayload[];
  boardingPoint?: string;
  droppingPoint?: string;
  couponCode?: string;
  guestName?: string;
  guestPhone?: string;
  notes?: string;
  idempotencyKey?: string;
}

export interface BusSearchParams {
  origin?: string;
  destination?: string;
  travelDate?: string;
  busType?: BusType;
  amenities?: string[];
  maxPrice?: number;
  departureAfter?: string;
  arrivalBefore?: string;
  minSeats?: number;
  sort?: string;
  page?: number;
  size?: number;
}

// ── Layout helpers ────────────────────────────────────────────────────────────

export function defaultSeatLayout(capacity: number, layoutType: SeatLayoutType = "TWO_BY_TWO"): Omit<SeatDefinition, "booked">[] {
  const cols = layoutType === "TWO_BY_ONE" ? 3 : 4;
  const rows = Math.ceil(capacity / cols);
  const seats: Omit<SeatDefinition, "booked">[] = [];
  let n = 1;
  for (let r = 1; r <= rows && n <= capacity; r++) {
    for (let c = 1; c <= cols && n <= capacity; c++) {
      seats.push({
        number: String(n),
        row: r,
        col: c,
        seatClass: layoutType === "SLEEPER" ? "SLEEPER" : "SEATER",
        window: c === 1 || c === cols,
        ladies: false,
        reserved: false,
      });
      n++;
    }
  }
  return seats;
}

// ── Public / guest ──────────────────────────────────────────────────────────

export async function searchBusTrips(params: BusSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BusTrip>>>("/api/v1/buses/search", { params });
  return data;
}

export async function searchBusOperators(params: BusSearchParams) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BusOperatorSummary>>>("/api/v1/buses/operators/search", { params });
  return data;
}

export async function getBusOperatorDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BusOperatorDetail>>(`/api/v1/buses/operators/${id}`);
  return data;
}

export async function getBusTripDetail(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BusTripDetail>>(`/api/v1/buses/trips/${id}`);
  return data;
}

export async function quoteBusFare(payload: BusFareQuotePayload) {
  const { data } = await bookingApi.post<ApiResponse<BusFareQuote>>("/api/v1/buses/quote", payload);
  return data;
}

export async function listBusReviews(operatorId: string, page = 0, size = 10) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/buses/operators/${operatorId}/reviews`, {
    params: { page, size },
  });
  return data;
}

// ── Guest bookings ──────────────────────────────────────────────────────────

export async function createBusBooking(payload: BusBookingPayload) {
  const { data } = await bookingApi.post<ApiResponse<BusBooking>>("/api/v1/bus-bookings", payload);
  return data;
}

export async function myBusBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BusBooking>>>("/api/v1/bus-bookings/mine", {
    params: { page, size },
  });
  return data;
}

export async function cancelMyBusBooking(id: string, reason?: string) {
  const { data } = await bookingApi.post<ApiResponse<BusBooking>>(`/api/v1/bus-bookings/${id}/cancel`, null, {
    params: reason ? { reason } : undefined,
  });
  return data;
}

export async function reviewBusOperator(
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
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(`/api/v1/bus-reviews/operators/${operatorId}`, payload);
  return data;
}

// ── Partner: operators ────────────────────────────────────────────────────────

export async function listMyBuses() {
  const { data } = await bookingApi.get<ApiResponse<BusOperator[]>>("/api/v1/partner/buses");
  return data;
}

export async function getMyBusOperator(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BusOperator>>(`/api/v1/partner/buses/${id}`);
  return data;
}

export async function createBusOperator(payload: BusOperatorUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<BusOperator>>("/api/v1/partner/buses", payload);
  return data;
}

export async function updateBusOperator(id: string, payload: BusOperatorUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<BusOperator>>(`/api/v1/partner/buses/${id}`, payload);
  return data;
}

export async function deleteBusOperator(id: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/buses/${id}`);
  return data;
}

export async function setBusOperatorStatus(id: string, status: PropertyStatus) {
  const { data } = await bookingApi.patch<ApiResponse<BusOperator>>(`/api/v1/partner/buses/${id}/status`, { status });
  return data;
}

export async function busDashboard() {
  const { data } = await bookingApi.get<ApiResponse<BusDashboard>>("/api/v1/partner/buses/dashboard");
  return data;
}

// ── Partner: operator images ────────────────────────────────────────────────

export async function listBusOperatorImages(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<PropertyImage[]>>(`/api/v1/partner/buses/${operatorId}/images`);
  return data;
}

export async function uploadBusOperatorImage(operatorId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(`/api/v1/partner/buses/${operatorId}/images`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function deleteBusOperatorImage(operatorId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/buses/${operatorId}/images/${imageId}`);
  return data;
}

// ── Partner: fleet ──────────────────────────────────────────────────────────

export async function listFleet(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<Bus[]>>(`/api/v1/partner/buses/${operatorId}/fleet`);
  return data;
}

export async function createBus(operatorId: string, payload: BusUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<Bus>>(`/api/v1/partner/buses/${operatorId}/fleet`, payload);
  return data;
}

export async function updateBus(operatorId: string, busId: string, payload: BusUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<Bus>>(`/api/v1/partner/buses/${operatorId}/fleet/${busId}`, payload);
  return data;
}

export async function deleteBus(operatorId: string, busId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/buses/${operatorId}/fleet/${busId}`);
  return data;
}

export async function uploadBusImage(operatorId: string, busId: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  const { data } = await bookingApi.post<ApiResponse<PropertyImage>>(
    `/api/v1/partner/buses/${operatorId}/fleet/${busId}/images`,
    form,
    { headers: { "Content-Type": "multipart/form-data" } }
  );
  return data;
}

export async function deleteBusImage(operatorId: string, busId: string, imageId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(
    `/api/v1/partner/buses/${operatorId}/fleet/${busId}/images/${imageId}`
  );
  return data;
}

// ── Partner: routes ─────────────────────────────────────────────────────────

export async function listRoutes(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<BusRoute[]>>(`/api/v1/partner/buses/${operatorId}/routes`);
  return data;
}

export async function createRoute(operatorId: string, payload: BusRouteUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<BusRoute>>(`/api/v1/partner/buses/${operatorId}/routes`, payload);
  return data;
}

export async function updateRoute(operatorId: string, routeId: string, payload: BusRouteUpsertPayload) {
  const { data } = await bookingApi.put<ApiResponse<BusRoute>>(`/api/v1/partner/buses/${operatorId}/routes/${routeId}`, payload);
  return data;
}

export async function deleteRoute(operatorId: string, routeId: string) {
  const { data } = await bookingApi.delete<ApiResponse<null>>(`/api/v1/partner/buses/${operatorId}/routes/${routeId}`);
  return data;
}

// ── Partner: trips ──────────────────────────────────────────────────────────

export async function listTrips(operatorId: string) {
  const { data } = await bookingApi.get<ApiResponse<BusTrip[]>>(`/api/v1/partner/buses/${operatorId}/trips`);
  return data;
}

export async function createTrips(operatorId: string, payload: BusTripUpsertPayload) {
  const { data } = await bookingApi.post<ApiResponse<BusTrip[]>>(`/api/v1/partner/buses/${operatorId}/trips`, payload);
  return data;
}

export interface BusTripCancellationResult {
  trip: BusTrip;
  bookingsFound: number;
  bookingsCancelled: number;
  alreadyCancelled: number;
  refundsInitiated: number;
  refundsConfirmed: number;
  refundsPending: number;
  refundsFailedOrReview: number;
  failures: number;
  message?: string;
}

export async function cancelTrip(operatorId: string, tripId: string) {
  const { data } = await bookingApi.post<ApiResponse<BusTripCancellationResult>>(
    `/api/v1/partner/buses/${operatorId}/trips/${tripId}/cancel`,
    {},
  );
  return data;
}

// ── Partner: bookings ───────────────────────────────────────────────────────

export async function partnerBusBookings(page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BusBooking>>>("/api/v1/partner/bus-bookings", {
    params: { page, size },
  });
  return data;
}

export async function boardBusBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<BusBooking>>(`/api/v1/partner/bus-bookings/${id}/board`, {});
  return data;
}

export async function completeBusBooking(id: string) {
  const { data } = await bookingApi.post<ApiResponse<BusBooking>>(`/api/v1/partner/bus-bookings/${id}/complete`, {});
  return data;
}

// ── Partner: reviews ────────────────────────────────────────────────────────

export async function listPartnerBusReviews(operatorId: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(
    `/api/v1/partner/buses/${operatorId}/reviews`,
    { params: { page, size } }
  );
  return data;
}

export async function replyToBusReview(reviewId: string, reply: string) {
  const { data } = await bookingApi.post<ApiResponse<PropertyReview>>(
    `/api/v1/partner/bus-reviews/${reviewId}/reply`,
    JSON.stringify(reply),
    { headers: { "Content-Type": "application/json" } }
  );
  return data;
}

// ── Admin ─────────────────────────────────────────────────────────────────────

export async function adminListBuses(status: PropertyStatus | undefined, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<BusOperator>>>("/api/v1/admin/buses", {
    params: { status, page, size },
  });
  return data;
}

export async function adminGetBusOperator(id: string) {
  const { data } = await bookingApi.get<ApiResponse<BusOperator>>(`/api/v1/admin/buses/${id}`);
  return data;
}

export async function adminApproveBus(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<BusOperator>>(`/api/v1/admin/buses/${id}/approve`, { note });
  return data;
}

export async function adminRejectBus(id: string, note: string) {
  const { data } = await bookingApi.post<ApiResponse<BusOperator>>(`/api/v1/admin/buses/${id}/reject`, { note });
  return data;
}

export async function adminSuspendBus(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<BusOperator>>(`/api/v1/admin/buses/${id}/suspend`, { note });
  return data;
}

export async function adminRestoreBus(id: string, note?: string) {
  const { data } = await bookingApi.post<ApiResponse<BusOperator>>(`/api/v1/admin/buses/${id}/restore`, { note });
  return data;
}

export async function adminBusReviews(id: string, page = 0, size = 20) {
  const { data } = await bookingApi.get<ApiResponse<HotelPage<PropertyReview>>>(`/api/v1/admin/buses/${id}/reviews`, {
    params: { page, size },
  });
  return data;
}
