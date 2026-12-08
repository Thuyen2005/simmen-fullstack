import { Suspense } from "react";
import type { Metadata } from "next";
import { OrdersListView } from "@/components/account/orders-list-view";

export const metadata: Metadata = {
  title: "Đơn hàng của tôi",
  description: "Theo dõi, lọc trạng thái và xem chi tiết đơn hàng SIMMEN.",
};

export default function AccountOrdersPage() {
  return (
    <Suspense
      fallback={
        <div className="space-y-4">
          <div className="h-32 animate-pulse rounded-3xl bg-muted" />
          <div className="h-28 animate-pulse rounded-3xl bg-muted" />
        </div>
      }
    >
      <OrdersListView />
    </Suspense>
  );
}
