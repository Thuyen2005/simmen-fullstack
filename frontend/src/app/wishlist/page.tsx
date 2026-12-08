import { Suspense } from "react";
import type { Metadata } from "next";
import { BrandLoader } from "@/components/shared/brand-loader";
import { WishlistView } from "@/components/wishlist/wishlist-view";

export const metadata: Metadata = {
  title: "Sản phẩm Yêu thích",
  description:
    "Lưu giữ các thiết kế yêu thích tại SIMMEN để theo dõi tồn kho và thêm nhanh vào giỏ hàng.",
};

export default function WishlistPage() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14">
      <header className="mb-10 border-b border-[var(--sm-border)] pb-8">
        <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          SAVED WARDROBE
        </span>
        <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          Tủ đồ Yêu thích
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-[var(--sm-muted)]">
          Các thiết kế bạn đã đánh dấu để phối đồ hoặc đặt mua nhanh trong lần
          ghé thăm kế tiếp.
        </p>
      </header>

      <Suspense fallback={<BrandLoader label="Đang tải tủ đồ yêu thích..." />}>
        <WishlistView />
      </Suspense>
    </div>
  );
}
