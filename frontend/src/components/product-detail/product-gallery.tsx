"use client";

import { useCallback, useEffect, useState, type MouseEvent } from "react";
import { ChevronLeft, ChevronRight, Expand } from "lucide-react";
import { useReducedMotion } from "motion/react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { SimmenImage } from "@/components/shared/simmen-image";
import { cn } from "@/lib/utils";
import type { ProductImageDto } from "@/types/api";

interface ProductGalleryProps {
  images: ProductImageDto[];
  productName: string;
}

export function ProductGallery({ images, productName }: ProductGalleryProps) {
  const prefersReduced = useReducedMotion();
  const safeImages: ProductImageDto[] =
    images.length > 0
      ? images
      : [
          {
            imageId: null,
            imageUrl: "/images_simmen/default.jpg",
            altText: productName,
            sortOrder: 0,
            primary: true,
          },
        ];

  const [activeIndex, setActiveIndex] = useState(0);
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const [zoomOrigin, setZoomOrigin] = useState<{ x: number; y: number } | null>(
    null
  );

  const boundedIndex =
    activeIndex >= 0 && activeIndex < safeImages.length ? activeIndex : 0;
  const activeImage = safeImages[boundedIndex];

  const goPrev = useCallback(() => {
    setActiveIndex((i) => (i - 1 + safeImages.length) % safeImages.length);
  }, [safeImages.length]);

  const goNext = useCallback(() => {
    setActiveIndex((i) => (i + 1) % safeImages.length);
  }, [safeImages.length]);

  useEffect(() => {
    if (!lightboxOpen || safeImages.length <= 1) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "ArrowLeft") {
        e.preventDefault();
        goPrev();
      } else if (e.key === "ArrowRight") {
        e.preventDefault();
        goNext();
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [lightboxOpen, safeImages.length, goPrev, goNext]);

  const handleMouseMove = (e: MouseEvent<HTMLDivElement>) => {
    if (prefersReduced) return;
    const rect = e.currentTarget.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    const x = Math.min(
      100,
      Math.max(0, ((e.clientX - rect.left) / rect.width) * 100)
    );
    const y = Math.min(
      100,
      Math.max(0, ((e.clientY - rect.top) / rect.height) * 100)
    );
    setZoomOrigin({ x, y });
  };

  return (
    <div className="space-y-4">
      {/* Main Frame */}
      <div
        onMouseMove={handleMouseMove}
        onMouseLeave={() => setZoomOrigin(null)}
        onClick={() => setLightboxOpen(true)}
        role="button"
        tabIndex={0}
        onKeyDown={(e) => {
          if (e.key === "Enter" || e.key === " ") {
            e.preventDefault();
            setLightboxOpen(true);
          }
        }}
        aria-label={`Phóng to ảnh ${productName}`}
        className="group relative aspect-[4/5] cursor-zoom-in overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]"
      >
        <SimmenImage
          src={activeImage.imageUrl}
          alt={activeImage.altText || productName}
          fill
          priority
          sizes="(max-width: 1024px) 100vw, 50vw"
          style={
            zoomOrigin
              ? {
                  transformOrigin: `${zoomOrigin.x}% ${zoomOrigin.y}%`,
                  transform: "scale(1.65)",
                }
              : undefined
          }
          className="object-cover transition-transform duration-200 ease-out"
        />

        <span
          aria-hidden="true"
          className="pointer-events-none absolute right-3.5 bottom-3.5 inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)]/90 px-3 py-1.5 text-xs font-medium text-foreground shadow-sm backdrop-blur-sm transition-transform group-hover:scale-105"
        >
          <Expand className="size-3.5 text-[var(--sm-gold)]" />
          <span>Phóng to</span>
        </span>
      </div>

      {/* Thumbnails */}
      {safeImages.length > 1 ? (
        <div
          className="grid grid-cols-5 gap-2.5 sm:gap-3"
          role="list"
          aria-label="Ảnh thu nhỏ sản phẩm"
        >
          {safeImages.map((img, idx) => {
            const selected = idx === boundedIndex;
            return (
              <button
                key={`${img.imageId ?? "main"}-${idx}`}
                type="button"
                onClick={() => setActiveIndex(idx)}
                aria-label={`Xem góc chụp ${idx + 1}`}
                aria-current={selected ? "true" : undefined}
                className={cn(
                  "relative aspect-[4/5] overflow-hidden rounded-xl border bg-[var(--sm-surface)] transition-all",
                  selected
                    ? "border-[var(--sm-gold)] ring-2 ring-[var(--sm-gold)]/40"
                    : "border-[var(--sm-border)] opacity-75 hover:opacity-100"
                )}
              >
                <SimmenImage
                  src={img.imageUrl}
                  alt={img.altText || `${productName} ${idx + 1}`}
                  fill
                  sizes="120px"
                  className="object-cover"
                />
              </button>
            );
          })}
        </div>
      ) : null}

      {/* Lightbox Dialog */}
      <Dialog open={lightboxOpen} onOpenChange={setLightboxOpen}>
        <DialogContent className="max-w-3xl overflow-hidden p-3 sm:max-w-3xl sm:p-5">
          <DialogHeader className="sr-only">
            <DialogTitle>{productName}</DialogTitle>
            <DialogDescription>
              Trình xem ảnh chi tiết toàn màn hình ({boundedIndex + 1} /{" "}
              {safeImages.length})
            </DialogDescription>
          </DialogHeader>

          <div className="relative aspect-[4/5] max-h-[78vh] w-full overflow-hidden rounded-xl bg-muted">
            <SimmenImage
              src={activeImage.imageUrl}
              alt={activeImage.altText || productName}
              fill
              sizes="(max-width: 768px) 95vw, 760px"
              className="object-contain"
            />

            {safeImages.length > 1 ? (
              <>
                <button
                  type="button"
                  onClick={goPrev}
                  aria-label="Ảnh trước"
                  className="absolute top-1/2 left-3 inline-flex size-10 -translate-y-1/2 items-center justify-center rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)]/90 text-foreground shadow-md transition-colors hover:border-[var(--sm-gold)]"
                >
                  <ChevronLeft className="size-5" />
                </button>
                <button
                  type="button"
                  onClick={goNext}
                  aria-label="Ảnh tiếp theo"
                  className="absolute top-1/2 right-3 inline-flex size-10 -translate-y-1/2 items-center justify-center rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)]/90 text-foreground shadow-md transition-colors hover:border-[var(--sm-gold)]"
                >
                  <ChevronRight className="size-5" />
                </button>
                <span className="sm-tabular absolute bottom-3 left-1/2 -translate-x-1/2 rounded-full bg-black/70 px-3 py-1 text-xs font-medium text-white">
                  {boundedIndex + 1} / {safeImages.length}
                </span>
              </>
            ) : null}
          </div>
        </DialogContent>
      </Dialog>
    </div>
  );
}
