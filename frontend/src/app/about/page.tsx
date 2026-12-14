import type { Metadata } from "next";
import Link from "next/link";
import { ChevronRight, Compass, Layers, Ruler, ShieldCheck } from "lucide-react";
import { NumberTicker } from "@/components/motion/number-ticker";
import { Reveal } from "@/components/motion/reveal";
import { SheenLink } from "@/components/motion/sheen-button";
import { SimmenImage } from "@/components/shared/simmen-image";

export const metadata: Metadata = {
  title: "Về SIMMEN — Câu chuyện Thương hiệu",
  description:
    "Khám phá triết lý Quiet Luxury Menswear của SIMMEN: chất liệu chọn lọc, kỹ thuật cắt may chuẩn vóc dáng nam giới Việt và cam kết phục vụ tận tâm.",
};

const CRAFT_PILLARS = [
  {
    icon: Layers,
    title: "Chất liệu Tự nhiên Tuyển chọn",
    description:
      "Cotton Pique 4 chiều thoáng mát, Oxford dệt dày đứng phom và sợi Wool Blend chống nhăn giúp giữ vẻ chỉn chu suốt 12 giờ làm việc.",
  },
  {
    icon: Ruler,
    title: "Tỷ lệ May đo Chuẩn Việt",
    description:
      "Rập thiết kế riêng theo thông số vai, ngực và chiều dài lưng của nam giới Việt Nam từ 1m60 đến 1m90, giảm cảm giác thừa vải hoặc kích nách.",
  },
  {
    icon: ShieldCheck,
    title: "Hậu mãi Chuẩn Boutique",
    description:
      "Chỉnh sửa gấu quần miễn phí tại hệ thống Showroom, đổi size linh hoạt trong 30 ngày và miễn phí giao hàng từ 500.000₫.",
  },
];

const TAILORING_STEPS = [
  {
    step: "01",
    title: "Chọn sợi & Kiểm định co rút",
    detail:
      "Mỗi lô vải được kiểm tra độ bền màu, khả năng thấm hút ẩm và độ ổn định phom sau tối thiểu 10 lần giặt thử nghiệm.",
  },
  {
    step: "02",
    title: "Dựng rập theo 4 dáng chuẩn",
    detail:
      "Từ Slimfit tôn dáng đến Regular thoải mái, tối ưu độ xuôi vai và vị trí nút cổ giúp tổng thể gọn gàng khi mặc lẻ hoặc layering.",
  },
  {
    step: "03",
    title: "Hoàn thiện đường kim tỉ mỉ",
    detail:
      "Mật độ mũi chỉ 5 mũi/cm ở các đường diễu lộ thiên, nẹp cổ ép mex mềm để cổ áo Polo và Sơ mi luôn đứng dáng tự nhiên.",
  },
  {
    step: "04",
    title: "Kiểm tra thủ công trước đóng gói",
    detail:
      "Từng thiết kế được ủi hơi, cắt chỉ thừa và kiểm size đối chiếu trước khi đặt vào hộp quà tặng SIMMEN giao tới tay khách hàng.",
  },
];

