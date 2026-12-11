import { Suspense } from "react";
import { EditorialMarquee } from "@/components/motion/editorial-marquee";
import { BrandStorySection } from "@/components/home/brand-story-section";
import { CategoryBento } from "@/components/home/category-bento";
import { HeroCarousel } from "@/components/home/hero-carousel";
import { HomeSkeleton } from "@/components/home/home-skeleton";
import { ProductShowcaseGrid } from "@/components/home/product-showcase-grid";
import { VoucherStrip } from "@/components/home/voucher-strip";
import { EmptyState } from "@/components/shared/empty-state";
import {
  buildOrganizationJsonLd,
  buildWebsiteJsonLd,
  safeJsonLd,
} from "@/lib/seo";
import { serverApiGet } from "@/lib/server-api";
import type { HomeCatalogResponse } from "@/types/api";

async function HomeCatalogStream() {
  const { data, error } = await serverApiGet<HomeCatalogResponse>("/api/v1/home");

  if (!data) {
    return (
      <>
        <HeroCarousel />
        <EditorialMarquee />
        <section className="mx-auto max-w-7xl px-4 py-14 sm:px-6">
          <EmptyState
            title="Chưa thể tải bộ sưu tập"
            description={
              error ||
              "Máy chủ dữ liệu đang khởi động. Vui lòng thử tải lại trang sau giây lát."
            }
            actionLabel="Xem danh mục sản phẩm"
            actionHref="/products"
          />
        </section>
      </>
    );
  }

  const bestSellers =
    data.bestSellingProducts.length > 0
      ? data.bestSellingProducts.slice(0, 8)
      : data.featuredProducts;

  return (
    <>
      <HeroCarousel />
      <EditorialMarquee />
      <CategoryBento categories={data.categories} />
      <ProductShowcaseGrid
        eyebrow="Lựa chọn hàng đầu"
        title="Thiết Kế Tiêu Biểu & Bán Chạy"
        viewAllHref="/products"
        viewAllLabel="Khám phá toàn bộ"
        products={bestSellers}
        badgeLabel="Bán chạy"
      />
      <ProductShowcaseGrid
        id="new-arrivals"
        eyebrow="New Arrivals"
        title="Hàng Mới Về Cửa Hàng"
        viewAllHref="/products?sort=newest"
        viewAllLabel="Xem hàng mới"
        products={data.newestProducts.slice(0, 8)}
        badgeLabel="Mới"
      />
      <VoucherStrip vouchers={data.activeVouchers} />
    </>
  );
}

export default function HomePage() {
  const orgJsonLd = safeJsonLd(buildOrganizationJsonLd());
  const siteJsonLd = safeJsonLd(buildWebsiteJsonLd());

  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: orgJsonLd }}
      />
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: siteJsonLd }}
      />
      <Suspense fallback={<HomeSkeleton />}>
        <HomeCatalogStream />
      </Suspense>
      <BrandStorySection />
    </>
  );
}
