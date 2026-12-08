import { cn } from "@/lib/utils";

export function BrandLoader({
  label = "Đang tải tinh hoa SIMMEN...",
  className,
}: {
  label?: string;
  className?: string;
}) {
  return (
    <div
      className={cn(
        "flex flex-col items-center justify-center gap-3 py-12 text-center",
        className
      )}
      role="status"
      aria-live="polite"
    >
      <div className="relative flex size-12 items-center justify-center">
        <svg
          viewBox="0 0 48 48"
          className="size-12 animate-spin text-[var(--sm-gold)]"
          fill="none"
          aria-hidden="true"
        >
          <circle
            cx="24"
            cy="24"
            r="20"
            stroke="currentColor"
            strokeOpacity="0.2"
            strokeWidth="1.5"
          />
          <path
            d="M24 4a20 20 0 0 1 20 20"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
          />
        </svg>
        <span className="font-heading absolute text-xs font-semibold tracking-widest text-foreground">
          S
        </span>
      </div>
      <p className="text-xs tracking-[0.18em] text-[var(--sm-muted)] uppercase">
        {label}
      </p>
    </div>
  );
}
