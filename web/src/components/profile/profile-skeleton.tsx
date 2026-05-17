import { Skeleton } from "@/components/ui/skeleton";

export function ProfileSkeleton() {
  return (
    <div className="mx-auto max-w-[900px] space-y-5">
      <Skeleton className="h-[280px] w-full rounded-[var(--radius-card)]" />
      <Skeleton className="h-40 w-full rounded-[var(--radius-card)]" />
      <Skeleton className="h-32 w-full rounded-[var(--radius-card)]" />
    </div>
  );
}
