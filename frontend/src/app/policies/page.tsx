import type { Metadata } from "next";
import Link from "next/link";
import { ChevronRight, Lock, RefreshCw, Scale, Truck } from "lucide-react";

export const metadata: Metadata = {
  title: "Chính sách & Cam kết Khách hàng",
  description:
    "Chi tiết chính sách đổi trả 30 ngày, vận chuyển Freeship 500.000₫, bảo mật thông tin và điều khoản sử dụng tại SIMMEN.",
};

const SECTIONS = [
  {
    id: "return",
    icon: RefreshCw,
    title: "1. Chính sách Đổi trả 30 ngày",
    items: [
      "Hỗ trợ đổi size hoặc đổi sang sản phẩm khác có giá trị tương đương hoặc cao hơn trong vòng 30 ngày kể từ ngày nhận hàng.",
      "Sản phẩm đổi trả cần giữ nguyên tem mác, chưa qua giặt ủi, không ám mùi và còn đầy đủ hóa đơn hoặc mã đơn hàng.",
      "Miễn phí 100% phí vận chuyển 2 chiều nếu phát sinh lỗi từ nhà sản xuất hoặc giao nhầm mẫu/size.",
      "Khách hàng có thể mang trực tiếp đến bất kỳ Showroom SIMMEN nào hoặc gửi chuyển phát về Atelier Huế để được xử lý trong 24 giờ làm việc.",
    ],
  },
  {
    id: "shipping",
    icon: Truck,
    title: "2. Chính sách Vận chuyển & Kiểm hàng",
    items: [
      "Miễn phí giao hàng toàn quốc đối với đơn hàng có tổng giá trị sản phẩm từ 500.000₫ trở lên.",
      "Phí vận chuyển tiêu chuẩn đồng giá 30.000₫ cho các đơn hàng dưới 500.000₫.",
      "Thời gian giao dự kiến: 1 – 2 ngày tại nội thành Huế, Hà Nội, Đà Nẵng, TP.HCM; 2 – 4 ngày đối với các tỉnh thành khác.",
      "Khách hàng được quyền đồng kiểm ngoại quan, mẫu mã và kích cỡ trước khi thanh toán đơn hàng COD.",
    ],
  },
  {
    id: "privacy",
    icon: Lock,
    title: "3. Chính sách Bảo mật Thông tin",
    items: [
      "Mật khẩu tài khoản được mã hóa một chiều bằng thuật toán BCrypt tiêu chuẩn, tuyệt đối không lưu trữ dưới dạng văn bản thuần.",
      "Thông tin họ tên, số điện thoại và địa chỉ giao hàng chỉ phục vụ mục đích xử lý đơn hàng, bảo hành và chăm sóc thành viên SIMMEN.",
      "Mọi giao dịch trực tuyến qua VietQR hoặc VNPay sử dụng mã tham chiếu định danh và chữ ký xác thực HMAC-SHA512; SIMMEN không lưu số thẻ ngân hàng của khách hàng.",
    ],
  },
  {
    id: "terms",
    icon: Scale,
    title: "4. Điều khoản Sử dụng & Thanh toán",
    items: [
      "Giá niêm yết trên website đã bao gồm thuế GTGT theo quy định hiện hành.",
      "Đơn hàng chọn thanh toán trực tuyến VietQR / VNPay có thời hạn giữ tồn kho trong vòng 15 phút; quá hạn hệ thống tự động hủy đơn và hoàn lại tồn kho để đảm bảo công bằng cho khách hàng khác.",
      "Điểm SIMMEN Points được tự động cộng sau khi đơn hàng chuyển sang trạng thái Hoàn tất và có thể quy đổi lấy mã giảm giá trong Hồ sơ cá nhân.",
    ],
  },
];

export default function PoliciesPage() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14">
      <header className="mb-10 border-b border-[var(--sm-border)] pb-8">
        <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          CUSTOMER COMMITMENT
        </span>
        <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          Chính sách &amp; Quy chuẩn Dịch vụ
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-[var(--sm-muted)]">
          Minh bạch mọi quyền lợi về vận chuyển, đổi trả 30 ngày, thanh toán và
          bảo mật thông tin dành cho khách hàng SIMMEN.
        </p>
      </header>

      <div className="grid gap-10 lg:grid-cols-12">
        {/* Sticky sidebar TOC */}
        <aside className="lg:col-span-4">
          <nav
            aria-label="Mục lục chính sách"
            className="sticky top-24 space-y-1.5 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4"
          >
            <p className="mb-2 px-2 text-xs font-semibold tracking-[0.16em] text-[var(--sm-gold)] uppercase">
              Mục lục nhanh
            </p>
            {SECTIONS.map((sec) => (
              <a
                key={sec.id}
                href={`#${sec.id}`}
                className="block rounded-xl px-3 py-2 text-xs font-medium text-[var(--sm-muted)] transition-colors hover:bg-muted hover:text-foreground"
              >
                {sec.title}
              </a>
            ))}
            <div className="mt-3 border-t border-[var(--sm-border)] pt-3">
              <Link
                href="/track-order"
                className="group inline-flex w-full items-center justify-between rounded-xl px-3 py-2 text-xs font-semibold text-[var(--sm-gold)] hover:bg-[var(--sm-gold-soft)]"
              >
                <span>Tra cứu tiến độ đơn hàng</span>
                <ChevronRight
                  className="size-3.5 shrink-0 transition-transform group-hover:translate-x-0.5"
                  strokeWidth={1.6}
                  aria-hidden="true"
                />
              </Link>
            </div>
          </nav>
        </aside>

        {/* Policy Content */}
        <div className="space-y-6 lg:col-span-8">
          {SECTIONS.map((sec) => {
            const Icon = sec.icon;
            return (
              <section
                key={sec.id}
                id={sec.id}
                className="scroll-mt-24 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 sm:p-8"
              >
                <div className="flex items-center gap-3">
                  <span className="inline-flex size-10 shrink-0 items-center justify-center rounded-xl bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
                    <Icon className="size-5" />
                  </span>
                  <h2 className="font-heading text-xl font-semibold text-foreground sm:text-2xl">
                    {sec.title}
                  </h2>
                </div>
                <ul className="mt-5 space-y-3 text-sm leading-relaxed text-[var(--sm-muted)]">
                  {sec.items.map((line, idx) => (
                    <li key={idx} className="flex items-start gap-2.5">
                      <span className="mt-2 size-1.5 shrink-0 rounded-full bg-[var(--sm-gold)]" />
                      <span>{line}</span>
                    </li>
                  ))}
                </ul>
              </section>
            );
          })}
        </div>
      </div>
    </div>
  );
}
