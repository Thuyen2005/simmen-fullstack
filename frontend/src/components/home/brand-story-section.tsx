import Link from "next/link";
import { ChevronRight, RefreshCw, Ruler, ShieldCheck, Truck } from "lucide-react";
import { Reveal } from "@/components/motion/reveal";
import { SheenLink } from "@/components/motion/sheen-button";
import { SimmenImage } from "@/components/shared/simmen-image";

const TRUST_ITEMS = [
  {
    icon: Truck,
    title: "Freeship Từ 500.000₫",
    desc: "Giao nhanh toàn quốc, đồng kiểm khi nhận hàng.",
  },
  {
    icon: RefreshCw,
    title: "Đổi Size 30 Ngày",
    desc: "Hỗ trợ đổi size linh hoạt tại showroom hoặc tận nhà.",
  },
  {
    icon: ShieldCheck,
    title: "Thanh Toán An Toàn",
    desc: "COD, chuyển khoản VietQR tự động và cổng VNPay.",
  },
  {
    icon: Ruler,
    title: "Chuẩn Phom Nam Việt",
    desc: "Tinh chỉnh tỷ lệ vai, ngực và eo theo vóc dáng Việt.",
  },
];

export function BrandStorySection() {
  return (
    <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:py-24">
      <Reveal>
        <div className="grid items-center gap-10 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 sm:p-10 lg:grid-cols-12 lg:p-14">
          <div className="relative aspect-[4/5] overflow-hidden rounded-2xl border border-[var(--sm-border)] lg:col-span-5">
            <SimmenImage
              src="/images_simmen/sp17.jpg"
              alt="Tinh hoa đường cắt may SIMMEN Menswear"
              fill
              sizes="(max-width: 1024px) 100vw, 420px"
              className="object-cover"
            />
          </div>

          <div className="space-y-5 lg:col-span-7">
            <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              Di sản &amp; Chế tác
            </span>
            <h2 className="font-heading text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
              Sang Trọng Đến Từ Sự Tiết Chế
            </h2>
            <p className="text-sm leading-relaxed text-[var(--sm-muted)] sm:text-base">
              SIMMEN ra đời với niềm tin rằng trang phục nam giới không cần
              những chi tiết phô trương để tạo nên khí chất. Chúng tôi tập trung
              vào kết cấu sợi vải tự nhiên như Cotton Supima, Sợi Bamboo và Len
              Merino — kết hợp quy chuẩn cắt may tỉ mỉ cho người đàn ông hiện
              đại.
            </p>
            <div className="flex flex-wrap items-center gap-4 pt-2">
              <SheenLink href="/about" variant="obsidian">
                Câu chuyện thương hiệu
              </SheenLink>
              <Link
                href="/showrooms"
                className="group inline-flex items-center gap-1 text-sm font-medium text-foreground underline-offset-4 transition-colors hover:text-[var(--sm-gold)] hover:underline"
              >
                <span>Ghé thăm Showroom gần bạn</span>
                <ChevronRight
                  className="size-3.5 transition-transform group-hover:translate-x-0.5"
                  strokeWidth={1.6}
                  aria-hidden="true"
                />
              </Link>
            </div>
          </div>
        </div>
      </Reveal>

      <div className="mt-10 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {TRUST_ITEMS.map((item) => {
          const Icon = item.icon;
          return (
            <div
              key={item.title}
              className="flex items-start gap-3.5 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5"
            >
              <div className="inline-flex size-10 shrink-0 items-center justify-center rounded-xl bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
                <Icon className="size-5" strokeWidth={1.6} />
              </div>
              <div>
                <h3 className="text-sm font-semibold text-foreground">
                  {item.title}
                </h3>
                <p className="mt-1 text-xs leading-relaxed text-[var(--sm-muted)]">
                  {item.desc}
                </p>
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
}
