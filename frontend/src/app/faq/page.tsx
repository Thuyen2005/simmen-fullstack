import type { Metadata } from "next";
import { FaqView } from "@/components/faq/faq-view";

export const metadata: Metadata = {
  title: "Câu hỏi Thường gặp (FAQ)",
  description:
    "Giải đáp thắc mắc về cách chọn size nam SIMMEN, chính sách freeship 500.000₫, đổi trả 30 ngày và tích điểm Loyalty.",
};

export default function FaqPage() {
  return (
    <div className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:py-14">
      <header className="mb-10 border-b border-[var(--sm-border)] pb-8">
        <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          SIMMEN CONCIERGE
        </span>
        <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          Câu hỏi Thường gặp
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-[var(--sm-muted)]">
          Tổng hợp giải đáp nhanh về tư vấn phom dáng, vận chuyển toàn quốc,
          thanh toán an toàn và quyền lợi thành viên SIMMEN.
        </p>
      </header>

      <FaqView />
    </div>
  );
}
