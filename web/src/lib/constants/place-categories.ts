import {
  Waves,
  Mountain,
  Landmark,
  Snowflake,
  Coffee,
  ShoppingBag,
  Footprints,
  Castle,
  Droplets,
  Building2,
  TreePine,
  Sun,
  Tent,
  type LucideIcon,
} from "lucide-react";

export interface CategoryUi {
  slug: string;
  label: string;
  emoji: string;
  icon: LucideIcon;
  image: string;
}

const IMG = (seed: string) => `https://picsum.photos/seed/explorenext-cat-${seed}/600/400`;

/** Default UI metadata; slugs are matched case-insensitively to API category slugs. */
export const CATEGORY_UI: CategoryUi[] = [
  { slug: "lakes", label: "Lakes", emoji: "💧", icon: Droplets, image: IMG("lakes") },
  { slug: "beaches", label: "Beaches", emoji: "🏖️", icon: Waves, image: IMG("beaches") },
  { slug: "mountains", label: "Mountains", emoji: "⛰️", icon: Mountain, image: IMG("mountains") },
  { slug: "temples", label: "Temples", emoji: "🛕", icon: Landmark, image: IMG("temples") },
  { slug: "treks", label: "Treks", emoji: "🥾", icon: Footprints, image: IMG("treks") },
  { slug: "cafes", label: "Cafes", emoji: "☕", icon: Coffee, image: IMG("cafes") },
  { slug: "desert", label: "Desert", emoji: "🏜️", icon: Sun, image: IMG("desert") },
  { slug: "malls", label: "Malls", emoji: "🛍️", icon: ShoppingBag, image: IMG("malls") },
  { slug: "wildlife", label: "Wildlife", emoji: "🦌", icon: TreePine, image: IMG("wildlife") },
  { slug: "historical", label: "Historical", emoji: "🏛️", icon: Castle, image: IMG("historical") },
  { slug: "snow", label: "Snow", emoji: "❄️", icon: Snowflake, image: IMG("snow") },
  { slug: "camping", label: "Camping", emoji: "⛺", icon: Tent, image: IMG("camping") },
  { slug: "museums", label: "Museums", emoji: "🖼️", icon: Building2, image: IMG("museums") },
];

export function getCategoryUi(slug: string): CategoryUi {
  const key = slug.toLowerCase().replace(/_/g, "-");
  return (
    CATEGORY_UI.find((c) => c.slug === key || key.includes(c.slug)) ?? {
      slug,
      label: slug.replace(/-/g, " ").replace(/\b\w/g, (c) => c.toUpperCase()),
      emoji: "📍",
      icon: Landmark,
      image: IMG("default"),
    }
  );
}

export const POPULAR_DESTINATIONS = [
  { city: "Manali", state: "Himachal Pradesh", thumb: IMG("manali") },
  { city: "Goa", state: "Goa", thumb: IMG("goa") },
  { city: "Jaipur", state: "Rajasthan", thumb: IMG("jaipur") },
  { city: "Munnar", state: "Kerala", thumb: IMG("munnar") },
  { city: "Rishikesh", state: "Uttarakhand", thumb: IMG("rishikesh") },
  { city: "Udaipur", state: "Rajasthan", thumb: IMG("udaipur") },
  { city: "Leh", state: "Ladakh", thumb: IMG("leh") },
  { city: "Shimla", state: "Himachal Pradesh", thumb: IMG("shimla") },
];
