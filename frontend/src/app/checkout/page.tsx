import { Suspense } from "react";
import type { Metadata } from "next";
import { CheckoutView } from "@/components/checkout/checkout-view";

export const metadata: Metadata = {
  title: "Thanh toán đơn hàng",
  description:
    "Hoàn tất đơn hàng SIMMEN Menswear với sổ địa chỉ lưu nhanh, mã giảm giá Voucher và thanh toán COD / VietQR / VNPay.",
};

function CheckoutFallback() {
  return (
    <section className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:py-12">
      <div className="mb-8 h-16 animate-pulse rounded-2xl bg-muted" />
      <div className="grid gap-8 lg:grid-cols-12">
        <div className="space-y-4 lg:col-span-7">
          <div className="h-56 animate-pulse rounded-3xl bg-muted" />
          <div className="h-44 animate-pulse rounded-3xl bg-muted" />
        </div>
        <div className="h-72 animate-pulse rounded-3xl bg-muted lg:col-span-5" />
      </div>
    </section>
  );
}

export default function CheckoutPage() {
  return (
    <Suspense fallback={<CheckoutFallback />}>
      <CheckoutView />
    </Suspense>
  );
}
