import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Điểm thưởng SIMMEN Points" };

export default function AccountLoyaltyPage() {
  return (
    <RouteShell
      eyebrow="Thành viên SIMMEN"
      title="Điểm thưởng & Hạng thành viên"
      description="Theo dõi điểm thưởng SIMMEN Points và đổi voucher ưu đãi."
      milestoneRef="F4-2 [P1]"
    />
  );
}
