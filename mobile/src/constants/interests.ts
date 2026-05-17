import type { TravelInterest } from "../lib/api/users";

export const INTEREST_CHIPS: {
  id: TravelInterest;
  emoji: string;
  label: string;
}[] = [
  { id: "BEACHES", emoji: "🏖️", label: "Beaches" },
  { id: "MOUNTAINS", emoji: "🏔️", label: "Mountains" },
  { id: "TEMPLES", emoji: "🛕", label: "Temples" },
  { id: "ADVENTURE", emoji: "🧗", label: "Adventure" },
  { id: "WILDLIFE", emoji: "🦁", label: "Wildlife" },
  { id: "SNOW", emoji: "❄️", label: "Snow" },
  { id: "CAFES", emoji: "☕", label: "Cafes" },
  { id: "MARKETS", emoji: "🛍️", label: "Markets" },
  { id: "TREKKING", emoji: "🥾", label: "Trekking" },
  { id: "HISTORICAL_PLACES", emoji: "🏛️", label: "Historical" },
  { id: "WATERFALLS", emoji: "🌊", label: "Waterfalls" },
  { id: "MUSEUMS", emoji: "🎢", label: "Museums" },
  { id: "CAMPING", emoji: "🏕️", label: "Camping" },
  { id: "DESERT", emoji: "🏜️", label: "Desert" },
];
