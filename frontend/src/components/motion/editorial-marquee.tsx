import { cn } from "@/lib/utils";

const MARQUEE_ITEMS = [
  "Sợi Bamboo Thoáng Khí",
  "Cotton Supima Cao Cấp",
  "Len Merino Chuẩn Ý",
  "Cắt May Chuẩn Phom Nam Việt",
  "Miễn Phí Giao Hàng Đơn Từ 500.000₫",
  "Đổi Size Linh Hoạt 30 Ngày",
];

export function EditorialMarquee({ className }: { className?: string }) {
  const items = [...MARQUEE_ITEMS, ...MARQUEE_ITEMS];

  return (
    <div
      className={cn(
        "overflow-hidden border-y border-[var(--sm-border)] bg-[var(--sm-surface)] py-3.5",
        className
      )}
      aria-label="Chất liệu và cam kết thương hiệu SIMMEN"
    >
      <div className="sm-marquee-track">
        {items.map((label, idx) => (
          <div
            key={`${label}-${idx}`}
            className="flex items-center gap-6 px-6 text-xs font-medium tracking-[0.2em] text-[var(--sm-muted)] uppercase"
          >
            <span>{label}</span>
            <span
              aria-hidden="true"
              className="size-1.5 rounded-full bg-[var(--sm-gold)]"
            />
          </div>
        ))}
      </div>
    </div>
  );
}
