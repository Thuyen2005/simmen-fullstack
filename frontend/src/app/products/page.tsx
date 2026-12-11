import { Suspense } from "react";
import type { Metadata } from "next";
import { CatalogSkeleton } from "@/components/catalog/catalog-skeleton";
import { CatalogView } from "@/components/catalog/catalog-view";
import {
  buildCatalogApiPath,
  parseCatalogSearchParams,
} from "@/lib/catalog-query";
import { buildBreadcrumbJsonLd, safeJsonLd, toAbsoluteUrl } from "@/lib/seo";
import { serverApiGet } from "@/lib/server-api";
import type { CategoryDto, ProductCatalogResponse } from "@/types/api";

export const metadata: Metadata = {
  title: "Bộ sưu tập Sản phẩm",
  description:
    "Khám phá toàn bộ thiết kế Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer SIMMEN với bộ lọc đa chiều theo danh mục, kích cỡ và khoảng giá.",
  alternates: {
    canonical: "/products",
  },
  openGraph: {
    type: "website",
    locale: "vi_VN",
    title: "Bộ sưu tập Sản phẩm | SIMMEN Menswear",
    description:
      "Khám phá toàn bộ thiết kế Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer SIMMEN.",
    url: toAbsoluteUrl("/products"),
    images: [
      {
        url: toAbsoluteUrl("/images_simmen/banner_1.jpg"),
        width: 1200,
        height: 630,
        alt: "Bộ sưu tập SIMMEN Menswear",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "Bộ sưu tập Sản phẩm | SIMMEN Menswear",
    description:
      "Khám phá toàn bộ thiết kế Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer SIMMEN.",
    images: [toAbsoluteUrl("/images_simmen/banner_1.jpg")],
  },
};

async function CatalogContent({
  searchParams,
}: {
  searchParams: Promise<Record<string, string | string[] | undefined>>;
}) {
  const rawParams = await searchParams;
  const filters = parseCatalogSearchParams(rawParams);

  const [catalogRes, categoriesRes] = await Promise.all([
    serverApiGet<ProductCatalogResponse>(buildCatalogApiPath(filters, 12)),
    serverApiGet<CategoryDto[]>("/api/v1/categories"),
  ]);

  const categories = categoriesRes.data ?? [];
  const activeCategory =
    filters.categoryId !== undefined
      ? categories.find((c) => c.categoryId === filters.categoryId)
      : undefined;

  const breadcrumbs = [
    { name: "Trang chủ", path: "/" },
    { name: "Bộ sưu tập", path: "/products" },
    ...(activeCategory
      ? [
          {
            name: activeCategory.categoryName,
            path: `/products?category=${activeCategory.categoryId}`,
          },
        ]
      : []),
  ];

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14">
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{
          __html: safeJsonLd(buildBreadcrumbJsonLd(breadcrumbs)),
        }}
      />
      <header className="mb-10 border-b border-[var(--sm-border)] pb-8">
        <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          SIMMEN ARCHIVE
        </span>
        <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          {activeCategory
            ? activeCategory.categoryName
            : filters.q
              ? `Kết quả cho "${filters.q}"`
              : "Bộ sưu tập Thiết kế"}
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-[var(--sm-muted)]">
          {activeCategory?.description ||
            "Phom dáng may đo tinh chuẩn cho vóc dáng nam giới Việt — chọn lọc chất liệu thoáng nhẹ, giữ đứng dáng suốt ngày dài."}
        </p>
      </header>

      <CatalogView
        catalog={catalogRes.data}
        categories={categories}
        filters={filters}
        error={catalogRes.error}
      />
    </div>
  );
}

export default function ProductsPage({
  searchParams,
}: {
  searchParams: Promise<Record<string, string | string[] | undefined>>;
}) {
  return (
    <Suspense fallback={<CatalogSkeleton />}>
      <CatalogContent searchParams={searchParams} />
    </Suspense>
  );
}
