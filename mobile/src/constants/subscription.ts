export const FREE_FEATURES = [
  { text: "Explore places", included: true },
  { text: "View categories", included: true },
  { text: "Social feed", included: true },
  { text: "Booking system", included: false },
  { text: "AI trip planner", included: false },
  { text: "Budget optimizer", included: false },
  { text: "Emergency support", included: false },
] as const;

export const PREMIUM_FEATURES = [
  "Everything in Free",
  "AI itinerary planner",
  "Budget optimizer",
  "Smart route engine",
  "Stay & transport booking",
  "Weather alerts",
  "Emergency support",
  "Verified reviews",
] as const;

export const PREMIUM_PRICE = 299;
