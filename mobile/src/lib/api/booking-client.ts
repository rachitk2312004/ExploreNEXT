import { createAuthenticatedClient } from "../api";

const BOOKING_API = process.env.EXPO_PUBLIC_BOOKING_API_URL ?? "http://localhost:8083";

export const bookingClient = createAuthenticatedClient(BOOKING_API);
