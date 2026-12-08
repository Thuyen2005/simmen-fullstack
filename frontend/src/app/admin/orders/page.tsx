import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Quản lý Đơn hàng" };

export default function AdminOrdersPage() {
  return (
    <RouteShell
      eyebrow="SIMMEN Admin"
      title="Quản lý Đơn hàng & Giao vận"
      description="Lọc đơn hàng, cập nhật trạng thái giao hàng, hoàn kho và in phiếu giao hàng."
      milestoneRef="F5-4 [P1]"
    />
  );
}
