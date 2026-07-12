import AsyncStorage from "@react-native-async-storage/async-storage";
import { create } from "zustand";
import { createJSONStorage, persist } from "zustand/middleware";
import { DEFAULT_CITY } from "../constants/place-categories";

interface PlacesState {
  city: string;
  savedSlugs: string[];
  setCity: (city: string) => void;
  toggleSaved: (slug: string) => void;
  isSaved: (slug: string) => boolean;
}

export const usePlacesStore = create<PlacesState>()(
  persist(
    (set, get) => ({
      city: DEFAULT_CITY,
      savedSlugs: [],
      setCity: (city) => set({ city }),
      toggleSaved: (slug) =>
        set((s) => ({
          savedSlugs: s.savedSlugs.includes(slug)
            ? s.savedSlugs.filter((x) => x !== slug)
            : [...s.savedSlugs, slug],
        })),
      isSaved: (slug) => get().savedSlugs.includes(slug),
    }),
    {
      name: "explorenext-places",
      storage: createJSONStorage(() => AsyncStorage),
      partialize: (s) => ({ city: s.city, savedSlugs: s.savedSlugs }),
    }
  )
);
