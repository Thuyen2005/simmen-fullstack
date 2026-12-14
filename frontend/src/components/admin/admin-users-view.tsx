"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import {
  Loader2,
  Lock,
  RotateCcw,
  Search,
  Shield,
  Unlock,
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
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type { AdminUserDto } from "@/types/admin";
import type { ApiResponse, PageResponse } from "@/types/api";

export function AdminUsersView() {
  const mounted = useMounted();
  const { auth } = useStorefront();
  const isAdmin =
    mounted && Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");
  const currentUserId = auth?.user?.userId ?? null;

  const [keyword, setKeyword] = useState("");
  const [submittedQ, setSubmittedQ] = useState("");
  const [page, setPage] = useState(1);

  const [userPage, setUserPage] = useState<PageResponse<AdminUserDto> | null>(
    null
  );
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadedKey, setLoadedKey] = useState("");

  const [lockTarget, setLockTarget] = useState<AdminUserDto | null>(null);
  const [roleTarget, setRoleTarget] = useState<AdminUserDto | null>(null);
  const [mutating, setMutating] = useState(false);

  const queryKey = `${submittedQ}:${page}`;
  const loading = isAdmin && loadedKey !== queryKey;

  const reload = useCallback(async () => {
    const params = new URLSearchParams();
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    setLoadError(null);
    try {
      const res = await apiFetch<ApiResponse<PageResponse<AdminUserDto>>>(
        `/api/v1/admin/users?${params.toString()}`,
        { method: "GET", cache: "no-store" }
      );
      setUserPage(res.data);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh sách khách hàng.";
      setLoadError(msg);
      toast.error(msg);
    } finally {
      setLoadedKey(queryKey);
    }
  }, [submittedQ, page, queryKey]);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    const params = new URLSearchParams();
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    async function load() {
      setLoadError(null);
      try {
        const res = await apiFetch<ApiResponse<PageResponse<AdminUserDto>>>(
          `/api/v1/admin/users?${params.toString()}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setUserPage(res.data);
      } catch (err) {
        if (!active) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách khách hàng.";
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
  }, [isAdmin, submittedQ, page, queryKey]);

  function handleSearch(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSubmittedQ(keyword.trim());
    setPage(1);
  }

  async function handleConfirmToggleActive() {
    if (!lockTarget || mutating) return;
    setMutating(true);
    try {
      const res = await apiFetch<
        ApiResponse<{ userId: number; active: boolean }>
      >(`/api/v1/admin/users/${lockTarget.userId}/toggle-active`, {
        method: "PATCH",
      });
      toast.success(res.message);
      setLockTarget(null);
      setUserPage((prev) =>
        prev
          ? {
              ...prev,
              items: prev.items.map((u) =>
                u.userId === res.data.userId
                  ? { ...u, active: res.data.active }
                  : u
              ),
            }
          : prev
      );
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể cập nhật trạng thái tài khoản."
      );
    } finally {
      setMutating(false);
    }
  }

  async function handleConfirmRoleChange() {
    if (!roleTarget || mutating) return;
    const nextRole = roleTarget.role === 1 ? 0 : 1;
    setMutating(true);
    try {
      const res = await apiFetch<
        ApiResponse<{ userId: number; role: number; roleName: "ADMIN" | "USER" }>
      >(`/api/v1/admin/users/${roleTarget.userId}/role`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ role: nextRole }),
      });
      toast.success(res.message);
      setRoleTarget(null);
      setUserPage((prev) =>
        prev
          ? {
              ...prev,
              items: prev.items.map((u) =>
                u.userId === res.data.userId
                  ? { ...u, role: res.data.role, roleName: res.data.roleName }
                  : u
              ),
            }
          : prev
      );
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể cập nhật vai trò người dùng."
      );
    } finally {
      setMutating(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          Customer Governance
        </p>
        <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
          Quản lý Tài khoản Khách hàng
        </h1>
        <p className="mt-1 text-sm text-[var(--sm-muted)]">
          {userPage ? `${userPage.totalItems} tài khoản` : "Đang tải..."}
        </p>
      </div>

      <form
        onSubmit={handleSearch}
        className="flex flex-wrap gap-2 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 shadow-sm"
      >
        <div className="relative min-w-0 flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
          <Input
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm họ tên, username, email hoặc SĐT..."
            className="pl-9"
          />
        </div>
        <Button type="submit" variant="outline">
          Tìm
        </Button>
        {submittedQ ? (
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={() => {
              setKeyword("");
              setSubmittedQ("");
              setPage(1);
            }}
            className="h-9 rounded-full text-xs text-[var(--sm-muted)]"
          >
            <RotateCcw className="size-3.5" />
            Đặt lại
          </Button>
        ) : null}
      </form>

      <div className="overflow-hidden rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] shadow-sm">
        {loading && !userPage ? (
          <div className="space-y-3 p-6">
            {[1, 2, 3, 4].map((i) => (
              <div key={i} className="h-14 animate-pulse rounded-2xl bg-muted" />
            ))}
          </div>
        ) : loadError && !userPage ? (
          <div className="p-8">
            <EmptyState
              title="Không thể tải danh sách khách hàng"
              description={loadError}
              actionLabel="Thử lại"
              onRetry={() => void reload()}
            />
          </div>
        ) : userPage && userPage.items.length === 0 ? (
          <div className="p-8">
            <EmptyState
              title="Không tìm thấy tài khoản"
              description="Thử nhập từ khóa khác hoặc xóa bộ lọc tìm kiếm."
              actionLabel="Xóa tìm kiếm"
              onRetry={() => {
                setKeyword("");
                setSubmittedQ("");
                setPage(1);
              }}
            />
          </div>
        ) : (
          <div className={cn("overflow-x-auto", loading && "opacity-60")}>
            <table className="w-full min-w-[740px] text-left text-sm">
              <thead>
                <tr className="border-b border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                  <th className="px-5 py-3.5 font-medium">Tài khoản</th>
                  <th className="px-4 py-3.5 font-medium">Liên hệ</th>
                  <th className="px-4 py-3.5 font-medium">Vai trò</th>
                  <th className="px-4 py-3.5 font-medium">Loyalty</th>
                  <th className="px-4 py-3.5 font-medium">Trạng thái</th>
                  <th className="px-5 py-3.5 text-right font-medium">
                    Thao tác
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--sm-border)]">
                {userPage?.items.map((u) => {
                  const isSelf = currentUserId === u.userId;
                  return (
                    <tr
                      key={u.userId}
                      className="transition-colors hover:bg-muted/40"
                    >
                      <td className="px-5 py-3.5">
                        <p className="font-medium text-foreground">
                          {u.fullName}
                        </p>
                        <p className="text-xs text-[var(--sm-muted)]">
                          @{u.username} • #{u.userId}
                        </p>
                      </td>
                      <td className="px-4 py-3.5 text-xs">
                        <p className="text-foreground">{u.email}</p>
                        <p className="sm-tabular text-[var(--sm-muted)]">
                          {u.phone || "—"}
                        </p>
                      </td>
                      <td className="px-4 py-3.5">
                        <span
                          className={cn(
                            "inline-flex rounded-full px-2.5 py-0.5 text-[11px] font-semibold",
                            u.roleName === "ADMIN"
                              ? "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                              : "bg-muted text-foreground"
                          )}
                        >
                          {u.roleName}
                        </span>
                      </td>
                      <td className="sm-tabular px-4 py-3.5 text-xs font-medium text-foreground">
                        {u.loyaltyPoints.toLocaleString("vi-VN")} điểm
                      </td>
                      <td className="px-4 py-3.5">
                        <span
                          className={cn(
                            "inline-flex rounded-full px-2.5 py-0.5 text-[11px] font-semibold",
                            u.active
                              ? "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400"
                              : "bg-destructive/10 text-[var(--sm-crimson)]"
                          )}
                        >
                          {u.active ? "Hoạt động" : "Đang khóa"}
                        </span>
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        {isSelf ? (
                          <span className="text-xs text-[var(--sm-muted)]">
                            Tài khoản hiện tại
                          </span>
                        ) : (
                          <div className="inline-flex items-center gap-2">
                            <Button
                              type="button"
                              variant="outline"
                              size="sm"
                              data-testid={`admin-user-role-${u.userId}`}
                              onClick={() => setRoleTarget(u)}
                              className="h-8 rounded-full px-3 text-xs"
                            >
                              <Shield className="size-3.5" />
                              {u.role === 1 ? "Hạ USER" : "Lên ADMIN"}
                            </Button>
                            <Button
                              type="button"
                              variant={u.active ? "destructive" : "outline"}
                              size="sm"
                              data-testid={`admin-user-lock-${u.userId}`}
                              onClick={() => setLockTarget(u)}
                              className="h-8 rounded-full px-3 text-xs"
                            >
                              {u.active ? (
                                <>
                                  <Lock className="size-3.5" />
                                  Khóa
                                </>
                              ) : (
                                <>
                                  <Unlock className="size-3.5" />
                                  Mở khóa
                                </>
                              )}
                            </Button>
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {userPage && userPage.totalPages > 1 ? (
        <div className="flex items-center justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!userPage.hasPrevious}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
            className="rounded-full"
          >
            Trước
          </Button>
          <span className="sm-tabular text-xs text-[var(--sm-muted)]">
            Trang {userPage.page} / {userPage.totalPages}
          </span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!userPage.hasNext}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-full"
          >
            Sau
          </Button>
        </div>
      ) : null}

      {/* Lock/Unlock Confirm Dialog */}
      <Dialog
        open={Boolean(lockTarget)}
        onOpenChange={(next) => {
          if (!next) setLockTarget(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {lockTarget?.active
                ? `Khóa tài khoản @${lockTarget.username}?`
                : `Mở khóa tài khoản @${lockTarget?.username}?`}
            </DialogTitle>
            <DialogDescription>
              {lockTarget?.active
                ? "Tài khoản sẽ bị đăng xuất ngay khỏi các phiên hoạt động và không thể đăng nhập lại cho đến khi được mở khóa."
                : "Người dùng sẽ có thể đăng nhập và mua sắm bình thường trở lại."}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => setLockTarget(null)}
              disabled={mutating}
            >
              Hủy
            </Button>
            <Button
              type="button"
              variant={lockTarget?.active ? "destructive" : "default"}
              disabled={mutating}
              data-testid="admin-user-lock-confirm"
              onClick={() => void handleConfirmToggleActive()}
            >
              {mutating ? (
                <Loader2 className="size-4 animate-spin" />
              ) : lockTarget?.active ? (
                "Xác nhận khóa"
              ) : (
                "Xác nhận mở khóa"
              )}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Role Confirm Dialog */}
      <Dialog
        open={Boolean(roleTarget)}
        onOpenChange={(next) => {
          if (!next) setRoleTarget(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              Thay đổi quyền hạn cho @{roleTarget?.username}?
            </DialogTitle>
            <DialogDescription>
              {roleTarget?.role === 1
                ? "Tài khoản sẽ chuyển từ ADMIN xuống quyền khách hàng USER."
                : "Tài khoản sẽ được cấp quyền ADMIN truy cập toàn bộ SIMMEN Admin Studio."}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => setRoleTarget(null)}
              disabled={mutating}
            >
              Hủy
            </Button>
            <Button
              type="button"
              disabled={mutating}
              data-testid="admin-user-role-confirm"
              onClick={() => void handleConfirmRoleChange()}
            >
              {mutating ? (
                <Loader2 className="size-4 animate-spin" />
              ) : (
                "Xác nhận phân quyền"
              )}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
