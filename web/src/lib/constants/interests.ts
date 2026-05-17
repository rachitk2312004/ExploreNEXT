import type { TravelInterest } from "@/lib/types";
import {
  Waves,
  Mountain,
  Landmark,
  Zap,
  Bird,
  Snowflake,
  Coffee,
  ShoppingBag,
  Footprints,
  Castle,
  Droplets,
  Building2,
  TreePine,
  Moon,
  Church,
  type LucideIcon,
} from "lucide-react";

export const INTEREST_META: Record<
  TravelInterest,
  { label: string; icon: LucideIcon }
> = {
  BEACHES: { label: "Beaches", icon: Waves },
  MOUNTAINS: { label: "Mountains", icon: Mountain },
  TEMPLES: { label: "Temples", icon: Church },
  ADVENTURE: { label: "Adventure", icon: Zap },
  WILDLIFE: { label: "Wildlife", icon: Bird },
  SNOW: { label: "Snow", icon: Snowflake },
  CAFES: { label: "Cafes", icon: Coffee },
  MARKETS: { label: "Markets", icon: ShoppingBag },
  TREKKING: { label: "Trekking", icon: Footprints },
  HISTORICAL_PLACES: { label: "Historical", icon: Castle },
  LAKES: { label: "Lakes", icon: Droplets },
  MUSEUMS: { label: "Museums", icon: Building2 },
  WATERFALLS: { label: "Waterfalls", icon: TreePine },
  NIGHTLIFE: { label: "Nightlife", icon: Moon },
  RELIGIOUS_PLACES: { label: "Religious", icon: Landmark },
};