export default function AboutPage() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-16">
      {/* Editorial Hero */}
      <Reveal>
        <section className="grid items-center gap-10 border-b border-[var(--sm-border)] pb-14 lg:grid-cols-12">
          <div className="space-y-5 lg:col-span-6">
            <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              ATELIER STORY
            </span>
            <h1 className="font-heading text-3xl font-semibold tracking-tight text-foreground sm:text-4xl lg:text-5xl">
              Vẻ lịch lãm đến từ sự tiết chế &amp; đường cắt chuẩn mực
            </h1>
            <p className="text-sm leading-relaxed text-[var(--sm-muted)] sm:text-base">
              Thành lập với mong muốn mang tinh thần Quiet Luxury vào tủ đồ hằng
              ngày của quý ông Việt, SIMMEN tập trung vào những món đồ thiết
              yếu bền dáng: Áo Polo Pique, Sơ mi Oxford, Quần Tây Sidetab và
              Blazer dễ phối cho mọi hoàn cảnh.
            </p>
            <div className="flex flex-wrap items-center gap-3 pt-2">
              <SheenLink href="/products">
                <span>Khám phá bộ sưu tập</span>
                <ChevronRight className="size-4" strokeWidth={1.6} />
              </SheenLink>
              <Link
                href="/showrooms"
                className="inline-flex h-10 items-center gap-1.5 rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
              >
                <Compass className="size-4 text-[var(--sm-gold)]" />
                <span>Ghé thăm Showroom</span>
              </Link>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4 lg:col-span-6">
            <div className="relative aspect-[4/5] overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]">
              <SimmenImage
                src="/images_simmen/sp01.jpg"
                alt="Thiết kế Áo Polo SIMMEN tinh giản"
                fill
                priority
                sizes="(max-width: 1024px) 50vw, 28vw"
                className="object-cover"
              />
            </div>
            <div className="relative mt-8 aspect-[4/5] overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]">
              <SimmenImage
                src="/images_simmen/sp21.jpg"
                alt="Áo Khoác & Blazer may đo SIMMEN"
                fill
                sizes="(max-width: 1024px) 50vw, 28vw"
                className="object-cover"
              />
            </div>
          </div>
        </section>
      </Reveal>

      {/* Metrics */}
      <section className="grid grid-cols-2 gap-6 border-b border-[var(--sm-border)] py-12 md:grid-cols-4">
        <div>
          <p className="font-heading text-3xl font-bold text-foreground sm:text-4xl">
            <NumberTicker value={4} suffix="+" />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Showroom Boutique Huế, Hà Nội, TP.HCM &amp; Đà Nẵng
          </p>
        </div>
        <div>
          <p className="font-heading text-3xl font-bold text-foreground sm:text-4xl">
            <NumberTicker value={30} suffix=" ngày" />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Đổi size &amp; đổi mẫu linh hoạt không rườm rà
          </p>
        </div>
        <div>
          <p className="font-heading text-3xl font-bold text-foreground sm:text-4xl">
            <NumberTicker value={500} suffix=".000₫" />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Ngưỡng đơn hàng miễn phí giao nhanh toàn quốc
          </p>
        </div>
        <div>
          <p className="font-heading text-3xl font-bold text-foreground sm:text-4xl">
            <NumberTicker value={98} suffix="%" />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Khách hàng hài lòng với độ chuẩn phom nam Việt
          </p>
        </div>
      </section>

      {/* 3 Pillars */}
      <section className="py-14">
        <div className="mb-8 max-w-xl">
          <span className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
            TRIẾT LÝ THIẾT KẾ
          </span>
          <h2 className="font-heading mt-2 text-2xl font-semibold text-foreground sm:text-3xl">
            Ba trụ cột tạo nên bản sắc SIMMEN
          </h2>
        </div>

        <div className="grid gap-6 md:grid-cols-3">
          {CRAFT_PILLARS.map((pillar) => {
            const Icon = pillar.icon;
            return (
              <article
                key={pillar.title}
                className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6"
              >
                <div className="mb-4 inline-flex size-11 items-center justify-center rounded-xl bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
                  <Icon className="size-5" />
                </div>
                <h3 className="font-heading text-lg font-semibold text-foreground">
                  {pillar.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-[var(--sm-muted)]">
                  {pillar.description}
                </p>
              </article>
            );
          })}
        </div>
      </section>

      {/* 4 Tailoring Steps */}
      <section className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 sm:p-10">
        <span className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold)] uppercase">
          QUY TRÌNH MAY ĐO
        </span>
        <h2 className="font-heading mt-2 text-2xl font-semibold text-foreground sm:text-3xl">
          Từ cuộn sợi thô đến phom dáng hoàn thiện
        </h2>

        <div className="mt-8 grid gap-6 md:grid-cols-2 lg:grid-cols-4">
          {TAILORING_STEPS.map((item) => (
            <div
              key={item.step}
              className="space-y-2 border-t border-[var(--sm-border)] pt-4"
            >
              <span className="font-heading text-2xl font-bold text-[var(--sm-gold)]">
                {item.step}
              </span>
              <h3 className="text-sm font-semibold text-foreground">
                {item.title}
              </h3>
              <p className="text-xs leading-relaxed text-[var(--sm-muted)]">
                {item.detail}
              </p>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
