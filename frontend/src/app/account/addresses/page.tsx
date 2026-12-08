import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Sổ địa chỉ giao hàng" };

export default function AccountAddressesPage() {
  return (
    <RouteShell
      eyebrow="Tài khoản SIMMEN"
      title="Sổ địa chỉ giao hàng"
      description="Quản lý danh sách địa chỉ nhận hàng mặc định."
      milestoneRef="F4-2 [P1]"
    />
  );
}
