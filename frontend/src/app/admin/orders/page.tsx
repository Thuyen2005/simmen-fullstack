import { Suspense } from "react";
import type { Metadata } from "next";
import { AdminOrdersView } from "@/components/admin/admin-orders-view";
import { BrandLoader } from "@/components/shared/brand-loader";

export const metadata: Metadata = { title: "Quản lý Đơn hàng" };

export default function AdminOrdersPage() {
  return (
    <Suspense fallback={<BrandLoader label="Đang tải danh sách đơn hàng..." />}>
      <AdminOrdersView />
    </Suspense>
  );
}
