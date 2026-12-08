import type { Metadata } from "next";
import { AccountOverviewView } from "@/components/account/account-overview-view";

export const metadata: Metadata = {
  title: "Tài khoản của tôi",
  description: "Tổng quan tài khoản thành viên, đơn hàng và ưu đãi SIMMEN.",
};

export default function AccountPage() {
  return <AccountOverviewView />;
}
