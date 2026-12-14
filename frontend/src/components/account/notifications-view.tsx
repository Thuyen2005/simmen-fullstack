"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { motion, useReducedMotion } from "motion/react";
import {
  AlertCircle,
  CheckCheck,
  CheckCircle2,
  Loader2,
  MessageSquarePlus,
  Package,
  RefreshCw,
  Sparkles,
  Star,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/shared/empty-state";
import { SimmenImage } from "@/components/shared/simmen-image";
import { VerifiedReviewDialog } from "@/components/account/verified-review-dialog";
import { useStorefront } from "@/components/providers/storefront-provider";
import { SM_SPRING } from "@/components/motion/motion-config";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { resolveNotificationHref } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type {
  AccountReviewsResponse,
  ApiResponse,
  NotificationDto,
  NotificationsResponse,
} from "@/types/api";

type HubTab = "notifications" | "reviews";
type NotifFilter = "all" | "unread";

function formatDateTime(raw: string | null | undefined): string {
  if (!raw) return "";
  try {
    return new Intl.DateTimeFormat("vi-VN", {
      dateStyle: "medium",
      timeStyle: "short",
    }).format(new Date(raw));
  } catch {
    return raw;
  }
}

export function NotificationsView() {
  const router = useRouter();
  const mounted = useMounted();
  const rawPrefersReduced = useReducedMotion();
  const prefersReduced = mounted ? Boolean(rawPrefersReduced) : false;
  const { auth, unreadCount, setUnreadCount } = useStorefront();

  const [activeTab, setActiveTab] = useState<HubTab>("notifications");
  const [notifFilter, setNotifFilter] = useState<NotifFilter>("all");
  const [notifPage, setNotifPage] = useState(1);
  const [notifData, setNotifData] = useState<NotificationsResponse | null>(null);
  const [loadedNotifKey, setLoadedNotifKey] = useState<string>("");
  const [notifError, setNotifError] = useState<string | null>(null);
  const [markingAll, setMarkingAll] = useState(false);

  const [reviewsData, setReviewsData] = useState<AccountReviewsResponse | null>(
    null
  );
  const [reviewsLoaded, setReviewsLoaded] = useState(false);
  const [reviewsError, setReviewsError] = useState<string | null>(null);
  const [reviewTarget, setReviewTarget] = useState<{
    productId: number;
    productName: string;
    productImage?: string | null;
  } | null>(null);

  const isAuthenticated = mounted && Boolean(auth?.authenticated);
  const displayUnreadCount = mounted ? unreadCount : 0;
  const currentNotifKey = `${notifFilter}:${notifPage}`;
  const loadingNotif = isAuthenticated && loadedNotifKey !== currentNotifKey;
  const loadingReviews =
    isAuthenticated && activeTab === "reviews" && !reviewsLoaded;

  const reloadNotifications = useCallback(
    async (filter: NotifFilter, page: number) => {
      const targetKey = `${filter}:${page}`;
      setNotifError(null);
      try {
        const res = await apiFetch<ApiResponse<NotificationsResponse>>(
          `/api/v1/account/notifications?unreadOnly=${filter === "unread"}&page=${page}&pageSize=10`,
          { method: "GET", cache: "no-store" }
        );
        setNotifData(res.data);
        setUnreadCount(res.data.unreadCount);
      } catch (err) {
        setNotifError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách thông báo."
        );
      } finally {
        setLoadedNotifKey(targetKey);
      }
    },
    [setUnreadCount]
  );

  const reloadReviews = useCallback(async () => {
    setReviewsError(null);
    try {
      const res = await apiFetch<ApiResponse<AccountReviewsResponse>>(
        "/api/v1/account/reviews",
        { method: "GET", cache: "no-store" }
      );
      setReviewsData(res.data);
    } catch (err) {
      setReviewsError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh sách đánh giá."
      );
    } finally {
      setReviewsLoaded(true);
    }
  }, []);

  useEffect(() => {
    if (!auth?.authenticated) return;
    let active = true;
    const targetKey = `${notifFilter}:${notifPage}`;
    async function fetchList() {
      try {
        const res = await apiFetch<ApiResponse<NotificationsResponse>>(
          `/api/v1/account/notifications?unreadOnly=${notifFilter === "unread"}&page=${notifPage}&pageSize=10`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setNotifData(res.data);
        setNotifError(null);
        setUnreadCount(res.data.unreadCount);
      } catch (err) {
        if (!active) return;
        setNotifError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách thông báo."
        );
      } finally {
        if (active) setLoadedNotifKey(targetKey);
      }
    }
    void fetchList();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, notifFilter, notifPage, setUnreadCount]);

  useEffect(() => {
    if (!auth?.authenticated || activeTab !== "reviews") return;
    let active = true;
    async function fetchReviews() {
      try {
        const res = await apiFetch<ApiResponse<AccountReviewsResponse>>(
          "/api/v1/account/reviews",
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setReviewsData(res.data);
        setReviewsError(null);
      } catch (err) {
        if (!active) return;
        setReviewsError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách đánh giá."
        );
      } finally {
        if (active) setReviewsLoaded(true);
      }
    }
    void fetchReviews();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, activeTab]);

  async function handleMarkRead(item: NotificationDto, navigate: boolean) {
    if (!item.isRead) {
      try {
        const res = await apiFetch<
          ApiResponse<{ updated: boolean; unreadCount: number }>
        >(`/api/v1/account/notifications/${item.notificationId}/read`, {
          method: "POST",
        });
        setUnreadCount(res.data?.unreadCount ?? Math.max(0, unreadCount - 1));
        setNotifData((prev) =>
          prev
            ? {
                ...prev,
                unreadCount:
                  res.data?.unreadCount ?? Math.max(0, prev.unreadCount - 1),
                page: {
                  ...prev.page,
                  items:
                    notifFilter === "unread"
                      ? prev.page.items.filter(
                          (n) => n.notificationId !== item.notificationId
                        )
                      : prev.page.items.map((n) =>
                          n.notificationId === item.notificationId
                            ? { ...n, isRead: true }
                            : n
                        ),
                },
              }
            : prev
        );
      } catch (err) {
        toast.error(
          err instanceof ApiClientError
            ? err.message
            : "Không thể đánh dấu đã đọc."
        );
      }
    }

    if (navigate) {
      const target = resolveNotificationHref(item.linkUrl, item.type);
      if (target) {
        router.push(target);
      }
    }
  }

  async function handleMarkAllRead() {
    if (markingAll) return;
    setMarkingAll(true);
    try {
      const res = await apiFetch<
        ApiResponse<{ updatedCount: number; unreadCount: number }>
      >("/api/v1/account/notifications/read-all", { method: "POST" });
      setUnreadCount(res.data?.unreadCount ?? 0);
      toast.success(res.message || "Đã đánh dấu đọc tất cả thông báo.");
      if (notifPage !== 1) {
        setNotifPage(1);
      } else {
        await reloadNotifications(notifFilter, 1);
      }
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể cập nhật trạng thái thông báo."
      );
    } finally {
      setMarkingAll(false);
    }
  }

  const pageMeta = notifData?.page;

  return (
    <div className="space-y-6">
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-8">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div>
            <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              Trung tâm cập nhật
            </p>
            <h1 className="mt-1 font-heading text-2xl font-medium text-foreground sm:text-3xl">
              Thông báo &amp; Đánh giá
            </h1>
            <p className="mt-1 text-sm text-[var(--sm-muted)]">
              Theo dõi biến động đơn hàng, tích điểm thành viên và đánh giá sản
              phẩm đã mua.
            </p>
          </div>

          {/* Editorial Tab Switcher */}
          <div className="inline-flex rounded-full border border-[var(--sm-border)] bg-background/70 p-1">
            {(
              [
                { key: "notifications", label: "Thông báo" },
                { key: "reviews", label: "Đánh giá của tôi" },
              ] as const
            ).map((tab) => {
              const active = activeTab === tab.key;
              return (
                <button
                  key={tab.key}
                  type="button"
                  data-testid={`hub-tab-${tab.key}`}
                  onClick={() => setActiveTab(tab.key)}
                  className={cn(
                    "relative rounded-full px-4 py-1.5 text-xs font-medium transition-colors",
                    active
                      ? "text-[#faf9f6] dark:text-[#0b0d11]"
                      : "text-[var(--sm-muted)] hover:text-foreground"
                  )}
                >
                  {active ? (
                    prefersReduced ? (
                      <span className="absolute inset-0 rounded-full bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]" />
                    ) : (
                      <motion.span
                        layoutId="sm-notif-tab"
                        transition={SM_SPRING}
                        className="absolute inset-0 rounded-full bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]"
                      />
                    )
                  ) : null}
                  <span className="relative z-10 inline-flex items-center gap-1.5">
                    <span>{tab.label}</span>
                    {tab.key === "notifications" && displayUnreadCount > 0 ? (
                      <span
                        className={cn(
                          "sm-tabular rounded-full px-1.5 text-[10px] font-bold",
                          active
                            ? "bg-[var(--sm-gold)] text-[#0b0d11] dark:bg-[#0b0d11] dark:text-[var(--sm-gold)]"
                            : "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                        )}
                      >
                        {displayUnreadCount}
                      </span>
                    ) : null}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {activeTab === "notifications" ? (
        <div className="space-y-4">
          {/* Filter + Mark all bar */}
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              {(
                [
                  { key: "all", label: "Tất cả" },
                  { key: "unread", label: `Chưa đọc (${displayUnreadCount})` },
                ] as const
              ).map((f) => (
                <button
                  key={f.key}
                  type="button"
                  data-testid={`notif-filter-${f.key}`}
                  onClick={() => {
                    setNotifFilter(f.key);
                    setNotifPage(1);
                  }}
                  className={cn(
                    "rounded-full border px-3.5 py-1.5 text-xs font-medium transition-colors",
                    notifFilter === f.key
                      ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                      : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground hover:border-[var(--sm-gold)]"
                  )}
                >
                  {f.label}
                </button>
              ))}
            </div>

            {displayUnreadCount > 0 ? (
              <Button
                type="button"
                variant="outline"
                size="sm"
                disabled={markingAll}
                onClick={() => void handleMarkAllRead()}
                data-testid="page-notification-mark-all"
                className="h-8 rounded-full px-3.5 text-xs"
              >
                {markingAll ? (
                  <Loader2 className="size-3.5 animate-spin" />
                ) : (
                  <CheckCheck className="size-3.5 text-[var(--sm-gold)]" />
                )}
                Đánh dấu tất cả đã đọc
              </Button>
            ) : null}
          </div>

          {loadingNotif ? (
            <div className="space-y-3">
              {[1, 2, 3, 4].map((idx) => (
                <div
                  key={idx}
                  className="h-24 animate-pulse rounded-2xl bg-muted"
                />
              ))}
            </div>
          ) : notifError ? (
            <div className="rounded-3xl border border-destructive/30 bg-destructive/5 p-8 text-center">
              <AlertCircle className="mx-auto size-9 text-destructive" />
              <p className="mt-3 text-sm font-medium text-foreground">
                {notifError}
              </p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="mt-4 rounded-full"
                onClick={() => void reloadNotifications(notifFilter, notifPage)}
              >
                <RefreshCw className="size-3.5" />
                Thử lại
              </Button>
            </div>
          ) : !pageMeta || pageMeta.items.length === 0 ? (
            <EmptyState
              title={
                notifFilter === "unread"
                  ? "Không còn thông báo chưa đọc"
                  : "Chưa có thông báo nào"
              }
              description={
                notifFilter === "unread"
                  ? "Bạn đã xem toàn bộ cập nhật đơn hàng và ưu đãi thành viên."
                  : "Các cập nhật về đơn hàng, điểm SIMMEN Points và ưu đãi riêng sẽ xuất hiện tại đây."
              }
              actionLabel={
                notifFilter === "unread"
                  ? "Xem tất cả thông báo"
                  : "Khám phá sản phẩm"
              }
              onRetry={
                notifFilter === "unread"
                  ? () => {
                      setNotifFilter("all");
                      setNotifPage(1);
                    }
                  : undefined
              }
              actionHref={notifFilter === "unread" ? undefined : "/products"}
            />
          ) : (
            <>
              <div className="divide-y divide-[var(--sm-border)] overflow-hidden rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] shadow-sm">
                {pageMeta.items.map((item) => {
                  const isLoyalty = item.type?.toUpperCase() === "LOYALTY";
                  const href = resolveNotificationHref(item.linkUrl, item.type);
                  return (
                    <div
                      key={item.notificationId}
                      data-testid={`notification-row-${item.notificationId}`}
                      className={cn(
                        "flex flex-col gap-3 p-4 transition-colors sm:flex-row sm:items-center sm:justify-between sm:p-5",
                        !item.isRead && "bg-[var(--sm-gold-soft)]/30"
                      )}
                    >
                      <button
                        type="button"
                        onClick={() => void handleMarkRead(item, Boolean(href))}
                        className="flex min-w-0 flex-1 items-start gap-3.5 text-left"
                      >
                        <span
                          className={cn(
                            "mt-0.5 flex size-10 shrink-0 items-center justify-center rounded-full border border-[var(--sm-border)] bg-background",
                            !item.isRead && "border-[var(--sm-gold)]/60"
                          )}
                        >
                          {isLoyalty ? (
                            <Sparkles
                              className="size-4 text-[var(--sm-gold)]"
                              strokeWidth={1.6}
                            />
                          ) : (
                            <Package
                              className="size-4 text-[var(--sm-gold)]"
                              strokeWidth={1.6}
                            />
                          )}
                        </span>
                        <div className="min-w-0 flex-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <p className="text-sm font-semibold text-foreground">
                              {item.title}
                            </p>
                            {!item.isRead ? (
                              <span className="rounded-full bg-[var(--sm-gold)] px-2 py-0.5 text-[10px] font-bold text-[#0b0d11]">
                                Mới
                              </span>
                            ) : null}
                          </div>
                          <p className="mt-1 text-xs leading-relaxed text-[var(--sm-muted)]">
                            {item.message}
                          </p>
                          <p className="mt-1.5 text-[11px] text-[var(--sm-muted)]">
                            {formatDateTime(item.createdAt)}
                          </p>
                        </div>
                      </button>

                      <div className="flex shrink-0 items-center gap-2 pl-13 sm:pl-0">
                        {!item.isRead ? (
                          <Button
                            type="button"
                            variant="outline"
                            size="sm"
                            onClick={() => void handleMarkRead(item, false)}
                            className="h-8 rounded-full px-3 text-xs"
                          >
                            Đánh dấu đã đọc
                          </Button>
                        ) : null}
                        {href ? (
                          <Button
                            type="button"
                            variant="ghost"
                            size="sm"
                            onClick={() => void handleMarkRead(item, true)}
                            className="h-8 rounded-full px-3 text-xs text-[var(--sm-gold)] hover:bg-[var(--sm-gold-soft)]"
                          >
                            Xem chi tiết
                          </Button>
                        ) : null}
                      </div>
                    </div>
                  );
                })}
              </div>

              {pageMeta.totalPages > 1 ? (
                <div className="flex items-center justify-end gap-2">
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={!pageMeta.hasPrevious}
                    onClick={() => setNotifPage((p) => Math.max(1, p - 1))}
                    className="rounded-full"
                  >
                    Trước
                  </Button>
                  <span className="sm-tabular text-xs text-[var(--sm-muted)]">
                    Trang {pageMeta.page} / {pageMeta.totalPages}
                  </span>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    disabled={!pageMeta.hasNext}
                    onClick={() => setNotifPage((p) => p + 1)}
                    className="rounded-full"
                  >
                    Sau
                  </Button>
                </div>
              ) : null}
            </>
          )}
        </div>
      ) : (
        <div className="space-y-6">
          {loadingReviews ? (
            <div className="space-y-3">
              <div className="h-32 animate-pulse rounded-3xl bg-muted" />
              <div className="h-44 animate-pulse rounded-3xl bg-muted" />
            </div>
          ) : reviewsError ? (
            <div className="rounded-3xl border border-destructive/30 bg-destructive/5 p-8 text-center">
              <AlertCircle className="mx-auto size-9 text-destructive" />
              <p className="mt-3 text-sm font-medium text-foreground">
                {reviewsError}
              </p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="mt-4 rounded-full"
                onClick={() => void reloadReviews()}
              >
                <RefreshCw className="size-3.5" />
                Thử lại
              </Button>
            </div>
          ) : (
            <>
              {/* Pending Verified Reviews from Completed Orders */}
              <section className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <h2 className="font-heading text-lg font-medium text-foreground">
                      Sản phẩm chờ đánh giá
                    </h2>
                    <p className="mt-0.5 text-xs text-[var(--sm-muted)]">
                      Sản phẩm từ các đơn hàng đã giao thành công của bạn.
                    </p>
                  </div>
                  <span className="sm-tabular rounded-full bg-[var(--sm-gold-soft)] px-2.5 py-0.5 text-xs font-semibold text-[var(--sm-gold)]">
                    {reviewsData?.pendingProducts.length ?? 0}
                  </span>
                </div>

                {!reviewsData || reviewsData.pendingProducts.length === 0 ? (
                  <p className="mt-4 rounded-2xl border border-dashed border-[var(--sm-border)] p-5 text-center text-xs text-[var(--sm-muted)]">
                    Bạn không có sản phẩm nào đang chờ đánh giá. Các thiết kế từ
                    đơn hàng hoàn tất mới sẽ hiển thị tại đây.
                  </p>
                ) : (
                  <div className="mt-4 divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
                    {reviewsData.pendingProducts.map((item) => (
                      <div
                        key={item.productId}
                        className="flex flex-wrap items-center justify-between gap-3 p-4"
                      >
                        <div className="flex min-w-0 items-center gap-3">
                          <div className="relative size-12 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                            <SimmenImage
                              src={item.productImage}
                              alt={item.productName}
                              fill
                              sizes="48px"
                              className="object-cover"
                            />
                          </div>
                          <div className="min-w-0">
                            <Link
                              href={`/products/${item.productId}`}
                              className="block truncate text-sm font-medium text-foreground hover:text-[var(--sm-gold)]"
                            >
                              {item.productName}
                            </Link>
                            <p className="mt-0.5 text-xs text-[var(--sm-muted)]">
                              {item.lastOrderId
                                ? `Đơn hoàn tất #${item.lastOrderId}`
                                : "Đã mua hàng"}
                            </p>
                          </div>
                        </div>

                        <Button
                          type="button"
                          size="sm"
                          onClick={() =>
                            setReviewTarget({
                              productId: item.productId,
                              productName: item.productName,
                              productImage: item.productImage,
                            })
                          }
                          className="h-8 rounded-full px-3.5 text-xs"
                        >
                          <MessageSquarePlus className="size-3.5" />
                          Viết đánh giá
                        </Button>
                      </div>
                    ))}
                  </div>
                )}
              </section>

              {/* Submitted Reviews */}
              <section className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
                <div className="flex items-center justify-between gap-2">
                  <h2 className="font-heading text-lg font-medium text-foreground">
                    Đánh giá đã gửi ({reviewsData?.reviews.length ?? 0})
                  </h2>
                </div>

                {!reviewsData || reviewsData.reviews.length === 0 ? (
                  <div className="mt-4">
                    <EmptyState
                      title="Bạn chưa gửi đánh giá nào"
                      description="Chia sẻ nhận xét sau khi nhận sản phẩm giúp cộng đồng khách hàng SIMMEN chọn chuẩn size hơn."
                      actionLabel="Xem đơn hàng của tôi"
                      actionHref="/account/orders"
                    />
                  </div>
                ) : (
                  <div className="mt-4 space-y-3">
                    {reviewsData.reviews.map((rev) => (
                      <article
                        key={rev.reviewId}
                        className="rounded-2xl border border-[var(--sm-border)] bg-background/50 p-4"
                      >
                        <div className="flex flex-wrap items-start justify-between gap-3">
                          <div className="flex min-w-0 items-center gap-3">
                            <div className="relative size-12 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                              <SimmenImage
                                src={rev.productImage}
                                alt={rev.productName}
                                fill
                                sizes="48px"
                                className="object-cover"
                              />
                            </div>
                            <div className="min-w-0">
                              {rev.productId ? (
                                <Link
                                  href={`/products/${rev.productId}`}
                                  className="block truncate text-sm font-semibold text-foreground hover:text-[var(--sm-gold)]"
                                >
                                  {rev.productName}
                                </Link>
                              ) : (
                                <p className="truncate text-sm font-semibold text-foreground">
                                  {rev.productName}
                                </p>
                              )}
                              <div className="mt-1 flex flex-wrap items-center gap-2">
                                <div className="inline-flex items-center gap-0.5">
                                  {[1, 2, 3, 4, 5].map((star) => (
                                    <Star
                                      key={star}
                                      className={cn(
                                        "size-3.5",
                                        star <= rev.rating
                                          ? "fill-[var(--sm-gold)] text-[var(--sm-gold)]"
                                          : "text-[var(--sm-border)]"
                                      )}
                                    />
                                  ))}
                                </div>
                                {rev.verifiedBuyer ? (
                                  <span className="inline-flex items-center gap-1 rounded-full border border-[var(--sm-gold)]/40 bg-[var(--sm-gold-soft)] px-2 py-0.5 text-[10px] font-semibold text-[var(--sm-gold)]">
                                    <CheckCircle2 className="size-3" />
                                    Đã mua hàng
                                  </span>
                                ) : null}
                              </div>
                            </div>
                          </div>
                          <span className="text-[11px] text-[var(--sm-muted)]">
                            {formatDateTime(rev.createdAt)}
                          </span>
                        </div>
                        <p className="mt-3 text-sm leading-relaxed text-foreground">
                          {rev.comment}
                        </p>
                      </article>
                    ))}
                  </div>
                )}
              </section>
            </>
          )}
        </div>
      )}

      <VerifiedReviewDialog
        open={Boolean(reviewTarget)}
        onOpenChange={(nextOpen) => {
          if (!nextOpen) setReviewTarget(null);
        }}
        product={reviewTarget}
        onSubmitted={() => {
          void reloadReviews();
        }}
      />
    </div>
  );
}
