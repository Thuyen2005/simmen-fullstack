import { Suspense } from "react";
import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { ProductDetailClient } from "@/components/product-detail/product-detail-client";
import { BrandLoader } from "@/components/shared/brand-loader";
import { getCachedProductDetail } from "@/lib/cached-catalog";
import { resolveAssetUrl } from "@/lib/format";
import {
  buildBreadcrumbJsonLd,
  buildProductJsonLd,
  safeJsonLd,
  toAbsoluteUrl,
} from "@/lib/seo";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ id: string }>;
}): Promise<Metadata> {
  const { id } = await params;
  const numericId = /^\d+$/.test(id) ? Number.parseInt(id, 10) : 0;

  if (!Number.isSafeInteger(numericId) || numericId <= 0) {
    return {
      title: "Không tìm thấy sản phẩm",
      robots: { index: false, follow: false },
    };
  }

  const res = await getCachedProductDetail(numericId, 6);
  const product = res.data;

  if (!product) {
    return {
      title: "Không tìm thấy sản phẩm",
      robots: { index: false, follow: false },
    };
  }

  const description =
    product.description?.slice(0, 155) ||
    `${product.productName} thuộc dòng ${product.categoryName} tại SIMMEN Menswear — chuẩn phom nam giới Việt.`;
  const imageUrl = toAbsoluteUrl(resolveAssetUrl(product.image));
  const canonicalPath = `/products/${product.productId}`;

  return {
    title: product.productName,
    description,
    alternates: {
      canonical: canonicalPath,
    },
    openGraph: {
      type: "website",
      locale: "vi_VN",
      title: `${product.productName} | SIMMEN Menswear`,
      description,
      url: toAbsoluteUrl(canonicalPath),
      images: [
        {
          url: imageUrl,
          alt: product.productName,
        },
      ],
    },
    twitter: {
      card: "summary_large_image",
      title: `${product.productName} | SIMMEN Menswear`,
      description,
      images: [imageUrl],
    },
  };
}

async function ProductDetailLoader({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const numericId = /^\d+$/.test(id) ? Number.parseInt(id, 10) : 0;

  if (!Number.isSafeInteger(numericId) || numericId <= 0) {
    notFound();
  }

  const res = await getCachedProductDetail(numericId, 6);

  if (!res.data) {
    notFound();
  }

  const product = res.data;
  const breadcrumbItems = [
    { name: "Trang chủ", path: "/" },
    { name: "Bộ sưu tập", path: "/products" },
    ...(product.categoryId
      ? [
          {
            name: product.categoryName,
            path: `/products?categoryId=${product.categoryId}`,
          },
        ]
      : []),
    { name: product.productName, path: `/products/${product.productId}` },
  ];

  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{
          __html: safeJsonLd(buildProductJsonLd(product)),
        }}
      />
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{
          __html: safeJsonLd(buildBreadcrumbJsonLd(breadcrumbItems)),
        }}
      />
      <ProductDetailClient product={product} />
    </>
  );
}

export default function ProductDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  return (
    <Suspense fallback={<BrandLoader label="Đang tải chi tiết thiết kế..." />}>
      <ProductDetailLoader params={params} />
    </Suspense>
  );
}
