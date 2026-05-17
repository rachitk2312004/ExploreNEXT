import type { PartnerType } from "../lib/api/bookings";

export const PARTNER_TYPE_OPTIONS: {
  value: PartnerType;
  label: string;
  emoji: string;
  desc: string;
}[] = [
  { value: "HOTEL_OWNER", label: "Hotel", emoji: "🏨", desc: "Rooms & suites" },
  { value: "HOSTEL_OWNER", label: "Hostel", emoji: "🛏️", desc: "Beds & dorms" },
  { value: "LOCAL_HOUSE_OWNER", label: "Local Stay", emoji: "🏠", desc: "Homestays" },
  { value: "TAXI_OWNER", label: "Taxi", emoji: "🚕", desc: "City rides" },
  { value: "BUS_OWNER", label: "Bus Operator", emoji: "🚌", desc: "Intercity routes" },
  { value: "BIKE_RENTAL_OWNER", label: "Bike Rental", emoji: "🚲", desc: "Two-wheelers" },
  { value: "CAR_RENTAL_OWNER", label: "Car Rental", emoji: "🚗", desc: "Self-drive fleet" },
];

export const STAY_PARTNER_TYPES: PartnerType[] = [
  "HOTEL_OWNER",
  "HOSTEL_OWNER",
  "LOCAL_HOUSE_OWNER",
];

export const VEHICLE_PARTNER_TYPES: PartnerType[] = [
  "TAXI_OWNER",
  "BIKE_RENTAL_OWNER",
  "CAR_RENTAL_OWNER",
];

export const ONBOARD_STEP_LABELS = ["Business Type", "Business Details", "Documents", "Review"];

export const INDIAN_STATES = [
  "Himachal Pradesh",
  "Uttarakhand",
  "Rajasthan",
  "Goa",
  "Kerala",
  "Maharashtra",
  "Delhi",
  "Karnataka",
];

export const PARTNER_CITIES = ["Manali", "Goa", "Jaipur", "Munnar", "Rishikesh", "Leh", "Shimla"];

export const ROOM_TYPES = ["Single", "Double", "Suite", "Dormitory"] as const;

export const AMENITY_CHIPS = [
  "WiFi",
  "AC",
  "TV",
  "Hot Water",
  "Geyser",
  "Parking",
  "Breakfast",
  "Mountain View",
] as const;

export const VEHICLE_STATUSES = ["AVAILABLE", "ON_TRIP", "MAINTENANCE"] as const;

export type VehicleUiStatus = (typeof VEHICLE_STATUSES)[number];

export function partnerTypeLabel(type: string): string {
  return PARTNER_TYPE_OPTIONS.find((p) => p.value === type)?.label ?? type.replace(/_/g, " ");
}

export function inventoryTypeForPartner(type: PartnerType): string {
  switch (type) {
    case "HOSTEL_OWNER":
      return "HOSTEL_BED";
    case "LOCAL_HOUSE_OWNER":
      return "LOCAL_HOUSE";
    case "TAXI_OWNER":
      return "TAXI_RIDE";
    case "BUS_OWNER":
      return "BUS_SEAT";
    case "BIKE_RENTAL_OWNER":
      return "BIKE_RENTAL";
    case "CAR_RENTAL_OWNER":
      return "CAR_RENTAL";
    default:
      return "HOTEL_ROOM";
  }
}

export function isStayPartner(type: string): boolean {
  return STAY_PARTNER_TYPES.includes(type as PartnerType);
}

export function isVehiclePartner(type: string): boolean {
  return VEHICLE_PARTNER_TYPES.includes(type as PartnerType);
}

export function isBusPartner(type: string): boolean {
  return type === "BUS_OWNER";
}

export function isPartnerRole(roles?: string[]): boolean {
  return roles?.includes("PARTNER") ?? false;
}

export function isAdminRole(roles?: string[]): boolean {
  return roles?.includes("ADMIN") ?? false;
}
