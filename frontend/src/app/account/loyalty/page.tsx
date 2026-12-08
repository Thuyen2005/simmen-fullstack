import type { Metadata } from "next";
import { LoyaltyView } from "@/components/account/loyalty-view";

export const metadata: Metadata = {
  title: "Điểm thưởng SIMMEN Points",
  description:
    "Theo dõi hạng thành viên, lịch sử tích điểm và đổi Voucher SIMMEN.",
};

export default function AccountLoyaltyPage() {
  return <LoyaltyView />;
}
