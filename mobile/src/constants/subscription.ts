export const PREMIUM_PRICE = 499;
export const FREE_SAVED_TRIPS_LIMIT = 3;

export const FREE_FEATURES = [
  { text: "Explore places", included: true },
  { text: "Community feed & reviews", included: true },
  { text: "Basic hotel & transport search", included: true },
  { text: `Manual trips (up to ${FREE_SAVED_TRIPS_LIMIT})`, included: true },
  { text: "Smart trip planner", included: false },
  { text: "Itineraries & budget breakdown", included: false },
  { text: "Advanced hotel filters", included: false },
  { text: "Emergency support", included: false },
] as const;

export const PREMIUM_FEATURES = [
  "Everything in Free",
  "Smart trip planner (AI-assisted intent)",
  "Day-by-day itineraries & budget breakdown",
  "Unlimited saved trips",
  "Advanced search & filtering",
  "Emergency support",
  "Priority support",
  "Suggest places",
] as const;
