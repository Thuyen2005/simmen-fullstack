"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { AnimatePresence, motion, useReducedMotion } from "motion/react";
import { NumberTicker } from "@/components/motion/number-ticker";
import { SheenLink } from "@/components/motion/sheen-button";
import { SM_EASE, SM_SPRING } from "@/components/motion/motion-config";
import { SimmenImage } from "@/components/shared/simmen-image";

interface HeroSlide {
  eyebrow: string;
  titlePrefix: string;
  titleItalic: string;
  titleSuffix: string;
  description: string;
  ctaLabel: string;
  ctaHref: string;
  secondaryLabel: string;
  secondaryHref: string;
  image: string;
  imageAlt: string;
}

const SLIDES: HeroSlide[] = [
  {
    eyebrow: "Bộ sưu tập Thu Đông 2026",
    titlePrefix: "PHONG CÁCH QUÝ ÔNG — ",
    titleItalic: "Chuẩn Mực",
    titleSuffix: " TỐI GIẢN",
    description:
      "Khám phá thiết kế Blazer, Polo dệt kim, Sơ mi Oxford và Quần Tây Sidetab chuẩn phom dáng nam giới Việt.",
    ctaLabel: "Khám phá ngay",
    ctaHref: "/products",
    secondaryLabel: "Hàng mới về",
    secondaryHref: "#new-arrivals",
    image: "/images_simmen/sp21.jpg",
    imageAlt: "Blazer Nam Hàn Quốc Đen SIMMEN",
  },
  {
    eyebrow: "Sợi tre tự nhiên thoáng khí",
    titlePrefix: "SƠ MI OXFORD & ",
    titleItalic: "Bamboo",
    titleSuffix: " CHỐNG NHĂN",
    description:
      "Giữ vẻ chỉn chu suốt ngày dài từ văn phòng đến những buổi gặp gỡ đối tác với đường cắt may sắc sảo.",
    ctaLabel: "Xem Áo Sơ Mi",
    ctaHref: "/products?categoryId=2",
    secondaryLabel: "Tìm showroom",
    secondaryHref: "/showrooms",
    image: "/images_simmen/sp05.jpg",
    imageAlt: "Áo Sơ Mi Trắng Oxford Slimfit SIMMEN",
  },
  {
    eyebrow: "Đường ly sắc nét cả ngày",
    titlePrefix: "QUẦN TÂY ",
    titleItalic: "Sidetab",
    titleSuffix: " & KAKI SLIMFIT",
    description:
      "Thiết kế cạp tăng đơ sidetab tinh gọn không cần thắt lưng, co giãn nhẹ thoải mái trong mọi chuyển động.",
    ctaLabel: "Xem Quần Tây Âu",
    ctaHref: "/products?categoryId=4",
    secondaryLabel: "Nhận ưu đãi",
    secondaryHref: "/vouchers",
    image: "/images_simmen/sp13.jpg",
    imageAlt: "Quần Tây Nam Sidetab Đen Tuyền SIMMEN",
  },
];

