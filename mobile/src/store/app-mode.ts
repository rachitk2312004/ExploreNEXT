import { create } from "zustand";
import { storage } from "../lib/mmkv";

export type AppMode = "traveler" | "partner" | "admin";

const KEY = "app:mode";

interface AppModeState {
  mode: AppMode;
  setMode: (mode: AppMode) => void;
  hydrate: () => void;
}

export const useAppMode = create<AppModeState>((set) => ({
  mode: "traveler",
  setMode: (mode) => {
    storage.set(KEY, mode);
    set({ mode });
  },
  hydrate: () => {
    const saved = storage.getString(KEY) as AppMode | undefined;
    if (saved === "traveler" || saved === "partner" || saved === "admin") {
      set({ mode: saved });
    }
  },
}));
