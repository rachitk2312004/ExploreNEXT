import type { TransportType } from "@/lib/api/trips";

export interface TransportOption {
  value: TransportType;
  label: string;
  emoji: string;
  costRange: string;
}

export const TRANSPORT_OPTIONS: TransportOption[] = [
  { value: "FLIGHT", label: "Flight", emoji: "✈️", costRange: "₹3,000 – ₹15,000" },
  { value: "TRAIN", label: "Train", emoji: "🚂", costRange: "₹500 – ₹4,000" },
  { value: "BUS", label: "Bus", emoji: "🚌", costRange: "₹300 – ₹2,500" },
  { value: "TAXI", label: "Taxi", emoji: "🚕", costRange: "₹800 – ₹5,000" },
  { value: "PERSONAL_VEHICLE", label: "Self Drive", emoji: "🚗", costRange: "₹1,200 – ₹6,000" },
  { value: "BIKE_RENTAL", label: "Bike Rental", emoji: "🚲", costRange: "₹400 – ₹1,800" },
  { value: "CAR_RENTAL", label: "Car Rental", emoji: "🚙", costRange: "₹2,000 – ₹8,000" },
];

export const BUDGET_STYLE_OPTIONS = [
  { value: "LOW" as const, label: "Budget", desc: "Maximize savings" },
  { value: "MEDIUM" as const, label: "Balanced", desc: "Best value mix" },
  { value: "LUXURY" as const, label: "Comfort", desc: "Premium experiences" },
];

export const AI_GENERATION_STEPS = [
  "Analyzing routes…",
  "Optimizing budget…",
  "Checking weather…",
  "Building itinerary…",
];
