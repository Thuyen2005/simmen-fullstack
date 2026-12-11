"use client";

import { useMemo, useSyncExternalStore } from "react";
import { ProductShowcaseGrid } from "@/components/home/product-showcase-grid";
import {
  readRecentlyViewed,
  RECENTLY_VIEWED_STORAGE_KEY,
} from "@/lib/recently-viewed";
import type { ProductSummaryDto } from "@/types/api";

interface RecentlyViewedStripProps {
  excludeProductId?: number;
  limit?: number;
}

const SERVER_SNAPSHOT = "[]";

function subscribe(onStoreChange: () => void): () => void {
  if (typeof window === "undefined") return () => {};
  const handler = () => onStoreChange();
  window.addEventListener("storage", handler);
  window.addEventListener("simmen:recently-viewed", handler);
  return () => {
    window.removeEventListener("storage", handler);
    window.removeEventListener("simmen:recently-viewed", handler);
  };
}

function getClientSnapshot(): string {
  try {
    return window.localStorage.getItem(RECENTLY_VIEWED_STORAGE_KEY) ?? "[]";
  } catch {
    return "[]";
  }
}

function getServerSnapshot(): string {
  return SERVER_SNAPSHOT;
}

export function RecentlyViewedStrip({
  excludeProductId,
  limit = 4,
}: RecentlyViewedStripProps) {
  const raw = useSyncExternalStore(
    subscribe,
    getClientSnapshot,
    getServerSnapshot
  );

  const items: ProductSummaryDto[] = useMemo(() => {
    if (!raw || raw === "[]") return [];
    return readRecentlyViewed(excludeProductId).slice(0, limit);
  }, [raw, excludeProductId, limit]);

  if (items.length === 0) {
    return null;
  }

  return (
    <div
      data-testid="recently-viewed-strip"
      className="mt-8 border-t border-[var(--sm-border)]"
    >
      <ProductShowcaseGrid
        eyebrow="XEM GẦN ĐÂY"
        title="Thiết kế vừa xem"
        products={items}
        viewAllHref="/products"
        viewAllLabel="Xem bộ sưu tập"
      />
    </div>
  );
}
