import Link from "next/link";
import { ChevronLeft, ChevronRight } from "lucide-react";
import {
  buildCatalogUrl,
  type CatalogFilterState,
} from "@/lib/catalog-query";
import { cn } from "@/lib/utils";

function buildPageRange(current: number, total: number): Array<number | "ellipsis"> {
  if (total <= 7) {
    return Array.from({ length: total }, (_, idx) => idx + 1);
  }
  const pages: Array<number | "ellipsis"> = [1];
  const left = Math.max(2, current - 1);
  const right = Math.min(total - 1, current + 1);

  if (left > 2) pages.push("ellipsis");
  for (let p = left; p <= right; p++) {
    pages.push(p);
  }
  if (right < total - 1) pages.push("ellipsis");
  pages.push(total);
  return pages;
}

export function CatalogPagination({
  page,
  totalPages,
  filters,
}: {
  page: number;
  totalPages: number;
  filters: CatalogFilterState;
}) {
  if (totalPages <= 1) {
    return null;
  }

  const items = buildPageRange(page, totalPages);

  return (
    <nav
      aria-label="Phân trang danh mục sản phẩm"
      className="mt-10 flex items-center justify-center gap-1.5"
    >
      {page > 1 ? (
        <Link
          href={buildCatalogUrl({ page: page - 1 }, filters, false)}
          aria-label="Trang trước"
          className="inline-flex h-9 items-center gap-1 rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
        >
          <ChevronLeft className="size-3.5" />
          <span className="hidden sm:inline">Trước</span>
        </Link>
      ) : (
        <span
          aria-disabled="true"
          className="inline-flex h-9 items-center gap-1 rounded-full border border-[var(--sm-border)] px-3 text-xs text-[var(--sm-muted)] opacity-45"
        >
          <ChevronLeft className="size-3.5" />
          <span className="hidden sm:inline">Trước</span>
        </span>
      )}

      {items.map((item, idx) =>
        item === "ellipsis" ? (
          <span
            key={`el-${idx}`}
            className="px-2 text-xs text-[var(--sm-muted)]"
          >
            ...
          </span>
        ) : (
          <Link
            key={item}
            href={buildCatalogUrl({ page: item }, filters, false)}
            aria-current={item === page ? "page" : undefined}
            className={cn(
              "sm-tabular inline-flex size-9 items-center justify-center rounded-full border text-xs font-medium transition-colors",
              item === page
                ? "border-[var(--sm-gold)] bg-[var(--sm-obsidian)] text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground hover:border-[var(--sm-gold)]"
            )}
          >
            {item}
          </Link>
        )
      )}

      {page < totalPages ? (
        <Link
          href={buildCatalogUrl({ page: page + 1 }, filters, false)}
          aria-label="Trang tiếp theo"
          className="inline-flex h-9 items-center gap-1 rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
        >
          <span className="hidden sm:inline">Sau</span>
          <ChevronRight className="size-3.5" />
        </Link>
      ) : (
        <span
          aria-disabled="true"
          className="inline-flex h-9 items-center gap-1 rounded-full border border-[var(--sm-border)] px-3 text-xs text-[var(--sm-muted)] opacity-45"
        >
          <span className="hidden sm:inline">Sau</span>
          <ChevronRight className="size-3.5" />
        </span>
      )}
    </nav>
  );
}
