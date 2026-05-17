/** Cinematic hero images (picsum — reliable hotlinking, no ORB blocks). */
const img = (seed: string) => `https://picsum.photos/seed/explorenext-${seed}/2400/1600`;

export const CINEMATIC_DESTINATIONS = [
  {
    image: img("santorini"),
    title: "Santorini",
    country: "Greece",
    tag: "Trending",
  },
  {
    image: img("alps"),
    title: "Swiss Alps",
    country: "Switzerland",
    tag: "Adventure",
  },
  {
    image: img("bali"),
    title: "Bali",
    country: "Indonesia",
    tag: "Tropical",
  },
  {
    image: img("kyoto"),
    title: "Kyoto",
    country: "Japan",
    tag: "Culture",
  },
  {
    image: img("manali"),
    title: "Manali",
    country: "India",
    tag: "Mountains",
  },
] as const;

export const TRAVEL_QUOTES = [
  {
    text: "The world is a book, and those who do not travel read only one page.",
    author: "Saint Augustine",
  },
  {
    text: "Travel is the only thing you buy that makes you richer.",
    author: "Anonymous",
  },
  {
    text: "Adventure awaits those who dare to explore.",
    author: "Explore Next",
  },
] as const;
