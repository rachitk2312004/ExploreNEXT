import { cn } from "@/lib/utils";

function Skeleton({ className, ...props }: React.ComponentProps<"div">) {
  return (
    <div
      className={cn("animate-pulse rounded-[12px] bg-primary/8", className)}
      {...props}
    />
  );
}

export { Skeleton };
