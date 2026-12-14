"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import {
  AlertTriangle,
  Edit3,
  ExternalLink,
  Plus,
  RotateCcw,
  Search,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { AdminProductDrawer } from "@/components/admin/admin-product-drawer";
import { AdminStockAlertsPanel } from "@/components/admin/admin-stock-alerts-panel";
import { useStorefront } from "@/components/providers/storefront-provider";
import { EmptyState } from "@/components/shared/empty-state";
import { SimmenImage } from "@/components/shared/simmen-image";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { triggerCatalogRevalidate } from "@/lib/admin-cache";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type { AdminProductSummaryDto } from "@/types/admin";
import type { ApiResponse, CategoryDto, PageResponse } from "@/types/api";

export function AdminProductsView() {
  const mounted = useMounted();
  const searchParams = useSearchParams();
  const { auth } = useStorefront();
  const isAdmin =
    mounted && Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");

  const initialEdit = searchParams.get("edit");
  const initialLowStock = searchParams.get("lowStock") === "true";

  const [keyword, setKeyword] = useState("");
  const [submittedQ, setSubmittedQ] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [lowStock, setLowStock] = useState(initialLowStock);
  const [page, setPage] = useState(1);

  const [categories, setCategories] = useState<CategoryDto[]>([]);
  const [productPage, setProductPage] =
    useState<PageResponse<AdminProductSummaryDto> | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadedKey, setLoadedKey] = useState("");

  const [drawerOpen, setDrawerOpen] = useState(() => Boolean(initialEdit));
  const [editingProductId, setEditingProductId] = useState<number | null>(() =>
    initialEdit && /^\d+$/.test(initialEdit)
      ? Number.parseInt(initialEdit, 10)
      : null
  );
  const [togglingId, setTogglingId] = useState<number | null>(null);

  const queryKey = `${categoryId}:${submittedQ}:${lowStock}:${page}`;
  const loading = isAdmin && loadedKey !== queryKey;
  const hasFilters = Boolean(submittedQ || categoryId || lowStock);

  const reloadProducts = useCallback(async () => {
    const params = new URLSearchParams();
    if (categoryId) params.set("categoryId", categoryId);
    if (submittedQ) params.set("q", submittedQ);
    if (lowStock) params.set("lowStock", "true");
    params.set("page", String(page));
    params.set("pageSize", "10");

    setLoadError(null);
    try {
      const res = await apiFetch<
        ApiResponse<PageResponse<AdminProductSummaryDto>>
      >(`/api/v1/admin/products?${params.toString()}`, {
        method: "GET",
        cache: "no-store",
      });
      setProductPage(res.data);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh sách sản phẩm.";
      setLoadError(msg);
      toast.error(msg);
    } finally {
      setLoadedKey(queryKey);
    }
  }, [categoryId, submittedQ, lowStock, page, queryKey]);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    async function loadCategories() {
      try {
        const res = await apiFetch<ApiResponse<CategoryDto[]>>(
          "/api/v1/categories",
          { method: "GET", cache: "no-store" }
        );
        if (active) setCategories(res.data);
      } catch {
        // non-blocking for filter dropdown
      }
    }
    void loadCategories();
    return () => {
      active = false;
    };
  }, [isAdmin]);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    const params = new URLSearchParams();
    if (categoryId) params.set("categoryId", categoryId);
    if (submittedQ) params.set("q", submittedQ);
    if (lowStock) params.set("lowStock", "true");
    params.set("page", String(page));
    params.set("pageSize", "10");

    async function load() {
      setLoadError(null);
      try {
        const res = await apiFetch<
          ApiResponse<PageResponse<AdminProductSummaryDto>>
        >(`/api/v1/admin/products?${params.toString()}`, {
          method: "GET",
          cache: "no-store",
        });
        if (!active) return;
        setProductPage(res.data);
      } catch (err) {
        if (!active) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách sản phẩm.";
        setLoadError(msg);
        toast.error(msg);
      } finally {
        if (active) setLoadedKey(queryKey);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [isAdmin, categoryId, submittedQ, lowStock, page, queryKey]);

  function handleSearch(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSubmittedQ(keyword.trim());
    setPage(1);
  }

  function resetFilters() {
    setKeyword("");
    setSubmittedQ("");
    setCategoryId("");
    setLowStock(false);
    setPage(1);
  }

  async function handleToggleActive(product: AdminProductSummaryDto) {
    if (togglingId !== null) return;
    setTogglingId(product.productId);
    try {
      const res = await apiFetch<
        ApiResponse<{ productId: number; active: boolean }>
      >(`/api/v1/admin/products/${product.productId}/toggle-active`, {
        method: "PATCH",
      });
      toast.success(res.message);
      void triggerCatalogRevalidate(product.productId);
      setProductPage((prev) =>
        prev
          ? {
              ...prev,
              items: prev.items.map((p) =>
                p.productId === product.productId
                  ? { ...p, active: res.data.active }
                  : p
              ),
            }
          : prev
      );
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể đổi trạng thái sản phẩm."
      );
    } finally {
      setTogglingId(null);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div>
          <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            Catalog Management
          </p>
          <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
            Quản lý Sản phẩm &amp; Biến thể
          </h1>
          <p className="mt-1 text-sm text-[var(--sm-muted)]">
            {productPage ? `${productPage.totalItems} thiết kế` : "Đang tải..."}
          </p>
        </div>

        <Button
          type="button"
          data-testid="admin-add-product-btn"
          onClick={() => {
            setEditingProductId(null);
            setDrawerOpen(true);
          }}
          className="rounded-full"
        >
          <Plus className="size-4" />
          Thêm sản phẩm mới
        </Button>
      </div>

      {/* Filters */}
      <div className="flex flex-col gap-3 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 shadow-sm sm:flex-row sm:flex-wrap sm:items-center">
        <form
          onSubmit={handleSearch}
          className="flex w-full min-w-0 gap-2 sm:min-w-[240px] sm:flex-1"
        >
          <div className="relative min-w-0 flex-1">
            <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
            <Input
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Tìm tên sản phẩm, mô tả..."
              className="pl-9"
            />
          </div>
          <Button type="submit" variant="outline">
            Tìm
          </Button>
        </form>

        <select
          value={categoryId}
          onChange={(e) => {
            setCategoryId(e.target.value);
            setPage(1);
          }}
          aria-label="Lọc theo danh mục"
          className="w-full rounded-lg border border-input bg-background px-3 py-2 text-sm leading-normal outline-none focus:border-[var(--sm-gold)] sm:w-auto"
        >
          <option value="">Tất cả danh mục</option>
          {categories.map((c) => (
            <option key={c.categoryId} value={c.categoryId}>
              {c.categoryName}
            </option>
          ))}
        </select>

        <button
          type="button"
          data-testid="admin-low-stock-toggle"
          onClick={() => {
            setLowStock((prev) => !prev);
            setPage(1);
          }}
          className={cn(
            "inline-flex h-9 items-center gap-1.5 rounded-full border px-3.5 text-xs font-medium transition-colors",
            lowStock
              ? "border-[var(--sm-crimson)] bg-destructive/10 text-[var(--sm-crimson)]"
              : "border-[var(--sm-border)] bg-background text-foreground hover:border-[var(--sm-gold)]"
          )}
        >
          <AlertTriangle className="size-3.5" />
          <span>Sắp hết hàng (≤10)</span>
        </button>

        {hasFilters ? (
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={resetFilters}
            className="h-9 rounded-full text-xs text-[var(--sm-muted)]"
          >
            <RotateCcw className="size-3.5" />
            Đặt lại
          </Button>
        ) : null}
      </div>

      {/* Table / Loading / Error / Empty */}
      <div className="overflow-hidden rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] shadow-sm">
        {loading && !productPage ? (
          <div className="space-y-3 p-6">
            {[1, 2, 3, 4, 5].map((i) => (
              <div key={i} className="h-14 animate-pulse rounded-2xl bg-muted" />
            ))}
          </div>
        ) : loadError && !productPage ? (
          <div className="p-8">
            <EmptyState
              title="Không thể tải danh sách sản phẩm"
              description={loadError}
              actionLabel="Thử lại"
              onRetry={() => void reloadProducts()}
            />
          </div>
        ) : productPage && productPage.items.length === 0 ? (
          <div className="p-8">
            <EmptyState
              title="Chưa có sản phẩm phù hợp"
              description={
                hasFilters
                  ? "Không tìm thấy thiết kế nào khớp với bộ lọc hiện tại. Hãy thử điều chỉnh từ khóa hoặc xóa bộ lọc."
                  : "Kho thiết kế hiện đang trống. Hãy tạo sản phẩm đầu tiên cho bộ sưu tập SIMMEN."
              }
              actionLabel={hasFilters ? "Xóa bộ lọc" : "Thêm sản phẩm mới"}
              onRetry={() => {
                if (hasFilters) {
                  resetFilters();
                } else {
                  setEditingProductId(null);
                  setDrawerOpen(true);
                }
              }}
            />
          </div>
        ) : (
          <div className={cn("overflow-x-auto", loading && "opacity-60")}>
            <table className="w-full min-w-[720px] text-left text-sm">
              <thead>
                <tr className="border-b border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                  <th className="px-5 py-3.5 font-medium">Sản phẩm</th>
                  <th className="px-4 py-3.5 font-medium">Danh mục</th>
                  <th className="px-4 py-3.5 font-medium">Giá bán</th>
                  <th className="px-4 py-3.5 font-medium">Tồn kho</th>
                  <th className="px-4 py-3.5 font-medium">Trạng thái</th>
                  <th className="px-5 py-3.5 text-right font-medium">
                    Thao tác
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--sm-border)]">
                {productPage?.items.map((p) => (
                  <tr
                    key={p.productId}
                    className="transition-colors hover:bg-muted/40"
                  >
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-3">
                        <div className="relative size-12 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                          <SimmenImage
                            src={p.image}
                            alt={p.productName}
                            fill
                            sizes="48px"
                            className="object-cover"
                          />
                        </div>
                        <div className="min-w-0">
                          <p className="max-w-xs truncate font-medium text-foreground">
                            {p.productName}
                          </p>
                          <p className="text-xs text-[var(--sm-muted)]">
                            #{p.productId} • Size: {p.sizeList || "—"}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3.5 text-xs text-[var(--sm-muted)]">
                      {p.categoryName}
                    </td>
                    <td className="sm-price px-4 py-3.5 font-semibold">
                      {formatVnd(p.price)}
                    </td>
                    <td className="px-4 py-3.5">
                      <span
                        className={cn(
                          "sm-tabular inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold",
                          p.lowStock
                            ? "bg-destructive/10 text-[var(--sm-crimson)]"
                            : "bg-muted text-foreground"
                        )}
                      >
                        {p.stock}
                      </span>
                    </td>
                    <td className="px-4 py-3.5">
                      <button
                        type="button"
                        data-testid={`admin-toggle-product-${p.productId}`}
                        disabled={togglingId === p.productId}
                        onClick={() => void handleToggleActive(p)}
                        className={cn(
                          "inline-flex rounded-full px-2.5 py-1 text-[11px] font-semibold transition-colors",
                          p.active
                            ? "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400"
                            : "bg-muted text-[var(--sm-muted)]"
                        )}
                      >
                        {p.active ? "Đang bán" : "Tạm ngưng"}
                      </button>
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <Link
                          href={`/products/${p.productId}`}
                          target="_blank"
                          aria-label={`Xem ${p.productName} trên Storefront`}
                          className="inline-flex size-8 items-center justify-center rounded-full border border-[var(--sm-border)] text-[var(--sm-muted)] transition-colors hover:border-[var(--sm-gold)] hover:text-foreground"
                        >
                          <ExternalLink className="size-3.5" />
                        </Link>
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          data-testid={`admin-edit-product-${p.productId}`}
                          onClick={() => {
                            setEditingProductId(p.productId);
                            setDrawerOpen(true);
                          }}
                          className="h-8 rounded-full px-3 text-xs"
                        >
                          <Edit3 className="size-3.5" />
                          Chỉnh sửa
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {productPage && productPage.totalPages > 1 ? (
        <div className="flex items-center justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!productPage.hasPrevious}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
            className="rounded-full"
          >
            Trước
          </Button>
          <span className="sm-tabular text-xs text-[var(--sm-muted)]">
            Trang {productPage.page} / {productPage.totalPages}
          </span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!productPage.hasNext}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-full"
          >
            Sau
          </Button>
        </div>
      ) : null}

      {isAdmin ? (
        <AdminStockAlertsPanel
          onEditProduct={(id) => {
            setEditingProductId(id);
            setDrawerOpen(true);
          }}
        />
      ) : null}

      <AdminProductDrawer
        open={drawerOpen}
        onOpenChange={setDrawerOpen}
        productId={editingProductId}
        categories={categories}
        onSaved={() => void reloadProducts()}
      />
    </div>
  );
}
