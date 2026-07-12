"use client";

import { useQuery } from "@tanstack/react-query";
import { getCurrentUser } from "@/lib/api/users";
import { useAuthStore } from "@/store/auth-store";
import { useTravelStats } from "@/hooks/use-travel-stats";
import { ProfileHeader } from "@/components/profile/profile-header";
import { ProfileSkeleton } from "@/components/profile/profile-skeleton";

const EMPTY_STATS = {
  trips: 0,
  placesToVisit: 0,
  placesVisited: 0,
  stories: 0,
  reviews: 0,
  savedPlaces: 0,
  hasActiveJourney: false,
};

export function ProfileShell({ children }: { children: React.ReactNode }) {
  const setUser = useAuthStore((s) => s.setUser);
  const user = useAuthStore((s) => s.user);

  const { data, isLoading } = useQuery({
    queryKey: ["me"],
    queryFn: async () => {
      const res = await getCurrentUser();
      if (res.data) setUser(res.data);
      return res.data;
    },
  });

  const displayUser = data ?? user;
  const { data: stats } = useTravelStats(displayUser?.id);

  if (isLoading && !displayUser) return <ProfileSkeleton />;

  return (
    <div className="mx-auto max-w-[960px]">
      <ProfileHeader
        name={displayUser?.fullName ?? "Traveler"}
        email={displayUser?.email}
        subscriptionType={displayUser?.subscriptionType ?? "FREE"}
        subscriptionActive={displayUser?.subscriptionActive === true}
        imageUrl={displayUser?.profileImageUrl ?? displayUser?.profile?.profilePictureUrl}
        stats={stats ?? EMPTY_STATS}
      />
      {children}
    </div>
  );
}
