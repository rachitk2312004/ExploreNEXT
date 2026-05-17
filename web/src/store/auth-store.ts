"use client";

import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { User } from "@/lib/types";
import { loadTokensFromStorage, setTokens } from "@/lib/api/client";

interface AuthState {
  user: User | null;
  isAuthenticated: boolean;
  isHydrated: boolean;
  setUser: (user: User | null) => void;
  setSession: (access: string, refresh: string, user: User) => void;
  clearSession: () => void;
  hydrate: () => void;
  hasRole: (role: string) => boolean;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      user: null,
      isAuthenticated: false,
      isHydrated: false,
      setUser: (user) => set({ user, isAuthenticated: !!user }),
      setSession: (access, refresh, user) => {
        setTokens(access, refresh);
        set({ user, isAuthenticated: true });
      },
      clearSession: () => {
        setTokens(null, null);
        set({ user: null, isAuthenticated: false });
      },
      hydrate: () => {
        loadTokensFromStorage();
        set({ isHydrated: true });
      },
      hasRole: (role) => get().user?.roles.includes(role as never) ?? false,
    }),
    {
      name: "explorenext-auth",
      partialize: (s) => ({ user: s.user, isAuthenticated: s.isAuthenticated }),
      onRehydrateStorage: () => (state) => {
        state?.hydrate();
      },
    }
  )
);
