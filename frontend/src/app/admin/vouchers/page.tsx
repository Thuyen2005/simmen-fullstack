import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Quản lý Mã giảm giá" };

export default function AdminVouchersPage() {
  return (
    <RouteShell
      eyebrow="SIMMEN Admin"
      title="Quản lý Mã giảm giá"
      description="Tạo, chỉnh sửa và bật/tắt chiến dịch mã ưu đãi SIMMEN."
      milestoneRef="F5-4 [P1]"
    />
  );
}
