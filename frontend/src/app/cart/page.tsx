import { Suspense } from "react";
import type { Metadata } from "next";
import { CartPageView } from "@/components/cart/cart-page-view";
import { BrandLoader } from "@/components/shared/brand-loader";
import { serverApiGet } from "@/lib/server-api";
import type { ProductCatalogResponse } from "@/types/api";

export const metadata: Metadata = {
  title: "Giỏ hàng",
  description:
    "Quản lý giỏ hàng, cập nhật số lượng tồn kho thời gian thực và theo dõi tiến độ miễn phí giao hàng SIMMEN.",
};

async function CartPageContent() {
  const upsellRes = await serverApiGet<ProductCatalogResponse>(
    "/api/v1/products?sort=price_asc&page=1&pageSize=6"
  );
  const upsellProducts = upsellRes.data?.products.items ?? [];
  return <CartPageView upsellProducts={upsellProducts} />;
}

export default function CartPage() {
  return (
    <Suspense fallback={<BrandLoader label="Đang tải giỏ hàng..." />}>
      <CartPageContent />
    </Suspense>
  );
}
