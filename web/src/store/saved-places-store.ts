import { create } from "zustand";
import { persist } from "zustand/middleware";

export interface SavedPlace {
  slug: string;
  name: string;
  city: string;
  state?: string;
  image?: string;
  rating: number;
  totalReviews: number;
  category?: string;
  verified: boolean;
  savedAt: number; // timestamp
}

interface SavedPlacesState {
  places: SavedPlace[];
  save: (place: SavedPlace) => void;
  unsave: (slug: string) => void;
  isSaved: (slug: string) => boolean;
  toggle: (place: SavedPlace) => void;
}

export const useSavedPlacesStore = create<SavedPlacesState>()(
  persist(
    (set, get) => ({
      places: [],

      save: (place) =>
        set((s) => ({
          places: s.places.some((p) => p.slug === place.slug)
            ? s.places
            : [{ ...place, savedAt: Date.now() }, ...s.places],
        })),

      unsave: (slug) =>
        set((s) => ({ places: s.places.filter((p) => p.slug !== slug) })),

      isSaved: (slug) => get().places.some((p) => p.slug === slug),

      toggle: (place) => {
        const { isSaved, save, unsave } = get();
        if (isSaved(place.slug)) {
          unsave(place.slug);
        } else {
          save(place);
        }
      },
    }),
    {
      name: "explorenext-saved-places",
    }
  )
);
