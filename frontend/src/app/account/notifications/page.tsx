import type { Metadata } from "next";
import { NotificationsView } from "@/components/account/notifications-view";

export const metadata: Metadata = {
  title: "Thông báo & Đánh giá",
};

export default function AccountNotificationsPage() {
  return <NotificationsView />;
}
