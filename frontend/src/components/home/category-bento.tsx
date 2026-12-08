import Link from "next/link";
import { ArrowUpRight } from "lucide-react";
import { Reveal } from "@/components/motion/reveal";
import { SimmenImage } from "@/components/shared/simmen-image";
import type { CategoryDto } from "@/types/api";

export function CategoryBento({ categories }: { categories: CategoryDto[] }) {
  if (categories.length === 0) {
    return null;
  }

  return (
    <section className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:py-20">
      <Reveal>
        <div className="mb-8 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
          <div>
            <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              Danh mục tinh tuyển
            </span>
            <h2 className="font-heading mt-2 text-2xl font-semibold tracking-tight text-foreground sm:text-3xl">
              Tủ Đồ Quý Ông Đương Đại
            </h2>
          </div>
          <p className="max-w-md text-sm text-[var(--sm-muted)]">
            Từ áo Polo dệt kim thoáng khí đến Blazer cắt may chuẩn phom, từng
            dòng sản phẩm được hoàn thiện cho nhịp sống hiện đại.
          </p>
        </div>
      </Reveal>

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-12">
        {categories.map((cat, idx) => {
          const isFeaturedTile = idx < 2;
          return (
            <Link
              key={cat.categoryId}
              href={`/products?categoryId=${cat.categoryId}`}
              className={
                isFeaturedTile
                  ? "group relative col-span-2 aspect-[16/10] overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] lg:col-span-6"
                  : "group relative col-span-1 aspect-[4/5] overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] lg:col-span-3"
              }
            >
              <SimmenImage
                src={cat.coverImage}
                alt={cat.categoryName}
                fill
                sizes={
                  isFeaturedTile
                    ? "(max-width: 1024px) 100vw, 50vw"
                    : "(max-width: 1024px) 50vw, 25vw"
                }
                className="object-cover transition-transform duration-700 ease-out group-hover:scale-[1.05]"
              />
              <div
                aria-hidden="true"
                className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/25 to-transparent transition-opacity duration-300 group-hover:from-black/85"
              />

              <div className="absolute inset-x-0 bottom-0 flex items-end justify-between gap-2 p-4 sm:p-5">
                <div>
                  <span className="text-[11px] font-medium tracking-[0.18em] text-[var(--sm-gold-light)] uppercase sm-tabular">
                    {cat.productCount} thiết kế
                  </span>
                  <h3 className="font-heading mt-1 text-lg font-semibold text-white sm:text-xl">
                    {cat.categoryName}
                  </h3>
                </div>

                <span className="inline-flex size-8 shrink-0 items-center justify-center rounded-full border border-white/25 bg-white/10 text-white backdrop-blur-sm transition-transform duration-300 group-hover:translate-x-0.5 group-hover:-translate-y-0.5 group-hover:border-[var(--sm-gold-light)] group-hover:text-[var(--sm-gold-light)]">
                  <ArrowUpRight className="size-4" />
                </span>
              </div>
            </Link>
          );
        })}
      </div>
    </section>
  );
}
