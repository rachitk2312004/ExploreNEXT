import {
  Sparkles,
  Wallet,
  Map,
  MessageCircle,
  Calendar,
  Bookmark,
  Star,
  Hotel,
  Bus,
  Search,
  Headphones,
  MapPinned,
  type LucideIcon,
} from "lucide-react";

export const PREMIUM_PRICE = 499;
export const FREE_SAVED_TRIPS_LIMIT = 3;

export interface PlanFeature {
  id: string;
  name: string;
  description: string;
  icon: LucideIcon;
  free: boolean | "limited";
  premium: boolean;
}

/** Single source of truth for Free vs Premium marketing and onboarding copy. */
export const PLAN_FEATURES: PlanFeature[] = [
  { id: "discover", name: "Discover places", description: "Browse destinations and categories", icon: Map, free: true, premium: true },
  { id: "feed", name: "Community feed", description: "Share and explore travel stories", icon: MessageCircle, free: true, premium: true },
  { id: "save-places", name: "Save places", description: "Bookmark spots for later", icon: Bookmark, free: true, premium: true },
  { id: "reviews", name: "Write and view reviews", description: "Share experiences on places you visit", icon: Star, free: true, premium: true },
  { id: "profile", name: "Manage profile and preferences", description: "Personal details and travel interests", icon: MapPinned, free: true, premium: true },
  {
    id: "accommodation-search",
    name: "Search hotels, hostels, and homestays",
    description: "Basic search and booking",
    icon: Hotel,
    free: true,
    premium: true,
  },
  {
    id: "transport-browse",
    name: "Browse taxi, bus, bike, and car rentals",
    description: "Compare transport options",
    icon: Bus,
    free: true,
    premium: true,
  },
  { id: "bookings", name: "Manage bookings", description: "View and manage all reservations", icon: Calendar, free: true, premium: true },
  {
    id: "manual-trips",
    name: "Basic manual trip creation",
    description: `Up to ${FREE_SAVED_TRIPS_LIMIT} saved trips on Free`,
    icon: Calendar,
    free: "limited",
    premium: true,
  },
  { id: "ai-planner", name: "Smart trip planner", description: "Natural-language planning with AI-assisted intent", icon: Sparkles, free: false, premium: true },
  { id: "ai-itinerary", name: "Day-by-day itineraries", description: "Structured plans from your destinations and listings", icon: Sparkles, free: false, premium: true },
  { id: "budget", name: "Budget breakdown", description: "Estimated cost split and contingency buffer", icon: Wallet, free: false, premium: true },
  {
    id: "ai-recs",
    name: "Personalized travel recommendations",
    description: "Ranked stays and transport from live inventory",
    icon: Sparkles,
    free: false,
    premium: true,
  },
  {
    id: "smart-stays",
    name: "Smart accommodation recommendations",
    description: "Inventory-ranked stays matched to your plan",
    icon: Hotel,
    free: false,
    premium: true,
  },
  { id: "trip-opt", name: "Trip refinement", description: "Adjust budget, destination, and stay preferences", icon: Sparkles, free: false, premium: true },
  {
    id: "unlimited-trips",
    name: "Unlimited saved trips",
    description: "No cap on manual trip drafts",
    icon: Calendar,
    free: false,
    premium: true,
  },
  {
    id: "advanced-search",
    name: "Advanced search and filtering",
    description: "Price, stars, amenities, and sort options",
    icon: Search,
    free: false,
    premium: true,
  },
  { id: "priority-support", name: "Priority support", description: "Faster help when you need it", icon: Headphones, free: false, premium: true },
  {
    id: "submit-places",
    name: "Suggest places",
    description: "Add hidden gems for the community",
    icon: MapPinned,
    free: false,
    premium: true,
  },
];

export const FREE_INCLUDES = PLAN_FEATURES.filter((f) => f.free === true || f.free === "limited").map((f) => f.name);
export const PREMIUM_INCLUDES = PLAN_FEATURES.filter((f) => f.premium).map((f) => f.name);
