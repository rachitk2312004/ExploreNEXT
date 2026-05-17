import {
  Sparkles,
  Wallet,
  Shield,
  Map,
  CloudRain,
  MessageCircle,
  BadgeCheck,
  Calendar,
  type LucideIcon,
} from "lucide-react";

export const PREMIUM_PRICE = 499;

export interface PlanFeature {
  id: string;
  name: string;
  description: string;
  icon: LucideIcon;
  free: boolean | "limited";
  premium: boolean;
}

export const PLAN_FEATURES: PlanFeature[] = [
  { id: "discover", name: "Discover places", description: "Browse destinations & categories", icon: Map, free: true, premium: true },
  { id: "feed", name: "Community feed", description: "Share & explore travel stories", icon: MessageCircle, free: true, premium: true },
  { id: "drafts", name: "Basic trip drafts", description: "Save rough itinerary ideas", icon: Calendar, free: true, premium: true },
  { id: "ai", name: "AI trip planner", description: "Full day-wise intelligent itineraries", icon: Sparkles, free: false, premium: true },
  { id: "budget", name: "Budget optimizer", description: "Cost breakdown & savings tips", icon: Wallet, free: false, premium: true },
  { id: "weather", name: "Weather intelligence", description: "Forecasts woven into your plan", icon: CloudRain, free: false, premium: true },
  { id: "bookings", name: "Priority bookings", description: "Hold stays with protection", icon: BadgeCheck, free: false, premium: true },
  { id: "emergency", name: "Emergency support", description: "Nearby help when you need it", icon: Shield, free: false, premium: true },
  {
    id: "submit-places",
    name: "Suggest places",
    description: "Add hidden gems for the community",
    icon: Map,
    free: false,
    premium: true,
  },
];

export const FREE_INCLUDES = PLAN_FEATURES.filter((f) => f.free === true).map((f) => f.name);
export const PREMIUM_INCLUDES = PLAN_FEATURES.filter((f) => f.premium).map((f) => f.name);
