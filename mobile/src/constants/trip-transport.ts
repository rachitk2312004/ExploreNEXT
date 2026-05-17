import type { BudgetType, TransportType } from "../lib/api/trips";

export const TRANSPORT_OPTIONS: {
  value: TransportType;
  label: string;
  emoji: string;
  costRange: string;
}[] = [
  { value: "FLIGHT", label: "Flight", emoji: "✈️", costRange: "₹2,000–5,000" },
  { value: "TRAIN", label: "Train", emoji: "🚂", costRange: "₹500–4,000" },
  { value: "BUS", label: "Bus", emoji: "🚌", costRange: "₹300–2,500" },
  { value: "TAXI", label: "Taxi", emoji: "🚕", costRange: "₹800–5,000" },
  { value: "PERSONAL_VEHICLE", label: "Self Drive", emoji: "🚗", costRange: "₹1,200–6,000" },
  { value: "BIKE_RENTAL", label: "Bike", emoji: "🚲", costRange: "₹400–1,800" },
  { value: "CAR_RENTAL", label: "Car Rental", emoji: "🚙", costRange: "₹2,000–8,000" },
];

export const COMFORT_OPTIONS: {
  value: BudgetType;
  label: string;
  emoji: string;
  desc: string;
}[] = [
  { value: "LOW", label: "Budget", emoji: "💰", desc: "Basic stays, shared transport" },
  { value: "MEDIUM", label: "Balanced", emoji: "⚖️", desc: "Mid-range comfort" },
  { value: "LUXURY", label: "Comfort", emoji: "✨", desc: "Premium hotels, private transport" },
];

export const AI_GENERATION_STEPS = [
  "Analyzing your destination...",
  "Finding the best places...",
  "Optimizing your route...",
  "Checking weather forecast...",
  "Building your itinerary...",
];

export const POPULAR_DESTINATIONS = [
  { city: "Manali", state: "Himachal Pradesh" },
  { city: "Goa", state: "Goa" },
  { city: "Jaipur", state: "Rajasthan" },
  { city: "Munnar", state: "Kerala" },
  { city: "Rishikesh", state: "Uttarakhand" },
  { city: "Leh", state: "Ladakh" },
];

export const PREFERENCE_OPTIONS = [
  { slug: "temples", label: "Temples", emoji: "🛕" },
  { slug: "treks", label: "Trekking", emoji: "🥾" },
  { slug: "snow-activities", label: "Snow", emoji: "❄️" },
  { slug: "cafes", label: "Cafes", emoji: "☕" },
  { slug: "beaches", label: "Beaches", emoji: "🏖️" },
];
