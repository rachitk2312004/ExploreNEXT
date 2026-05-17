import { cn } from "@/lib/utils";

export function Card({ className, children, ...props }: React.HTMLAttributes<HTMLDivElement>) {
  return (
    <div className={cn("glass-luxury p-6", className)} {...props}>
      {children}
    </div>
  );
}
