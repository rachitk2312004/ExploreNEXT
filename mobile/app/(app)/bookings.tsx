import { useEffect } from "react";
import { router } from "expo-router";

/** Deep link entry — redirects to stay search flow */
export default function BookingsTabRedirect() {
  useEffect(() => {
    router.replace("/bookings/stays" as never);
  }, []);
  return null;
}
