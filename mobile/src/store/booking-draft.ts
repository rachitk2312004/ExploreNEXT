import { create } from "zustand";

interface BookingDraft {
  city: string;
  checkIn: string;
  checkOut: string;
  guests: number;
  nights: number;
  tripId?: string;
  inventoryId?: string;
  hotelName?: string;
  roomName?: string;
  unitPrice?: number;
  bookingId?: string;
  setContext: (ctx: Partial<Omit<BookingDraft, "setContext" | "clear">>) => void;
  clear: () => void;
}

const defaults = {
  city: "Manali",
  checkIn: "",
  checkOut: "",
  guests: 2,
  nights: 1,
};

export const useBookingDraft = create<BookingDraft>((set) => ({
  ...defaults,
  setContext: (ctx) => set((s) => ({ ...s, ...ctx })),
  clear: () => set({ ...defaults }),
}));
