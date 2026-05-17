export type CategoryUi = {
  slug: string;
  label: string;
  emoji: string;
  image: string;
};

const IMG = (id: string) =>
  `https://images.unsplash.com/${id}?auto=format&fit=crop&w=600&q=80`;

export const CATEGORY_UI: CategoryUi[] = [
  { slug: "lakes", label: "Lakes", emoji: "💧", image: IMG("photo-1439066615861-d1af74d74000") },
  { slug: "beaches", label: "Beaches", emoji: "🏖️", image: IMG("photo-1507525428034-b723cf961d3e") },
  { slug: "mountains", label: "Mountains", emoji: "⛰️", image: IMG("photo-1464822759023-fed622ff2c3b") },
  { slug: "temples", label: "Temples", emoji: "🛕", image: IMG("photo-1587595431973-160d0d94add1") },
  { slug: "treks", label: "Treks", emoji: "🥾", image: IMG("photo-1551632811-561732c08688") },
  { slug: "cafes", label: "Cafes", emoji: "☕", image: IMG("photo-1495474472287-4d71bcdd2085") },
  { slug: "desert", label: "Desert", emoji: "🏜️", image: IMG("photo-1509316785289-025f5b846b8e") },
  { slug: "malls", label: "Malls", emoji: "🛍️", image: IMG("photo-1441986300917-64674bd600d8") },
  { slug: "wildlife", label: "Wildlife", emoji: "🦌", image: IMG("photo-1437622368342-7a3fd73b4905") },
  { slug: "historical", label: "Historical", emoji: "🏛️", image: IMG("photo-1515542622106-78e7d27eafad") },
  { slug: "snow", label: "Snow", emoji: "❄️", image: IMG("photo-1551524164-6cf77e7bf3e2") },
  { slug: "forts", label: "Forts", emoji: "🏰", image: IMG("photo-1524492412937-d050f4afc1c2") },
  { slug: "camping", label: "Camping", emoji: "⛺", image: IMG("photo-1478131143081-25f6a660a2ff") },
];

export function getCategoryUi(slug: string): CategoryUi {
  const key = slug.toLowerCase().replace(/_/g, "-");
  return (
    CATEGORY_UI.find((c) => c.slug === key || key.includes(c.slug)) ?? {
      slug: key,
      label: slug.replace(/-/g, " ").replace(/\b\w/g, (c) => c.toUpperCase()),
      emoji: "📍",
      image: IMG("photo-1469854523086-cc02fe5d8800"),
    }
  );
}

export const DEFAULT_CITY = "Manali";

export function formatReviewCount(n: number): string {
  if (n >= 1000) return `${(n / 1000).toFixed(1)}k`;
  return String(n);
}

export function formatOpening(time?: string): string {
  if (!time) return "—";
  const [h, m] = time.split(":");
  const hour = parseInt(h ?? "0", 10);
  const ampm = hour >= 12 ? "PM" : "AM";
  const h12 = hour % 12 || 12;
  return `${h12}:${m ?? "00"} ${ampm}`;
}
