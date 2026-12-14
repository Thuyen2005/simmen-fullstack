"use client";

import { useCallback, useEffect, useState } from "react";
import dynamic from "next/dynamic";
import Link from "next/link";
import { ChevronRight, Heart, Loader2 } from "lucide-react";
import { StaggerGrid, StaggerItem } from "@/components/motion/stagger-grid";
import { SheenLink } from "@/components/motion/sheen-button";
import { ProductCard } from "@/components/product/product-card";
import { useStorefront } from "@/components/providers/storefront-provider";
import { BrandLoader } from "@/components/shared/brand-loader";
import { EmptyState } from "@/components/shared/empty-state";
import { apiFetch } from "@/lib/api-client";
import { useMounted } from "@/lib/use-mounted";
import type { ApiResponse, PageResponse, ProductSummaryDto } from "@/types/api";

const ProductQuickViewDialog = dynamic(
  () =>
    import("@/components/product/quick-view-dialog").then(
      (mod) => mod.ProductQuickViewDialog
    ),
  { ssr: false }
);

export function WishlistView() {
  const mounted = useMounted();
  const { auth, loadingSession, wishlistIds } = useStorefront();
  const [page, setPage] = useState(1);
  const [data, setData] = useState<PageResponse<ProductSummaryDto> | null>(
    null
  );
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [quickViewId, setQuickViewId] = useState<number | null>(null);

  const loadWishlist = useCallback(async (targetPage: number) => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiFetch<ApiResponse<PageResponse<ProductSummaryDto>>>(
        `/api/v1/wishlist?page=${targetPage}&pageSize=12`,
        { method: "GET", cache: "no-store" }
      );
      setData(res.data);
    } catch {
      setError("Không thể tải danh sách sản phẩm yêu thích lúc này.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (loadingSession || !auth?.authenticated) return;
    let active = true;
    async function fetchPage() {
      setLoading(true);
      setError(null);
      try {
        const res = await apiFetch<ApiResponse<PageResponse<ProductSummaryDto>>>(
          `/api/v1/wishlist?page=${page}&pageSize=12`,
          { method: "GET", cache: "no-store" }
        );
        if (active) setData(res.data);
      } catch {
        if (active) setError("Không thể tải danh sách sản phẩm yêu thích lúc này.");
      } finally {
        if (active) setLoading(false);
      }
    }
    void fetchPage();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, loadingSession, page]);

  if (!mounted || loadingSession) {
    return <BrandLoader label="Đang kiểm tra tài khoản..." />;
  }

  if (!auth?.authenticated) {
    return (
      <div className="mx-auto max-w-md rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] px-6 py-12 text-center">
        <div className="mx-auto mb-4 flex size-14 items-center justify-center rounded-full bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
          <Heart className="size-6" />
        </div>
        <h2 className="font-heading text-xl font-semibold text-foreground">
          Đăng nhập để xem tủ đồ yêu thích
        </h2>
        <p className="mt-2 text-sm leading-relaxed text-[var(--sm-muted)]">
          Lưu giữ những thiết kế Polo, Sơ mi và Quần Tây ưng ý để dễ dàng đặt
          mua bất kỳ lúc nào.
        </p>
        <div className="mt-6 flex items-center justify-center gap-3">
          <SheenLink href="/login?next=/wishlist">Đăng nhập ngay</SheenLink>
        </div>
      </div>
    );
  }

  if (loading && !data) {
    return <BrandLoader label="Đang tải sản phẩm yêu thích..." />;
  }

  if (error) {
    return (
      <EmptyState
        title="Không thể tải danh sách yêu thích"
        description={error}
        actionLabel="Thử lại"
        onRetry={() => void loadWishlist(page)}
      />
    );
  }

  const rawItems = data?.items ?? [];
  const items = rawItems.filter((item) => wishlistIds.includes(item.productId));

  if (items.length === 0) {
    if (page > 1 && wishlistIds.length > 0) {
      return (
        <EmptyState
          title="Trang hiện tại không còn sản phẩm"
          description="Các thiết kế trên trang này đã được gỡ khỏi danh sách yêu thích."
          actionLabel="Quay lại trang trước"
          onRetry={() => setPage((p) => Math.max(1, p - 1))}
        />
      );
    }
    if (wishlistIds.length > 0) {
      return (
        <EmptyState
          title="Danh sách yêu thích đang đồng bộ"
          description="Tải lại để hiển thị đầy đủ các thiết kế bạn đã lưu."
          actionLabel="Tải lại danh sách"
          onRetry={() => void loadWishlist(1)}
        />
      );
    }
    return (
      <EmptyState
        title="Danh sách yêu thích đang trống"
        description="Nhấn biểu tượng trái tim trên bất kỳ thiết kế nào để lưu lại vào bộ sưu tập cá nhân của bạn."
        actionLabel="Khám phá bộ sưu tập"
        actionHref="/products"
      />
    );
  }

  return (
    <div className="space-y-8">
      <div className="flex items-center justify-between text-xs text-[var(--sm-muted)] sm:text-sm">
        <span>
          Đang lưu{" "}
          <strong className="sm-tabular text-foreground">
            {wishlistIds.length}
          </strong>{" "}
          thiết kế
        </span>
        {loading ? (
          <Loader2 className="size-4 animate-spin text-[var(--sm-gold)]" />
        ) : (
          <Link
            href="/products"
            className="group inline-flex items-center gap-1 font-medium underline-offset-4 hover:text-[var(--sm-gold)] hover:underline"
          >
            <span>Xem thêm sản phẩm</span>
            <ChevronRight
              className="size-3.5 transition-transform group-hover:translate-x-0.5"
              strokeWidth={1.6}
              aria-hidden="true"
            />
          </Link>
        )}
      </div>

      <StaggerGrid
        key={`wl-${page}-${items.length}`}
        immediate
        className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 sm:gap-x-6 lg:grid-cols-4"
      >
        {items.map((product) => (
          <StaggerItem key={product.productId}>
            <ProductCard
              product={product}
              onQuickView={(pid) => setQuickViewId(pid)}
            />
          </StaggerItem>
        ))}
      </StaggerGrid>

      {data && data.totalPages > 1 ? (
        <div className="flex items-center justify-center gap-2 pt-2">
          <button
            type="button"
            disabled={!data.hasPrevious || loading}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
            className="rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-4 py-1.5 text-xs font-medium text-foreground disabled:opacity-40"
          >
            Trước
          </button>
          <span className="sm-tabular text-xs text-[var(--sm-muted)]">
            Trang {data.page} / {data.totalPages}
          </span>
          <button
            type="button"
            disabled={!data.hasNext || loading}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-4 py-1.5 text-xs font-medium text-foreground disabled:opacity-40"
          >
            Sau
          </button>
        </div>
      ) : null}

      <ProductQuickViewDialog
        productId={quickViewId}
        open={quickViewId !== null}
        onOpenChange={(open) => {
          if (!open) setQuickViewId(null);
        }}
      />
    </div>
  );
}
