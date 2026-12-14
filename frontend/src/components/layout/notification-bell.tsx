"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  AlertCircle,
  Bell,
  CheckCheck,
  Loader2,
  Package,
  RotateCcw,
  Sparkles,
} from "lucide-react";
import { toast } from "sonner";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { resolveNotificationHref } from "@/lib/format";
import { cn } from "@/lib/utils";
import type {
  ApiResponse,
  NotificationDto,
  NotificationsResponse,
} from "@/types/api";

function formatShortTime(raw: string): string {
  try {
    return new Intl.DateTimeFormat("vi-VN", {
      day: "2-digit",
      month: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
    }).format(new Date(raw));
  } catch {
    return "";
  }
}

export function NotificationBell() {
  const router = useRouter();
  const { unreadCount, setUnreadCount } = useStorefront();
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [retryTick, setRetryTick] = useState(0);
  const [markingAll, setMarkingAll] = useState(false);
  const [items, setItems] = useState<NotificationDto[]>([]);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    let active = true;
    async function load() {
      try {
        const res = await apiFetch<ApiResponse<NotificationsResponse>>(
          "/api/v1/account/notifications?page=1&pageSize=6",
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setItems(res.data.page.items);
        setLoadError(null);
        setUnreadCount(res.data.unreadCount);
      } catch (err) {
        if (!active) return;
        setLoadError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải thông báo lúc này."
        );
      } finally {
        if (active) setLoading(false);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [open, retryTick, setUnreadCount]);

  useEffect(() => {
    if (!open) return;
    function handleOutsideClick(event: MouseEvent) {
      if (
        containerRef.current &&
        !containerRef.current.contains(event.target as Node)
      ) {
        setOpen(false);
      }
    }
    function handleEscape(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setOpen(false);
      }
    }
    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [open]);

  async function handleMarkAllRead() {
    if (markingAll) return;
    setMarkingAll(true);
    try {
      const res = await apiFetch<
        ApiResponse<{ updatedCount: number; unreadCount: number }>
      >("/api/v1/account/notifications/read-all", { method: "POST" });
      setItems((prev) => prev.map((n) => ({ ...n, isRead: true })));
      setUnreadCount(res.data?.unreadCount ?? 0);
      toast.success(res.message || "Đã đánh dấu đọc tất cả thông báo.");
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

  async function handleNotificationClick(item: NotificationDto) {
    if (!item.isRead) {
      setItems((prev) =>
        prev.map((n) =>
          n.notificationId === item.notificationId ? { ...n, isRead: true } : n
        )
      );
      setUnreadCount(Math.max(0, unreadCount - 1));
      try {
        const res = await apiFetch<
          ApiResponse<{ updated: boolean; unreadCount: number }>
        >(`/api/v1/account/notifications/${item.notificationId}/read`, {
          method: "POST",
        });
        if (typeof res.data?.unreadCount === "number") {
          setUnreadCount(res.data.unreadCount);
        }
      } catch {
        // Optimistic update remains harmless if network fails
      }
    }
    setOpen(false);
    const target = resolveNotificationHref(item.linkUrl, item.type);
    if (target) {
      router.push(target);
    }
  }

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        data-testid="navbar-notification-bell"
        aria-label="Thông báo"
        aria-expanded={open}
        aria-haspopup="dialog"
        onClick={() => {
          const next = !open;
          if (next) {
            setLoading(true);
            setLoadError(null);
          }
          setOpen(next);
        }}
        className="relative inline-flex size-9 items-center justify-center rounded-full text-foreground transition-colors hover:bg-[var(--sm-gold-soft)] hover:text-[var(--sm-gold)]"
      >
        <Bell className="size-[18px]" strokeWidth={1.6} />
        {unreadCount > 0 ? (
          <span
            data-testid="navbar-notification-unread"
            className="sm-tabular absolute -top-0.5 -right-0.5 flex min-w-4 items-center justify-center rounded-full bg-[var(--sm-gold)] px-1 text-[10px] font-bold text-[#0b0d11]"
          >
            {unreadCount > 9 ? "9+" : unreadCount}
          </span>
        ) : null}
      </button>

      {open ? (
        <div
          role="dialog"
          aria-label="Danh sách thông báo"
          className="fixed top-[4.5rem] right-3 left-3 z-50 overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] shadow-2xl sm:absolute sm:top-full sm:right-0 sm:left-auto sm:mt-2 sm:w-96"
        >
          <div className="flex items-center justify-between border-b border-[var(--sm-border)] px-4 py-3">
            <div>
              <p className="font-heading text-sm font-semibold text-foreground">
                Thông báo
              </p>
              <p className="text-[11px] text-[var(--sm-muted)]">
                {unreadCount > 0
                  ? `${unreadCount} thông báo chưa đọc`
                  : "Tất cả đã được cập nhật"}
              </p>
            </div>
            {unreadCount > 0 ? (
              <button
                type="button"
                data-testid="notification-mark-all"
                disabled={markingAll}
                onClick={() => void handleMarkAllRead()}
                className="inline-flex items-center gap-1 rounded-full border border-[var(--sm-border)] px-2.5 py-1 text-[11px] font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)] disabled:opacity-50"
              >
                {markingAll ? (
                  <Loader2 className="size-3 animate-spin" />
                ) : (
                  <CheckCheck className="size-3 text-[var(--sm-gold)]" />
                )}
                <span>Đọc tất cả</span>
              </button>
            ) : null}
          </div>

          <div className="max-h-80 divide-y divide-[var(--sm-border)] overflow-y-auto">
            {loading && items.length === 0 ? (
              <div className="space-y-2 p-4">
                {[1, 2, 3].map((idx) => (
                  <div
                    key={idx}
                    className="h-14 animate-pulse rounded-xl bg-muted"
                  />
                ))}
              </div>
            ) : loadError && items.length === 0 ? (
              <div role="alert" className="px-6 py-8 text-center">
                <AlertCircle
                  className="mx-auto size-7 text-[var(--sm-crimson)]"
                  strokeWidth={1.5}
                />
                <p className="mt-2 text-xs text-[var(--sm-muted)]">
                  {loadError}
                </p>
                <button
                  type="button"
                  data-testid="notification-bell-retry"
                  onClick={() => {
                    setLoading(true);
                    setLoadError(null);
                    setRetryTick((t) => t + 1);
                  }}
                  className="mt-3 inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-border)] px-3 py-1 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
                >
                  <RotateCcw className="size-3" />
                  Thử lại
                </button>
              </div>
            ) : items.length === 0 ? (
              <div className="px-6 py-8 text-center">
                <Bell
                  className="mx-auto size-7 text-[var(--sm-muted)]"
                  strokeWidth={1.4}
                />
                <p className="mt-2 text-xs text-[var(--sm-muted)]">
                  Chưa có thông báo mới nào cho tài khoản của bạn.
                </p>
              </div>
            ) : (
              <>
                {loadError ? (
                  <div
                    role="alert"
                    className="flex items-center justify-between gap-2 bg-destructive/10 px-4 py-2 text-[11px] text-destructive"
                  >
                    <span className="truncate">{loadError}</span>
                    <button
                      type="button"
                      data-testid="notification-bell-retry"
                      onClick={() => {
                        setLoading(true);
                        setLoadError(null);
                        setRetryTick((t) => t + 1);
                      }}
                      className="shrink-0 font-semibold underline"
                    >
                      Thử lại
                    </button>
                  </div>
                ) : null}
                {items.map((item) => {
                const isLoyalty = item.type?.toUpperCase() === "LOYALTY";
                return (
                  <button
                    key={item.notificationId}
                    type="button"
                    onClick={() => void handleNotificationClick(item)}
                    className={cn(
                      "flex w-full items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-muted/50",
                      !item.isRead && "bg-[var(--sm-gold-soft)]/35"
                    )}
                  >
                    <span
                      className={cn(
                        "mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-full border border-[var(--sm-border)] bg-background",
                        !item.isRead && "border-[var(--sm-gold)]/50"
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
                      <div className="flex items-start justify-between gap-2">
                        <p className="line-clamp-1 text-xs font-semibold text-foreground">
                          {item.title}
                        </p>
                        {!item.isRead ? (
                          <span className="mt-1 size-2 shrink-0 rounded-full bg-[var(--sm-gold)]" />
                        ) : null}
                      </div>
                      <p className="mt-0.5 line-clamp-2 text-[11px] leading-relaxed text-[var(--sm-muted)]">
                        {item.message}
                      </p>
                      <p className="mt-1 text-[10px] text-[var(--sm-muted)]">
                        {formatShortTime(item.createdAt)}
                      </p>
                    </div>
                  </button>
                );
              })}
              </>
            )}
          </div>

          <div className="border-t border-[var(--sm-border)] bg-background/60 px-4 py-2.5 text-center">
            <Link
              href="/account/notifications"
              onClick={() => setOpen(false)}
              className="text-xs font-semibold text-[var(--sm-gold)] hover:underline"
            >
              Xem tất cả thông báo &amp; đánh giá
            </Link>
          </div>
        </div>
      ) : null}
    </div>
  );
}
