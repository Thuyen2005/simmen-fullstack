import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Quản lý Khách hàng" };

export default function AdminUsersPage() {
  return (
    <RouteShell
      eyebrow="SIMMEN Admin"
      title="Quản lý Tài khoản Khách hàng"
      description="Tìm kiếm khách hàng, khóa/mở khóa tài khoản và phân quyền quản trị."
      milestoneRef="F5-4 [P1]"
    />
  );
}
