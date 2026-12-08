import { Suspense } from "react";
import type { Metadata } from "next";
import { ProductDetailClient } from "@/components/product-detail/product-detail-client";
import { BrandLoader } from "@/components/shared/brand-loader";
import { EmptyState } from "@/components/shared/empty-state";
import { serverApiGet } from "@/lib/server-api";
import type { ProductDetailResponse } from "@/types/api";

export const metadata: Metadata = {
  title: "Chi tiết Sản phẩm",
  description:
    "Khám phá chi tiết chất liệu, bảng chọn size thông minh, tồn kho thực từng biến thể màu và đánh giá khách hàng SIMMEN.",
};

async function ProductDetailLoader({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const numericId = /^\d+$/.test(id) ? Number.parseInt(id, 10) : 0;

  if (!Number.isSafeInteger(numericId) || numericId <= 0) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6">
        <EmptyState
          title="Không tìm thấy thiết kế này"
          description="Mã sản phẩm không hợp lệ hoặc sản phẩm đã ngừng kinh doanh."
          actionLabel="Quay lại bộ sưu tập"
          actionHref="/products"
        />
      </div>
    );
  }

  const res = await serverApiGet<ProductDetailResponse>(
    `/api/v1/products/${numericId}?reviewPage=1&reviewSize=6`
  );

  if (!res.data) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6">
        <EmptyState
          title="Không tìm thấy thiết kế này"
          description={
            res.error ||
            "Thiết kế bạn tìm kiếm hiện không còn kinh doanh hoặc tạm thời không khả dụng."
          }
          actionLabel="Khám phá bộ sưu tập"
          actionHref="/products"
        />
      </div>
    );
  }

  return <ProductDetailClient product={res.data} />;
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
