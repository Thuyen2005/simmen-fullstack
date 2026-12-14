import type { ReactNode } from "react";
import Link from "next/link";
import { ArrowLeft, ShieldCheck, Sparkles, Truck } from "lucide-react";

interface AuthShellProps {
  eyebrow: string;
  title: string;
  subtitle: string;
  children: ReactNode;
}

const HIGHLIGHTS = [
  {
    icon: ShieldCheck,
    title: "Bảo mật chuẩn phiên",
    text: "Xác thực an toàn, bảo vệ dữ liệu đơn hàng và giữ nguyên giỏ hàng khi đăng nhập.",
  },
  {
    icon: Truck,
    title: "Freeship đơn từ 500.000đ",
    text: "Giao nhanh toàn quốc, kiểm hàng trước khi thanh toán và đổi trả 30 ngày.",
  },
  {
    icon: Sparkles,
    title: "Đặc quyền thành viên SIMMEN",
    text: "Tích điểm từ mỗi đơn hàng hoàn tất để đổi Voucher ưu đãi riêng.",
  },
];

export function AuthShell({
  eyebrow,
  title,
  subtitle,
  children,
}: AuthShellProps) {
  return (
    <section className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:py-14">
      <div className="mb-6">
        <Link
          href="/"
          className="group inline-flex items-center gap-2 text-xs font-medium tracking-wider text-[var(--sm-muted)] uppercase transition-colors hover:text-[var(--sm-gold)]"
        >
          <ArrowLeft
            className="size-3.5 transition-transform duration-200 group-hover:-translate-x-0.5"
            strokeWidth={1.6}
          />
          Quay về cửa hàng SIMMEN
        </Link>
      </div>

      <div className="grid gap-8 lg:grid-cols-12 lg:items-stretch">
        {/* Editorial Left Panel */}
        <aside className="relative order-2 flex flex-col justify-between overflow-hidden rounded-3xl border border-[var(--sm-border)] bg-[#14171d] p-7 text-[#f5f3ee] sm:p-10 lg:order-1 lg:col-span-5">
          <div className="pointer-events-none absolute -top-24 -right-24 size-64 rounded-full bg-[var(--sm-gold)]/15 blur-3xl" />
          <div className="relative space-y-4">
            <span className="inline-flex items-center rounded-full border border-[#d4af68]/35 bg-[#d4af68]/10 px-3 py-1 text-[11px] font-medium tracking-[0.22em] text-[#d4af68] uppercase">
              SIMMEN Atelier
            </span>
            <h2 className="font-heading text-3xl leading-tight font-medium tracking-tight text-white sm:text-4xl">
              Quiet Luxury trong từng đường cắt may.
            </h2>
            <p className="text-sm leading-relaxed text-[#b9bcc4]">
              Đăng nhập tài khoản để đồng bộ giỏ hàng, áp dụng ưu đãi thành viên,
              lưu sổ địa chỉ và theo dõi hành trình giao hàng thời gian thực.
            </p>
          </div>

          <div className="relative mt-8 space-y-4 border-t border-white/10 pt-6">
            {HIGHLIGHTS.map((item) => {
              const Icon = item.icon;
              return (
                <div key={item.title} className="flex items-start gap-3">
                  <div className="flex size-8 shrink-0 items-center justify-center rounded-full border border-[#d4af68]/30 bg-[#d4af68]/10 text-[#d4af68]">
                    <Icon className="size-4" strokeWidth={1.6} />
                  </div>
                  <div>
                    <p className="text-xs font-semibold tracking-wide text-white">
                      {item.title}
                    </p>
                    <p className="mt-0.5 text-xs leading-relaxed text-[#a4a8b3]">
                      {item.text}
                    </p>
                  </div>
                </div>
              );
            })}
          </div>
        </aside>

        {/* Right Form Card */}
        <div className="order-1 flex flex-col justify-center rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-10 lg:order-2 lg:col-span-7">
          <div className="mb-7 space-y-2">
            <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              {eyebrow}
            </p>
            <h1 className="font-heading text-2xl font-medium tracking-tight text-foreground sm:text-3xl">
              {title}
            </h1>
            <p className="text-sm leading-relaxed text-[var(--sm-muted)]">
              {subtitle}
            </p>
          </div>

          {children}
        </div>
      </div>
    </section>
  );
}
