"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import {
  CheckCircle2,
  Eye,
  EyeOff,
  Loader2,
  RotateCcw,
  Search,
  Star,
  Trash2,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { useStorefront } from "@/components/providers/storefront-provider";
import { EmptyState } from "@/components/shared/empty-state";
import { SimmenImage } from "@/components/shared/simmen-image";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { triggerCatalogRevalidate } from "@/lib/admin-cache";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type { AdminReviewDto } from "@/types/admin";
import type { ApiResponse, PageResponse } from "@/types/api";

const VISIBILITY_TABS: { value: "all" | "visible" | "hidden"; label: string }[] =
  [
    { value: "all", label: "Tất cả" },
    { value: "visible", label: "Đang hiển thị" },
    { value: "hidden", label: "Đã ẩn" },
  ];

function formatReviewDate(raw: string): string {
  const dt = new Date(raw);
  if (Number.isNaN(dt.getTime())) return raw;
  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  }).format(dt);
}

export function AdminReviewsView() {
  const mounted = useMounted();
  const { auth } = useStorefront();
  const isAdmin =
    mounted && Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");

  const [visibility, setVisibility] = useState<"all" | "visible" | "hidden">(
    "all"
  );
  const [ratingFilter, setRatingFilter] = useState("");
  const [keyword, setKeyword] = useState("");
  const [submittedQ, setSubmittedQ] = useState("");
  const [page, setPage] = useState(1);

  const [reviewPage, setReviewPage] =
    useState<PageResponse<AdminReviewDto> | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadedKey, setLoadedKey] = useState("");

  const [busyId, setBusyId] = useState<number | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<AdminReviewDto | null>(null);
  const [deleting, setDeleting] = useState(false);

  const queryKey = `${visibility}:${ratingFilter}:${submittedQ}:${page}`;
  const loading = isAdmin && loadedKey !== queryKey;
  const hasFilters = Boolean(
    visibility !== "all" || ratingFilter || submittedQ
  );

  const reload = useCallback(async () => {
    const params = new URLSearchParams();
    params.set("visibility", visibility);
    if (ratingFilter) params.set("rating", ratingFilter);
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    setLoadError(null);
    try {
      const res = await apiFetch<ApiResponse<PageResponse<AdminReviewDto>>>(
        `/api/v1/admin/reviews?${params.toString()}`,
        { method: "GET", cache: "no-store" }
      );
      setReviewPage(res.data);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh sách đánh giá.";
      setLoadError(msg);
      toast.error(msg);
    } finally {
      setLoadedKey(queryKey);
    }
  }, [visibility, ratingFilter, submittedQ, page, queryKey]);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    const params = new URLSearchParams();
    params.set("visibility", visibility);
    if (ratingFilter) params.set("rating", ratingFilter);
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    async function load() {
      setLoadError(null);
      try {
        const res = await apiFetch<ApiResponse<PageResponse<AdminReviewDto>>>(
          `/api/v1/admin/reviews?${params.toString()}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setReviewPage(res.data);
      } catch (err) {
        if (!active) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách đánh giá.";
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
  }, [isAdmin, visibility, ratingFilter, submittedQ, page, queryKey]);

  function handleSearch(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSubmittedQ(keyword.trim());
    setPage(1);
  }

  function resetFilters() {
    setVisibility("all");
    setRatingFilter("");
    setKeyword("");
    setSubmittedQ("");
    setPage(1);
  }

  async function handleToggleVisibility(review: AdminReviewDto) {
    if (busyId !== null) return;
    setBusyId(review.reviewId);
    try {
      const res = await apiFetch<ApiResponse<AdminReviewDto>>(
        `/api/v1/admin/reviews/${review.reviewId}/visibility`,
        {
          method: "PATCH",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ hidden: !review.hidden }),
        }
      );
      toast.success(res.message);
      void triggerCatalogRevalidate(review.productId ?? undefined);
      await reload();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể cập nhật hiển thị đánh giá."
      );
    } finally {
      setBusyId(null);
    }
  }

  async function handleConfirmDelete() {
    if (!deleteTarget || deleting) return;
    const productId = deleteTarget.productId ?? undefined;
    setDeleting(true);
    try {
      const res = await apiFetch<ApiResponse<null>>(
        `/api/v1/admin/reviews/${deleteTarget.reviewId}`,
        { method: "DELETE" }
      );
      toast.success(res.message);
      void triggerCatalogRevalidate(productId);
      setDeleteTarget(null);
      await reload();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể xóa đánh giá."
      );
    } finally {
      setDeleting(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          Trust &amp; Moderation
        </p>
        <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
          Kiểm duyệt Đánh giá Sản phẩm
        </h1>
        <p className="mt-1 text-sm text-[var(--sm-muted)]">
          {reviewPage ? `${reviewPage.totalItems} đánh giá` : "Đang tải..."}
        </p>
      </div>

      <div className="space-y-3 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            {VISIBILITY_TABS.map((tab) => (
              <button
                key={tab.value}
                type="button"
                data-testid={`admin-reviews-tab-${tab.value}`}
                onClick={() => {
                  setVisibility(tab.value);
                  setPage(1);
                }}
                className={cn(
                  "inline-flex h-8 items-center rounded-full border px-3.5 text-xs font-medium transition-colors",
                  visibility === tab.value
                    ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                    : "border-[var(--sm-border)] bg-background text-[var(--sm-muted)] hover:border-[var(--sm-gold)] hover:text-foreground"
                )}
              >
                {tab.label}
              </button>
            ))}
          </div>

          <select
            value={ratingFilter}
            onChange={(e) => {
              setRatingFilter(e.target.value);
              setPage(1);
            }}
            aria-label="Lọc theo số sao"
            className="rounded-full border border-input bg-background px-3 py-1.5 text-xs leading-normal outline-none focus:border-[var(--sm-gold)]"
          >
            <option value="">Tất cả số sao</option>
            <option value="5">5 sao</option>
            <option value="4">4 sao</option>
            <option value="3">3 sao</option>
            <option value="2">2 sao</option>
            <option value="1">1 sao</option>
          </select>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <form onSubmit={handleSearch} className="flex min-w-0 flex-1 gap-2">
            <div className="relative min-w-0 flex-1">
              <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
              <Input
                value={keyword}
                onChange={(e) => setKeyword(e.target.value)}
                placeholder="Tìm nội dung bình luận, sản phẩm hoặc tác giả..."
                className="pl-9"
              />
            </div>
            <Button type="submit" variant="outline">
              Tìm
            </Button>
          </form>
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
      </div>

      {loading && !reviewPage ? (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-28 animate-pulse rounded-3xl bg-muted" />
          ))}
        </div>
      ) : loadError && !reviewPage ? (
        <EmptyState
          title="Không thể tải đánh giá"
          description={loadError}
          actionLabel="Thử lại"
          onRetry={() => void reload()}
        />
      ) : reviewPage && reviewPage.items.length === 0 ? (
        <EmptyState
          title="Chưa có đánh giá phù hợp"
          description={
            hasFilters
              ? "Không tìm thấy đánh giá nào khớp bộ lọc hiện tại."
              : "Chưa có đánh giá sản phẩm nào từ khách hàng."
          }
          actionLabel={hasFilters ? "Xóa bộ lọc" : "Tải lại"}
          onRetry={() => {
            if (hasFilters) resetFilters();
            else void reload();
          }}
        />
      ) : (
        <div className={cn("space-y-3", loading && "opacity-60")}>
          {reviewPage?.items.map((r) => (
            <article
              key={r.reviewId}
              className={cn(
                "rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm transition-colors",
                r.hidden && "opacity-75"
              )}
            >
              <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex min-w-0 flex-1 items-start gap-3">
                  <div className="relative size-12 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                    <SimmenImage
                      src={r.productImage}
                      alt={r.productName}
                      fill
                      sizes="48px"
                      className="object-cover"
                    />
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      {r.productId ? (
                        <Link
                          href={`/products/${r.productId}`}
                          target="_blank"
                          className="truncate text-sm font-semibold text-foreground hover:text-[var(--sm-gold)]"
                        >
                          {r.productName}
                        </Link>
                      ) : (
                        <span className="text-sm font-semibold text-foreground">
                          {r.productName}
                        </span>
                      )}
                      <span
                        className={cn(
                          "inline-flex rounded-full px-2 py-0.5 text-[10px] font-semibold",
                          r.hidden
                            ? "bg-destructive/10 text-[var(--sm-crimson)]"
                            : "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400"
                        )}
                      >
                        {r.hidden ? "Đang ẩn" : "Hiển thị"}
                      </span>
                    </div>

                    <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-[var(--sm-muted)]">
                      <span className="font-medium text-foreground">
                        {r.authorName} (@{r.authorUsername})
                      </span>
                      {r.verifiedBuyer ? (
                        <span className="inline-flex items-center gap-1 rounded-full bg-[var(--sm-gold-soft)] px-2 py-0.5 text-[10px] font-semibold text-[var(--sm-gold)]">
                          <CheckCircle2 className="size-3" />
                          Đã mua hàng
                        </span>
                      ) : null}
                      <span>• {formatReviewDate(r.createdAt)}</span>
                    </div>

                    <div
                      className="mt-2 flex items-center gap-0.5 text-[var(--sm-gold)]"
                      aria-label={`${r.rating} trên 5 sao`}
                    >
                      {[1, 2, 3, 4, 5].map((star) => (
                        <Star
                          key={star}
                          className={cn(
                            "size-3.5",
                            star <= r.rating
                              ? "fill-current"
                              : "text-[var(--sm-border)]"
                          )}
                        />
                      ))}
                    </div>

                    <p className="mt-2 text-sm leading-relaxed text-foreground">
                      {r.comment || "Không có nội dung nhận xét."}
                    </p>
                  </div>
                </div>

                <div className="flex shrink-0 items-center justify-end gap-2 border-t border-[var(--sm-border)] pt-3 sm:border-t-0 sm:pt-0">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={busyId !== null}
                    data-testid={`admin-review-visibility-${r.reviewId}`}
                    onClick={() => void handleToggleVisibility(r)}
                    className="h-8 rounded-full px-3 text-xs"
                  >
                    {busyId === r.reviewId ? (
                      <Loader2 className="size-3.5 animate-spin" />
                    ) : r.hidden ? (
                      <Eye className="size-3.5" />
                    ) : (
                      <EyeOff className="size-3.5" />
                    )}
                    {r.hidden ? "Hiện lại" : "Ẩn đi"}
                  </Button>
                  <Button
                    type="button"
                    variant="destructive"
                    size="sm"
                    data-testid={`admin-review-delete-${r.reviewId}`}
                    onClick={() => setDeleteTarget(r)}
                    className="h-8 rounded-full px-3 text-xs"
                  >
                    <Trash2 className="size-3.5" />
                    Xóa
                  </Button>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}

      {reviewPage && reviewPage.totalPages > 1 ? (
        <div className="flex items-center justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!reviewPage.hasPrevious}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
            className="rounded-full"
          >
            Trước
          </Button>
          <span className="sm-tabular text-xs text-[var(--sm-muted)]">
            Trang {reviewPage.page} / {reviewPage.totalPages}
          </span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!reviewPage.hasNext}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-full"
          >
            Sau
          </Button>
        </div>
      ) : null}

      {/* Delete Review Confirm Dialog */}
      <Dialog
        open={Boolean(deleteTarget)}
        onOpenChange={(next) => {
          if (!next) setDeleteTarget(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Xác nhận xóa đánh giá #{deleteTarget?.reviewId}?</DialogTitle>
            <DialogDescription>
              Đánh giá của @{deleteTarget?.authorUsername} cho sản phẩm{" "}
              <span className="font-medium text-foreground">
                {deleteTarget?.productName}
              </span>{" "}
              sẽ bị xóa vĩnh viễn.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => setDeleteTarget(null)}
              disabled={deleting}
            >
              Giữ lại
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={deleting}
              data-testid="admin-review-delete-confirm"
              onClick={() => void handleConfirmDelete()}
            >
              {deleting ? (
                <Loader2 className="size-4 animate-spin" />
              ) : (
                "Xác nhận xóa"
              )}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
