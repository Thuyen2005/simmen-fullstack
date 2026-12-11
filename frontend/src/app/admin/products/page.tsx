import { Suspense } from "react";
import type { Metadata } from "next";
import { AdminProductsView } from "@/components/admin/admin-products-view";
import { BrandLoader } from "@/components/shared/brand-loader";

export const metadata: Metadata = {
  title: "Quản lý Sản phẩm",
};

export default function AdminProductsPage() {
  return (
    <Suspense fallback={<BrandLoader label="Đang tải danh sách sản phẩm..." />}>
      <AdminProductsView />
    </Suspense>
  );
}
