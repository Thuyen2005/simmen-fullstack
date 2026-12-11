"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Edit3, Loader2, Plus, RotateCcw, Search, Trash2 } from "lucide-react";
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
import { Textarea } from "@/components/ui/textarea";
import { useStorefront } from "@/components/providers/storefront-provider";
import { EmptyState } from "@/components/shared/empty-state";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { triggerCatalogRevalidate } from "@/lib/admin-cache";
import { resolveAssetUrl } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { ApiResponse, CategoryDto, PageResponse } from "@/types/api";

export function AdminCategoriesView() {
  const { auth } = useStorefront();
  const isAdmin = Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");

  const [keyword, setKeyword] = useState("");
  const [submittedQ, setSubmittedQ] = useState("");
  const [page, setPage] = useState(1);
  const [catPage, setCatPage] = useState<PageResponse<CategoryDto> | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadedKey, setLoadedKey] = useState("");

  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<CategoryDto | null>(null);
  const [nameInput, setNameInput] = useState("");
  const [descInput, setDescInput] = useState("");
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<CategoryDto | null>(null);
  const [deleting, setDeleting] = useState(false);

  const queryKey = `${submittedQ}:${page}`;
  const loading = isAdmin && loadedKey !== queryKey;

  const reload = useCallback(async () => {
    const params = new URLSearchParams();
    if (submittedQ) params.set("q", submittedQ);
    params.set("page", String(page));
    params.set("pageSize", "10");

    setLoadError(null);
    try {
      const res = await apiFetch<ApiResponse<PageResponse<CategoryDto>>>(
        `/api/v1/admin/categories?${params.toString()}`,
        { method: "GET", cache: "no-store" }
      );
      setCatPage(res.data);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải danh mục.";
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
        const res = await apiFetch<ApiResponse<PageResponse<CategoryDto>>>(
          `/api/v1/admin/categories?${params.toString()}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setCatPage(res.data);
      } catch (err) {
        if (!active) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh mục.";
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

  function openCreate() {
    setEditing(null);
    setNameInput("");
    setDescInput("");
    setFormOpen(true);
  }

  function openEdit(cat: CategoryDto) {
    setEditing(cat);
    setNameInput(cat.categoryName);
    setDescInput(cat.description || "");
    setFormOpen(true);
  }

  async function handleSave(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (saving || !nameInput.trim()) return;
    setSaving(true);
    try {
      const url = editing
        ? `/api/v1/admin/categories/${editing.categoryId}`
        : "/api/v1/admin/categories";
      const res = await apiFetch<ApiResponse<CategoryDto>>(url, {
        method: editing ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          categoryName: nameInput.trim(),
          description: descInput.trim(),
        }),
      });
      toast.success(res.message || "Đã lưu danh mục.");
      void triggerCatalogRevalidate();
      setFormOpen(false);
      await reload();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể lưu danh mục."
      );
    } finally {
      setSaving(false);
    }
  }

  async function handleConfirmDelete() {
    if (!deleteTarget || deleting) return;
    setDeleting(true);
    try {
      const res = await apiFetch<ApiResponse<null>>(
        `/api/v1/admin/categories/${deleteTarget.categoryId}`,
        { method: "DELETE" }
      );
      toast.success(res.message || "Đã xóa danh mục.");
      void triggerCatalogRevalidate();
      setDeleteTarget(null);
      await reload();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể xóa danh mục."
      );
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div>
          <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            Category Architecture
          </p>
          <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
            Quản lý Danh mục Sản phẩm
          </h1>
          <p className="mt-1 text-sm text-[var(--sm-muted)]">
            {catPage ? `${catPage.totalItems} danh mục` : "Đang tải..."}
          </p>
        </div>

        <Button
          type="button"
          data-testid="admin-add-category-btn"
          onClick={openCreate}
          className="rounded-full"
        >
          <Plus className="size-4" />
          Thêm danh mục
        </Button>
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault();
          setSubmittedQ(keyword.trim());
          setPage(1);
        }}
        className="flex flex-wrap gap-2 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4 shadow-sm"
      >
        <div className="relative min-w-0 flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
          <Input
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm theo tên hoặc mô tả danh mục..."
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
        {loading && !catPage ? (
          <div className="space-y-3 p-6">
            {[1, 2, 3].map((i) => (
              <div key={i} className="h-14 animate-pulse rounded-2xl bg-muted" />
            ))}
          </div>
        ) : loadError && !catPage ? (
          <div className="p-8">
            <EmptyState
              title="Không thể tải danh sách danh mục"
              description={loadError}
              actionLabel="Thử lại"
              onRetry={() => void reload()}
            />
          </div>
        ) : catPage && catPage.items.length === 0 ? (
          <div className="p-8">
            <EmptyState
              title="Chưa có danh mục phù hợp"
              description={
                submittedQ
                  ? "Không tìm thấy danh mục nào khớp với từ khóa vừa nhập."
                  : "Chưa có danh mục nào. Hãy tạo danh mục đầu tiên."
              }
              actionLabel={submittedQ ? "Xóa từ khóa" : "Thêm danh mục"}
              onRetry={() => {
                if (submittedQ) {
                  setKeyword("");
                  setSubmittedQ("");
                  setPage(1);
                } else {
                  openCreate();
                }
              }}
            />
          </div>
        ) : (
          <div className={cn("overflow-x-auto", loading && "opacity-60")}>
            <table className="w-full min-w-[600px] text-left text-sm">
              <thead>
                <tr className="border-b border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                  <th className="px-5 py-3.5 font-medium">Danh mục</th>
                  <th className="px-4 py-3.5 font-medium">Mô tả</th>
                  <th className="px-4 py-3.5 font-medium">Sản phẩm</th>
                  <th className="px-5 py-3.5 text-right font-medium">
                    Thao tác
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--sm-border)]">
                {catPage?.items.map((cat) => (
                  <tr
                    key={cat.categoryId}
                    className="transition-colors hover:bg-muted/40"
                  >
                    <td className="min-w-[200px] px-5 py-3.5">
                      <div className="flex items-center gap-3">
                        <div className="size-11 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                          {/* eslint-disable-next-line @next/next/no-img-element */}
                          <img
                            src={resolveAssetUrl(cat.coverImage)}
                            alt={cat.categoryName}
                            onError={(e) => {
                              e.currentTarget.src = resolveAssetUrl(null);
                            }}
                            className="size-full object-cover"
                          />
                        </div>
                        <div className="min-w-0">
                          <p className="font-medium whitespace-nowrap text-foreground">
                            {cat.categoryName}
                          </p>
                          <p className="text-xs text-[var(--sm-muted)]">
                            #{cat.categoryId}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="max-w-sm truncate px-4 py-3.5 text-xs text-[var(--sm-muted)]">
                      {cat.description || "—"}
                    </td>
                    <td className="px-4 py-3.5">
                      <span className="sm-tabular rounded-full bg-[var(--sm-gold-soft)] px-2.5 py-0.5 text-xs font-semibold text-[var(--sm-gold)]">
                        {cat.productCount}
                      </span>
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <div className="inline-flex items-center gap-2">
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          data-testid={`admin-edit-category-${cat.categoryId}`}
                          onClick={() => openEdit(cat)}
                          className="h-8 rounded-full px-3 text-xs"
                        >
                          <Edit3 className="size-3.5" />
                          Sửa
                        </Button>
                        <Button
                          type="button"
                          variant="destructive"
                          size="sm"
                          data-testid={`admin-delete-category-${cat.categoryId}`}
                          onClick={() => setDeleteTarget(cat)}
                          className="h-8 rounded-full px-3 text-xs"
                        >
                          <Trash2 className="size-3.5" />
                          Xóa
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

      {catPage && catPage.totalPages > 1 ? (
        <div className="flex items-center justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!catPage.hasPrevious}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
            className="rounded-full"
          >
            Trước
          </Button>
          <span className="sm-tabular text-xs text-[var(--sm-muted)]">
            Trang {catPage.page} / {catPage.totalPages}
          </span>
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!catPage.hasNext}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-full"
          >
            Sau
          </Button>
        </div>
      ) : null}

      {/* Create / Edit Dialog */}
      <Dialog open={formOpen} onOpenChange={setFormOpen}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>
              {editing ? "Chỉnh sửa danh mục" : "Thêm danh mục mới"}
            </DialogTitle>
            <DialogDescription>
              Danh mục dùng để phân nhóm bộ sưu tập trên Storefront.
            </DialogDescription>
          </DialogHeader>
          <form onSubmit={handleSave} className="space-y-4">
            <div>
              <label className="mb-1 block text-xs font-medium">
                Tên danh mục *
              </label>
              <Input
                required
                maxLength={100}
                value={nameInput}
                onChange={(e) => setNameInput(e.target.value)}
                data-testid="admin-category-name-input"
                placeholder="Ví dụ: Phụ kiện Da"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium">Mô tả</label>
              <Textarea
                rows={3}
                maxLength={255}
                value={descInput}
                onChange={(e) => setDescInput(e.target.value)}
                placeholder="Mô tả ngắn về dòng sản phẩm..."
              />
            </div>
            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setFormOpen(false)}
                disabled={saving}
              >
                Hủy
              </Button>
              <Button
                type="submit"
                disabled={saving}
                data-testid="admin-category-save-btn"
              >
                {saving ? (
                  <Loader2 className="size-4 animate-spin" />
                ) : editing ? (
                  "Cập nhật"
                ) : (
                  "Tạo danh mục"
                )}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>

      {/* Delete Confirm Dialog */}
      <Dialog
        open={Boolean(deleteTarget)}
        onOpenChange={(next) => {
          if (!next) setDeleteTarget(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              Xóa danh mục &ldquo;{deleteTarget?.categoryName}&rdquo;?
            </DialogTitle>
            <DialogDescription>
              {deleteTarget && deleteTarget.productCount > 0
                ? `Danh mục này hiện đang có ${deleteTarget.productCount} sản phẩm liên kết — hệ thống sẽ chặn xóa để bảo toàn dữ liệu.`
                : "Thao tác này sẽ xóa vĩnh viễn danh mục khỏi hệ thống."}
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
              onClick={() => void handleConfirmDelete()}
              disabled={deleting}
              data-testid="admin-category-delete-confirm"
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
