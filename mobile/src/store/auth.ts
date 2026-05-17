import { create } from "zustand";

export interface User {
  id: string;
  fullName: string;
  email: string;
  profileCompleted: boolean;
  roles: string[];
  phoneNumber?: string;
  profileImageUrl?: string;
  subscriptionType?: "FREE" | "PREMIUM";
  subscriptionActive?: boolean;
  requiresPhoneNumber?: boolean;
  profile?: {
    interests?: string[];
    nationality?: string;
    profilePictureUrl?: string;
  };
}

interface AuthState {
  user: User | null;
  isOnboarded: boolean;
  rememberEmail: string | null;
  setUser: (u: User | null) => void;
  setOnboarded: (v: boolean) => void;
  setRememberEmail: (email: string | null) => void;
}

export const useAuth = create<AuthState>((set) => ({
  user: null,
  isOnboarded: true,
  rememberEmail: null,
  setUser: (user) => set({ user }),
  setOnboarded: (isOnboarded) => set({ isOnboarded }),
  setRememberEmail: (rememberEmail) => set({ rememberEmail }),
}));
