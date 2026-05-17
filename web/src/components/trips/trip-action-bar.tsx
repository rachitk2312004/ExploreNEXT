"use client";

import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Pencil, Share2, ShoppingBag } from "lucide-react";

interface TripActionBarProps {
  tripId: string;
}

export function TripActionBar({ tripId }: TripActionBarProps) {
  return (
  <>
    <div className="fixed inset-x-0 bottom-0 z-40 flex gap-2 border-t border-border bg-surface/95 p-4 backdrop-blur-md lg:hidden">
      <Link href={`/trips/${tripId}/members`} className="flex-1">
        <Button variant="outline" className="w-full gap-1" size="sm">
          <Pencil className="h-4 w-4" /> Edit
        </Button>
      </Link>
      <Button variant="outline" className="flex-1 gap-1" size="sm">
        <Share2 className="h-4 w-4" /> Share
      </Button>
      <Link href={`/bookings?tripId=${tripId}&mode=stay`} className="flex-1">
        <Button className="w-full gap-1" size="sm">
          <ShoppingBag className="h-4 w-4" /> Book
        </Button>
      </Link>
    </div>
    <div className="mt-8 hidden flex-wrap gap-3 lg:flex">
      <Link href={`/trips/${tripId}/members`}>
        <Button variant="outline" className="gap-2">
          <Pencil className="h-4 w-4" /> Edit Trip
        </Button>
      </Link>
      <Button variant="outline" className="gap-2">
        <Share2 className="h-4 w-4" /> Share Trip
      </Button>
      <Link href={`/bookings?tripId=${tripId}&mode=stay`}>
        <Button className="gap-2">
          <ShoppingBag className="h-4 w-4" /> Book Now
        </Button>
      </Link>
    </div>
  </>
  );
}