export function HeroCarousel() {
  const prefersReduced = useReducedMotion();
  const [index, setIndex] = useState(0);
  const [paused, setPaused] = useState(false);

  useEffect(() => {
    if (paused || prefersReduced) {
      return;
    }
    const timer = setInterval(() => {
      setIndex((prev) => (prev + 1) % SLIDES.length);
    }, 6000);
    return () => clearInterval(timer);
  }, [paused, prefersReduced]);

  const slide = SLIDES[index];

  const handlePrev = () => {
    setIndex((prev) => (prev - 1 + SLIDES.length) % SLIDES.length);
  };

  const handleNext = () => {
    setIndex((prev) => (prev + 1) % SLIDES.length);
  };

  return (
    <section
      className="mx-auto max-w-7xl px-4 pt-6 pb-8 sm:px-6 lg:pt-8 lg:pb-12"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
    >
      <div className="relative overflow-hidden rounded-3xl border border-white/10 bg-[var(--sm-obsidian)] text-[#faf9f6] shadow-xl">
        {/* Champagne Gold ambient glow */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(184,146,74,0.20),transparent_55%)]"
        />

        <div className="relative grid items-center gap-8 px-6 py-10 sm:px-10 sm:py-12 lg:grid-cols-12 lg:gap-10 lg:px-14 lg:py-14">
          <div className="lg:col-span-7">
            <AnimatePresence mode="wait">
              <motion.div
                key={index}
                initial={
                  prefersReduced ? false : { opacity: 0, y: 12 }
                }
                animate={{ opacity: 1, y: 0 }}
                exit={prefersReduced ? undefined : { opacity: 0, y: -8 }}
                transition={{ duration: 0.42, ease: SM_EASE }}
              >
                <span className="inline-flex items-center gap-2 rounded-full border border-[var(--sm-gold-light)]/35 bg-white/5 px-3.5 py-1 text-[11px] font-medium tracking-[0.2em] text-[var(--sm-gold-light)] uppercase">
                  {slide.eyebrow}
                </span>

                <h1 className="font-heading mt-5 text-3xl leading-[1.12] font-semibold tracking-tight text-[#faf9f6] sm:text-4xl lg:text-5xl">
                  {slide.titlePrefix}
                  <em className="font-italic text-[var(--sm-gold-light)]">
                    {slide.titleItalic}
                  </em>
                  {slide.titleSuffix}
                </h1>

                <p className="mt-4 max-w-xl text-sm leading-relaxed text-[#d3cfc7] sm:text-base">
                  {slide.description}
                </p>

                <div className="mt-7 flex flex-wrap items-center gap-3.5">
                  <SheenLink href={slide.ctaHref} variant="gold">
                    <span>{slide.ctaLabel}</span>
                    <ChevronRight className="size-4" strokeWidth={1.6} />
                  </SheenLink>

                  <Link
                    href={slide.secondaryHref}
                    className="inline-flex items-center justify-center rounded-full border border-white/25 px-5 py-2.5 text-sm font-medium text-[#faf9f6] transition-colors hover:border-[var(--sm-gold-light)] hover:text-[var(--sm-gold-light)]"
                  >
                    {slide.secondaryLabel}
                  </Link>
                </div>
              </motion.div>
            </AnimatePresence>

            {/* Editorial KPI Strip */}
            <div className="mt-8 grid max-w-lg grid-cols-3 gap-3 border-t border-white/10 pt-6">
              <div>
                <div className="font-heading text-xl font-semibold text-white sm:text-2xl">
                  <NumberTicker value={24} suffix="+" formatLocale={false} />
                </div>
                <p className="mt-0.5 text-[11px] text-[#b4afa6] sm:text-xs">
                  Thiết kế tinh tuyển
                </p>
              </div>
              <div>
                <div className="font-heading text-xl font-semibold text-white sm:text-2xl">
                  <NumberTicker value={98} suffix="%" formatLocale={false} />
                </div>
                <p className="mt-0.5 text-[11px] text-[#b4afa6] sm:text-xs">
                  Chuẩn phom nam Việt
                </p>
              </div>
              <div>
                <div className="font-heading text-xl font-semibold text-white sm:text-2xl">
                  <NumberTicker
                    value={30}
                    suffix=" Ngày"
                    formatLocale={false}
                  />
                </div>
                <p className="mt-0.5 text-[11px] text-[#b4afa6] sm:text-xs">
                  Đổi size miễn phí
                </p>
              </div>
            </div>
          </div>

          <div className="lg:col-span-5">
            <AnimatePresence mode="wait">
              <motion.div
                key={`img-${index}`}
                initial={
                  prefersReduced ? false : { opacity: 0, scale: 0.98 }
                }
                animate={{ opacity: 1, scale: 1 }}
                exit={prefersReduced ? undefined : { opacity: 0, scale: 0.98 }}
                transition={{ duration: 0.45, ease: SM_EASE }}
                className="relative mx-auto aspect-[4/5] w-full max-w-[360px] overflow-hidden rounded-2xl border border-white/15 bg-black/20 shadow-2xl"
              >
                <SimmenImage
                  src={slide.image}
                  alt={slide.imageAlt}
                  fill
                  priority={index === 0}
                  sizes="(max-width: 1024px) 90vw, 360px"
                  className="object-cover"
                />
              </motion.div>
            </AnimatePresence>
          </div>
        </div>

        {/* Slide Controls */}
        <div className="relative flex items-center justify-between border-t border-white/10 px-6 py-3.5 sm:px-10 lg:px-14">
          <div className="flex items-center gap-2" role="tablist" aria-label="Chọn lookbook">
            {SLIDES.map((s, idx) => {
              const active = idx === index;
              return (
                <button
                  key={s.titleItalic}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  aria-label={`Lookbook ${idx + 1}: ${s.eyebrow}`}
                  onClick={() => setIndex(idx)}
                  className="relative h-2 rounded-full transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--sm-gold-light)]"
                  style={{ width: active ? "2rem" : "0.65rem" }}
                >
                  <span className="absolute inset-0 rounded-full bg-white/25" />
                  {active ? (
                    prefersReduced ? (
                      <span className="absolute inset-0 rounded-full bg-[var(--sm-gold-light)]" />
                    ) : (
                      <motion.span
                        layoutId="hero-slide-dot"
                        transition={SM_SPRING}
                        className="absolute inset-0 rounded-full bg-[var(--sm-gold-light)]"
                      />
                    )
                  ) : null}
                </button>
              );
            })}
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={handlePrev}
              aria-label="Lookbook trước"
              className="inline-flex size-8 items-center justify-center rounded-full border border-white/20 text-[#faf9f6] transition-colors hover:border-[var(--sm-gold-light)] hover:text-[var(--sm-gold-light)]"
            >
              <ChevronLeft className="size-4" />
            </button>
            <button
              type="button"
              onClick={handleNext}
              aria-label="Lookbook tiếp theo"
              className="inline-flex size-8 items-center justify-center rounded-full border border-white/20 text-[#faf9f6] transition-colors hover:border-[var(--sm-gold-light)] hover:text-[var(--sm-gold-light)]"
            >
              <ChevronRight className="size-4" />
            </button>
          </div>
        </div>
      </div>
    </section>
  );
}
