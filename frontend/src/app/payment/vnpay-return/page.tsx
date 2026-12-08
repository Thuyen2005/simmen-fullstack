import { Suspense } from "react";
import type { Metadata } from "next";
import { VnpayReturnView } from "@/components/payment/vnpay-return-view";

export const metadata: Metadata = {
  title: "Kết quả thanh toán VNPay",
  description: "Xác thực kết quả giao dịch trả về từ cổng thanh toán VNPay.",
};

export default function VnpayReturnPage() {
  return (
    <section className="mx-auto max-w-4xl px-4 py-14 sm:px-6">
      <Suspense
        fallback={
          <div className="mx-auto h-64 max-w-lg animate-pulse rounded-3xl bg-muted" />
        }
      >
        <VnpayReturnView />
      </Suspense>
    </section>
  );
}
