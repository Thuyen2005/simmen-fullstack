import { Suspense } from "react";
import type { Metadata } from "next";
import { OrderDetailView } from "@/components/account/order-detail-view";
import { EmptyState } from "@/components/shared/empty-state";

export const metadata: Metadata = {
  title: "Chi tiết đơn hàng",
  description: "Xem tiến trình giao hàng, mua lại hoặc in hóa đơn đơn hàng SIMMEN.",
};

async function OrderDetailResolver({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const numericId = /^\d+$/.test(id) ? Number.parseInt(id, 10) : 0;

  if (!Number.isSafeInteger(numericId) || numericId <= 0) {
    return (
      <EmptyState
        title="Mã đơn hàng không hợp lệ"
        description="Vui lòng kiểm tra lại mã đơn hàng trong lịch sử mua sắm."
        actionLabel="Quay lại đơn hàng của tôi"
        actionHref="/account/orders"
      />
    );
  }

  return <OrderDetailView orderId={numericId} />;
}

export default function AccountOrderDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  return (
    <Suspense
      fallback={
        <div className="space-y-4">
          <div className="h-44 animate-pulse rounded-3xl bg-muted" />
          <div className="h-64 animate-pulse rounded-3xl bg-muted" />
        </div>
      }
    >
      <OrderDetailResolver params={params} />
    </Suspense>
  );
}
