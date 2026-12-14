import { ArrowLeft, ChevronRight } from "lucide-react";
import Link from "next/link";
import { SheenLink } from "@/components/motion/sheen-button";

interface RouteShellProps {
  eyebrow: string;
  title: string;
  description: string;
  milestoneRef: string;
  primaryHref?: string;
  primaryLabel?: string;
}

export function RouteShell({
  eyebrow,
  title,
  description,
  milestoneRef,
  primaryHref = "/products",
  primaryLabel = "Khám phá bộ sưu tập",
}: RouteShellProps) {
  return (
    <section className="mx-auto max-w-4xl px-4 py-16 sm:px-6 lg:py-24">
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 sm:p-12">
        <span className="inline-flex items-center gap-2 rounded-full bg-[var(--sm-gold-soft)] px-3.5 py-1 text-xs font-medium tracking-[0.18em] text-[var(--sm-gold)] uppercase">
          {eyebrow}
        </span>
        <h1 className="font-heading mt-4 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          {title}
        </h1>
        <p className="mt-4 max-w-2xl text-base leading-relaxed text-[var(--sm-muted)]">
          {description}
        </p>
        <p className="mt-3 text-xs tracking-wider text-[var(--sm-muted)] uppercase">
          Phân hệ đang hoàn thiện theo lộ trình: {milestoneRef}
        </p>
        <div className="mt-8 flex flex-wrap items-center gap-4">
          <SheenLink href={primaryHref} variant="obsidian">
            <span>{primaryLabel}</span>
            <ChevronRight className="size-4" strokeWidth={1.6} />
          </SheenLink>
          <Link
            href="/"
            className="group inline-flex items-center gap-2 rounded-full border border-[var(--sm-border)] px-5 py-2.5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
          >
            <ArrowLeft
              className="size-4 transition-transform duration-200 group-hover:-translate-x-0.5"
              strokeWidth={1.6}
            />
            <span>Quay lại trang chủ</span>
          </Link>
        </div>
      </div>
    </section>
  );
}
