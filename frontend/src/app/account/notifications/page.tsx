import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Trung tâm thông báo" };

export default function AccountNotificationsPage() {
  return (
    <RouteShell
      eyebrow="Thông báo SIMMEN"
      title="Trung tâm thông báo đơn hàng"
      description="Cập nhật trạng thái đơn hàng, ưu đãi thành viên và tích điểm SIMMEN."
      milestoneRef="F4-3 [P1]"
    />
  );
}
