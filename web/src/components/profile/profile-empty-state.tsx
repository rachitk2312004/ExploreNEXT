import Link from "next/link";
import type { LucideIcon } from "lucide-react";
import { Button } from "@/components/ui/button";

type Props = {
  icons: LucideIcon[];
  title: string;
  subtitle: string;
  ctaLabel: string;
  ctaHref: string;
  secondaryLabel?: string;
  secondaryHref?: string;
};

export function ProfileEmptyState({
  icons,
  title,
  subtitle,
  ctaLabel,
  ctaHref,
  secondaryLabel,
  secondaryHref,
}: Props) {
  return (
    <div className="flex min-h-[320px] flex-col items-center justify-center rounded-b-[var(--radius-card)] bg-surface px-6 py-12 text-center">
      <div className="relative mb-6 flex h-20 w-20 items-center justify-center">
        {icons.map((Icon, i) => (
          <div
            key={i}
            className="absolute flex h-12 w-12 items-center justify-center rounded-full bg-accent-light"
            style={{
              transform: `translate(${i * 14 - 14}px, ${i % 2 === 0 ? -4 : 8}px)`,
              zIndex: icons.length - i,
            }}
          >
            <Icon className="h-6 w-6 text-accent" strokeWidth={1.75} />
          </div>
        ))}
      </div>
      <h3 className="font-display text-[22px] font-semibold text-text-primary">{title}</h3>
      <p className="mt-2 max-w-[360px] text-sm leading-relaxed text-text-secondary">{subtitle}</p>
      <Link href={ctaHref} className="mt-6">
        <Button className="rounded-[var(--radius-pill)] px-6 py-3 shadow-[0_4px_12px_rgba(244,132,95,0.3)] transition-all duration-200 hover:-translate-y-px hover:shadow-[0_6px_16px_rgba(244,132,95,0.4)]">
          {ctaLabel}
        </Button>
      </Link>
      {secondaryLabel && secondaryHref ? (
        <p className="mt-4 text-sm text-text-muted">
          or{" "}
          <Link
            href={secondaryHref}
            className="font-medium text-accent underline-offset-2 hover:underline"
          >
            {secondaryLabel}
          </Link>
        </p>
      ) : null}
    </div>
  );
}
