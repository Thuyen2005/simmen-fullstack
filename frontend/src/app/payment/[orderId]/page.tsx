import { Suspense } from "react";
import type { Metadata } from "next";
import { PaymentView } from "@/components/payment/payment-view";
import { EmptyState } from "@/components/shared/empty-state";

export const metadata: Metadata = {
  title: "Thanh toán đơn hàng",
  description:
    "Thanh toán đơn hàng SIMMEN qua mã VietQR động hoặc cổng VNPay an toàn.",
};

async function PaymentRouteResolver({
  params,
}: {
  params: Promise<{ orderId: string }>;
}) {
  const { orderId } = await params;
  const numericId = /^\d+$/.test(orderId) ? Number.parseInt(orderId, 10) : 0;

  if (!Number.isSafeInteger(numericId) || numericId <= 0) {
    return (
      <section className="mx-auto max-w-3xl px-4 py-14 sm:px-6">
        <EmptyState
          title="Mã đơn hàng không hợp lệ"
          description="Vui lòng kiểm tra lại đường dẫn thanh toán từ trang đơn hàng."
          actionLabel="Quay về cửa hàng"
          actionHref="/products"
        />
      </section>
    );
  }

  return <PaymentView orderId={numericId} />;
}

function PaymentFallback() {
  return (
    <section className="mx-auto max-w-5xl px-4 py-10 sm:px-6">
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="h-96 animate-pulse rounded-3xl bg-muted lg:col-span-6" />
        <div className="h-96 animate-pulse rounded-3xl bg-muted lg:col-span-6" />
      </div>
    </section>
  );
}

export default function PaymentPage({
  params,
}: {
  params: Promise<{ orderId: string }>;
}) {
  return (
    <Suspense fallback={<PaymentFallback />}>
      <PaymentRouteResolver params={params} />
    </Suspense>
  );
}
