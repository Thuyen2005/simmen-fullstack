"use client";

import { useState } from "react";
import Link from "next/link";
import { Search } from "lucide-react";
import {
  Accordion,
  AccordionContent,
  AccordionItem,
  AccordionTrigger,
} from "@/components/ui/accordion";
import { Input } from "@/components/ui/input";
import { EmptyState } from "@/components/shared/empty-state";
import { cn } from "@/lib/utils";

interface FaqItem {
  id: string;
  category: "Sizing" | "Vận chuyển & Đổi trả" | "Thanh toán & Loyalty";
  question: string;
  answer: string;
}

const FAQ_ITEMS: FaqItem[] = [
  {
    id: "size-1",
    category: "Sizing",
    question: "Làm thế nào để chọn đúng size áo Polo và Sơ mi SIMMEN?",
    answer:
      "Mỗi trang chi tiết sản phẩm đều tích hợp công cụ Smart Size Recommender: bạn chỉ cần nhập chiều cao (cm), cân nặng (kg) và sở thích mặc Slim/Regular/Relaxed, hệ thống sẽ tính size khuyến nghị chuẩn phom nam Việt (M, L, XL, XXL).",
  },
  {
    id: "size-2",
    category: "Sizing",
    question: "Nếu nhận hàng mặc chưa vừa size tôi có được đổi miễn phí không?",
    answer:
      "Có. SIMMEN hỗ trợ đổi size trong vòng 30 ngày kể từ ngày nhận hàng với sản phẩm còn nguyên tem mác. Bạn có thể đổi trực tiếp tại Showroom hoặc gửi lại qua đơn vị vận chuyển.",
  },
  {
    id: "ship-1",
    category: "Vận chuyển & Đổi trả",
    question: "Đơn hàng bao nhiêu tiền sẽ được Miễn phí vận chuyển?",
    answer:
      "Tất cả đơn hàng có tổng giá trị sản phẩm từ 500.000₫ trở lên đều được miễn phí vận chuyển toàn quốc (tiết kiệm 30.000₫). Thanh tiến độ trong Mini Cart Drawer giúp bạn theo dõi số tiền còn thiếu theo thời gian thực.",
  },
  {
    id: "ship-2",
    category: "Vận chuyển & Đổi trả",
    question: "Tôi có thể tra cứu trạng thái đơn hàng mà không cần đăng nhập không?",
    answer:
      "Có. Bạn vào trang Tra cứu đơn hàng trên thanh trên cùng hoặc Footer, nhập Mã đơn hàng cùng Số điện thoại / Email đã đặt để xem timeline xử lý đơn hàng ngay lập tức.",
  },
  {
    id: "pay-1",
    category: "Thanh toán & Loyalty",
    question: "SIMMEN hỗ trợ những phương thức thanh toán nào?",
    answer:
      "SIMMEN hỗ trợ Thanh toán khi nhận hàng (COD — được đồng kiểm), Chuyển khoản nhanh VietQR tự động cập nhật trạng thái đơn và Cổng thanh toán VNPay bảo mật.",
  },
  {
    id: "pay-2",
    category: "Thanh toán & Loyalty",
    question: "Điểm thưởng SIMMEN Points tích lũy và quy đổi như thế nào?",
    answer:
      "Mỗi 1.000₫ giá trị đơn hàng hoàn tất sẽ tích lũy 1 SIMMEN Point. Khi đạt 500 điểm, bạn có thể đổi trực tiếp Voucher giảm 50.000₫ trong trang Tài khoản để áp dụng ở bước thanh toán.",
  },
];

const CATEGORIES: Array<"Tất cả" | FaqItem["category"]> = [
  "Tất cả",
  "Sizing",
  "Vận chuyển & Đổi trả",
  "Thanh toán & Loyalty",
];

export function FaqView() {
  const [query, setQuery] = useState("");
  const [category, setCategory] =
    useState<(typeof CATEGORIES)[number]>("Tất cả");

  const cleanQuery = query.trim().toLowerCase();
  const filtered = FAQ_ITEMS.filter((item) => {
    const matchCat = category === "Tất cả" || item.category === category;
    const matchText =
      !cleanQuery ||
      item.question.toLowerCase().includes(cleanQuery) ||
      item.answer.toLowerCase().includes(cleanQuery);
    return matchCat && matchText;
  });

  return (
    <div className="space-y-8">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap gap-2">
          {CATEGORIES.map((cat) => {
            const active = category === cat;
            return (
              <button
                key={cat}
                type="button"
                onClick={() => setCategory(cat)}
                className={cn(
                  "rounded-full border px-4 py-1.5 text-xs font-medium transition-colors",
                  active
                    ? "border-[var(--sm-gold)] bg-[var(--sm-obsidian)] text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                    : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground hover:border-[var(--sm-gold)]"
                )}
              >
                {cat}
              </button>
            );
          })}
        </div>

        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
          <Input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Tìm câu hỏi nhanh..."
            aria-label="Tìm kiếm câu hỏi thường gặp"
            className="h-9 rounded-full border-[var(--sm-border)] bg-[var(--sm-surface)] pl-9 text-xs"
          />
        </div>
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          title="Không tìm thấy câu hỏi phù hợp"
          description="Thử từ khóa khác hoặc liên hệ hotline 1900 6868 (08:30 – 21:30) để được stylist SIMMEN tư vấn trực tiếp."
          actionLabel="Xem tất cả câu hỏi"
          onRetry={() => {
            setQuery("");
            setCategory("Tất cả");
          }}
        />
      ) : (
        <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] px-5 py-2 sm:px-7">
          <Accordion key={filtered[0].id} defaultValue={[filtered[0].id]}>
            {filtered.map((item) => (
              <AccordionItem
                key={item.id}
                value={item.id}
                className="border-[var(--sm-border)]"
              >
                <AccordionTrigger className="py-4 text-sm font-semibold text-foreground hover:text-[var(--sm-gold)] hover:no-underline sm:text-base">
                  {item.question}
                </AccordionTrigger>
                <AccordionContent className="text-sm leading-relaxed text-[var(--sm-muted)]">
                  {item.answer}
                </AccordionContent>
              </AccordionItem>
            ))}
          </Accordion>
        </div>
      )}

      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-gold-soft)]/55 p-6 text-sm">
        <div>
          <p className="font-heading text-lg font-semibold text-foreground">
            Vẫn cần hỗ trợ thêm?
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Đội ngũ Concierge SIMMEN sẵn sàng hỗ trợ qua hotline 1900 6868 hoặc
            email concierge@simmen.vn.
          </p>
        </div>
        <div className="flex flex-wrap gap-2.5">
          <Link
            href="/track-order"
            className="rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-4 py-2 text-xs font-medium text-foreground hover:border-[var(--sm-gold)]"
          >
            Tra cứu đơn hàng
          </Link>
          <Link
            href="/showrooms"
            className="rounded-full bg-[var(--sm-obsidian)] px-4 py-2 text-xs font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            Tìm Showroom gần nhất
          </Link>
        </div>
      </div>
    </div>
  );
}
