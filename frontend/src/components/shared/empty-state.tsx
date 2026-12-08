import Link from "next/link";
import { SheenButton, SheenLink } from "@/components/motion/sheen-button";
import { cn } from "@/lib/utils";

interface EmptyStateProps {
  title: string;
  description: string;
  actionLabel?: string;
  actionHref?: string;
  onRetry?: () => void;
  className?: string;
}

export function EmptyState({
  title,
  description,
  actionLabel,
  actionHref,
  onRetry,
  className,
}: EmptyStateProps) {
  return (
    <div
      className={cn(
        "mx-auto flex max-w-md flex-col items-center justify-center rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] px-6 py-12 text-center",
        className
      )}
    >
      <svg
        viewBox="0 0 120 120"
        className="mb-5 size-24 text-[var(--sm-gold)]"
        fill="none"
        aria-hidden="true"
      >
        <circle
          cx="60"
          cy="60"
          r="50"
          stroke="currentColor"
          strokeOpacity="0.18"
          strokeWidth="1.25"
          strokeDasharray="4 4"
        />
        <path
          d="M42 44h36l4 42H38l4-42Z"
          stroke="currentColor"
          strokeWidth="1.5"
          strokeLinejoin="round"
        />
        <path
          d="M50 44v-5a10 10 0 0 1 20 0v5"
          stroke="currentColor"
          strokeWidth="1.5"
          strokeLinecap="round"
        />
        <path
          d="M51 64h18"
          stroke="currentColor"
          strokeOpacity="0.55"
          strokeWidth="1.5"
          strokeLinecap="round"
        />
      </svg>

      <h3 className="font-heading text-xl font-semibold tracking-tight text-foreground">
        {title}
      </h3>
      <p className="mt-2 text-sm leading-relaxed text-[var(--sm-muted)]">
        {description}
      </p>

      {actionLabel && actionHref ? (
        <div className="mt-6">
          <SheenLink href={actionHref} variant="obsidian">
            {actionLabel}
          </SheenLink>
        </div>
      ) : null}

      {onRetry ? (
        <div className="mt-6 flex items-center gap-3">
          <SheenButton variant="obsidian" onClick={onRetry}>
            {actionLabel || "Thử lại"}
          </SheenButton>
          <Link
            href="/"
            className="text-sm font-medium text-[var(--sm-muted)] underline-offset-4 hover:text-foreground hover:underline"
          >
            Về trang chủ
          </Link>
        </div>
      ) : null}
    </div>
  );
}
