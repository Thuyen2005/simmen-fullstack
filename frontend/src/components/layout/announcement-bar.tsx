import Link from "next/link";
import { Truck, Sparkles } from "lucide-react";

export function AnnouncementBar() {
  return (
    <div
      data-no-print="true"
      className="border-b border-white/10 bg-[var(--sm-obsidian)] px-4 py-2 text-xs text-[#f3f1ec]"
    >
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-4">
        <p className="flex items-center gap-2 truncate">
          <Truck className="size-3.5 shrink-0 text-[var(--sm-gold-light)]" />
          <span className="truncate">
            Miễn phí giao hàng toàn quốc cho đơn từ{" "}
            <strong className="font-semibold text-[var(--sm-gold-light)] sm-tabular">
              500.000₫
            </strong>
          </span>
        </p>

        <div className="hidden items-center gap-5 sm:flex">
          <Link
            href="/vouchers"
            className="inline-flex items-center gap-1.5 text-[#d6d3cd] transition-colors hover:text-[var(--sm-gold-light)]"
          >
            <Sparkles className="size-3 text-[var(--sm-gold-light)]" />
            <span>Kho ưu đãi thành viên</span>
          </Link>
          <span className="h-3 w-px bg-white/15" aria-hidden="true" />
          <Link
            href="/track-order"
            className="text-[#d6d3cd] transition-colors hover:text-[var(--sm-gold-light)]"
          >
            Tra cứu đơn hàng
          </Link>
        </div>
      </div>
    </div>
  );
}
