import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Quản lý Danh mục" };

export default function AdminCategoriesPage() {
  return (
    <RouteShell
      eyebrow="SIMMEN Admin"
      title="Quản lý Danh mục Sản phẩm"
      description="Tạo, chỉnh sửa và kiểm tra ràng buộc danh mục đang kinh doanh."
      milestoneRef="F5-3 [P0]"
    />
  );
}
