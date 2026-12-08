import { Suspense } from "react";
import type { Metadata } from "next";
import { TrackOrderView } from "@/components/orders/track-order-view";

export const metadata: Metadata = {
  title: "Tra cứu đơn hàng",
  description:
    "Tra cứu nhanh trạng thái xử lý và giao hàng đơn SIMMEN bằng mã đơn và SĐT hoặc Email.",
};

export default function TrackOrderPage() {
  return (
    <Suspense
      fallback={
        <section className="mx-auto max-w-4xl px-4 py-12 sm:px-6">
          <div className="h-44 animate-pulse rounded-3xl bg-muted" />
        </section>
      }
    >
      <TrackOrderView />
    </Suspense>
  );
}
