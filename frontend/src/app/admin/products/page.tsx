import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Quản lý Sản phẩm" };

export default function AdminProductsPage() {
  return (
    <RouteShell
      eyebrow="SIMMEN Admin"
      title="Quản lý Sản phẩm & Biến thể"
      description="Danh sách sản phẩm, upload ảnh và chỉnh sửa tồn kho từng biến thể Size/Màu."
      milestoneRef="F5-3 [P0]"
    />
  );
}
