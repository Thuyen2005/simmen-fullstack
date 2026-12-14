"use client";

import { useEffect, useState, type DragEvent, type FormEvent } from "react";
import {
  Check,
  ImagePlus,
  Loader2,
  Plus,
  Star,
  Trash2,
  Upload,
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
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Textarea } from "@/components/ui/textarea";
import { SimmenImage } from "@/components/shared/simmen-image";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { triggerCatalogRevalidate } from "@/lib/admin-cache";
import { formatVnd } from "@/lib/format";
import { cn } from "@/lib/utils";
import type {
  AdminProductDetailDto,
  AdminVariantDto,
} from "@/types/admin";
import type {
  ApiResponse,
  CategoryDto,
  ProductImageDto,
} from "@/types/api";

interface AdminProductDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  productId: number | null;
  categories: CategoryDto[];
  onSaved: () => void;
}

interface VariantDraft {
  stock: string;
  priceOverride: string;
  active: boolean;
}

function buildVariantDrafts(
  variants: AdminVariantDto[]
): Record<number, VariantDraft> {
  const drafts: Record<number, VariantDraft> = {};
  for (const v of variants) {
    drafts[v.variantId] = {
      stock: String(v.stock),
      priceOverride: v.priceOverride !== null ? String(v.priceOverride) : "",
      active: v.active,
    };
  }
  return drafts;
}

export function AdminProductDrawer(props: AdminProductDrawerProps) {
  const drawerKey = props.open
    ? `${props.productId ?? "new"}`
    : "closed";
  return <AdminProductDrawerInner key={drawerKey} {...props} />;
}

function AdminProductDrawerInner({
  open,
  onOpenChange,
  productId,
  categories,
  onSaved,
}: AdminProductDrawerProps) {
  const isEditing = productId !== null;
  const [activeTab, setActiveTab] = useState("basic");
  const [detailRetryTick, setDetailRetryTick] = useState(0);
  const [loadedKey, setLoadedKey] = useState("");
  const [detail, setDetail] = useState<AdminProductDetailDto | null>(null);
  const [detailError, setDetailError] = useState<string | null>(null);

  // Basic form state
  const [productName, setProductName] = useState("");
  const [categoryId, setCategoryId] = useState<string>(() =>
    categories[0] ? String(categories[0].categoryId) : ""
  );
  const [price, setPrice] = useState("");
  const [stock, setStock] = useState("10");
  const [sizeList, setSizeList] = useState("M,L,XL,XXL");
  const [description, setDescription] = useState("");
  const [active, setActive] = useState(true);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [dragging, setDragging] = useState(false);
  const [savingBasic, setSavingBasic] = useState(false);

  // Variants state
  const [variantDrafts, setVariantDrafts] = useState<Record<number, VariantDraft>>(
    {}
  );
  const [savingVariantId, setSavingVariantId] = useState<number | null>(null);
  const [deleteVariantTarget, setDeleteVariantTarget] =
    useState<AdminVariantDto | null>(null);
  const [newVarSku, setNewVarSku] = useState("");
  const [newVarSize, setNewVarSize] = useState("L");
  const [newVarColor, setNewVarColor] = useState("Đen");
  const [newVarHex, setNewVarHex] = useState("#141216");
  const [newVarStock, setNewVarStock] = useState("5");
  const [newVarPrice, setNewVarPrice] = useState("");
  const [addingVariant, setAddingVariant] = useState(false);

  // Gallery state
  const [uploadingGallery, setUploadingGallery] = useState(false);
  const [galleryBusyId, setGalleryBusyId] = useState<number | null>(null);

  const targetKey =
    open && isEditing && productId !== null
      ? `${productId}:${detailRetryTick}`
      : "";
  const loadingDetail = Boolean(targetKey) && loadedKey !== targetKey;

  useEffect(() => {
    return () => {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
    };
  }, [previewUrl]);

  const hydrateFromDetail = (d: AdminProductDetailDto) => {
    setDetail(d);
    setProductName(d.productName);
    setCategoryId(d.categoryId ? String(d.categoryId) : "");
    setPrice(String(d.price));
    setStock(String(d.stock));
    setSizeList(d.sizeList || "M,L,XL,XXL");
    setDescription(d.description || "");
    setActive(d.active);
    setSelectedFile(null);
    setPreviewUrl((prev) => {
      if (prev) URL.revokeObjectURL(prev);
      return null;
    });
    setVariantDrafts(buildVariantDrafts(d.variants));
  };

  useEffect(() => {
    if (!open || productId === null) return;

    let isCurrent = true;
    const currentKey = `${productId}:${detailRetryTick}`;
    async function loadDetail() {
      setDetailError(null);
      try {
        const res = await apiFetch<ApiResponse<AdminProductDetailDto>>(
          `/api/v1/admin/products/${productId}`,
          { method: "GET", cache: "no-store" }
        );
        if (!isCurrent) return;
        hydrateFromDetail(res.data);
      } catch (err) {
        if (!isCurrent) return;
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải thông tin sản phẩm.";
        setDetailError(msg);
        toast.error(msg);
      } finally {
        if (isCurrent) setLoadedKey(currentKey);
      }
    }
    void loadDetail();
    return () => {
      isCurrent = false;
    };
  }, [open, productId, detailRetryTick]);

  const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
  const ALLOWED_IMAGE_TYPES = ["image/jpeg", "image/png", "image/webp"];

  const validateImageFile = (file: File): boolean => {
    if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
      toast.error("Chỉ hỗ trợ ảnh định dạng JPG, PNG hoặc WEBP.");
      return false;
    }
    if (file.size > MAX_IMAGE_BYTES) {
      toast.error("Dung lượng ảnh vượt quá giới hạn 5MB.");
      return false;
    }
    return true;
  };

  const applyFile = (file: File | undefined) => {
    if (!file) return;
    if (!validateImageFile(file)) return;
    setSelectedFile(file);
    setPreviewUrl((prev) => {
      if (prev) URL.revokeObjectURL(prev);
      return URL.createObjectURL(file);
    });
  };

  const handleDrop = (e: DragEvent<HTMLLabelElement>) => {
    e.preventDefault();
    setDragging(false);
    applyFile(e.dataTransfer.files?.[0]);
  };

  const effectiveCategoryId =
    categoryId || (categories[0] ? String(categories[0].categoryId) : "");

  async function handleSaveBasic(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (savingBasic) return;
    const numericPrice = Number.parseInt(price.trim(), 10);
    if (!productName.trim() || !effectiveCategoryId || !price.trim()) {
      toast.error("Vui lòng điền đầy đủ tên sản phẩm, danh mục và giá bán.");
      return;
    }
    if (!Number.isFinite(numericPrice) || numericPrice <= 0) {
      toast.error("Giá bán phải lớn hơn 0 VNĐ.");
      return;
    }

    setSavingBasic(true);
    try {
      const formData = new FormData();
      formData.set("productName", productName.trim());
      formData.set("categoryId", effectiveCategoryId);
      formData.set("price", String(numericPrice));
      formData.set("stock", stock.trim() || "0");
      formData.set("sizeList", sizeList.trim() || "M,L,XL,XXL");
      formData.set("description", description.trim());
      formData.set("active", String(active));
      if (detail?.image) {
        formData.set("existingImage", detail.image);
      }
      if (selectedFile) {
        formData.set("imageFile", selectedFile);
      }

      const url = isEditing
        ? `/api/v1/admin/products/${productId}`
        : "/api/v1/admin/products";
      const res = await apiFetch<ApiResponse<AdminProductDetailDto>>(url, {
        method: isEditing ? "PUT" : "POST",
        body: formData,
      });

      toast.success(res.message || "Đã lưu thông tin sản phẩm.");
      void triggerCatalogRevalidate(res.data.productId);
      hydrateFromDetail(res.data);
      setLoadedKey(`${res.data.productId}:${detailRetryTick}`);
      onSaved();
      if (!isEditing) {
        onOpenChange(false);
      }
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể lưu sản phẩm lúc này."
      );
    } finally {
      setSavingBasic(false);
    }
  }

  async function handleAddVariant(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!detail || addingVariant) return;
    let parsedPrice: number | null = null;
    if (newVarPrice.trim()) {
      parsedPrice = Number.parseInt(newVarPrice.trim(), 10);
      if (!Number.isFinite(parsedPrice) || parsedPrice <= 0) {
        toast.error("Giá riêng biến thể phải lớn hơn 0 VNĐ.");
        return;
      }
    }

    setAddingVariant(true);
    try {
      const payload = {
        sku: newVarSku.trim() || null,
        size: newVarSize.trim() || "L",
        colorName: newVarColor.trim() || "Mặc định",
        colorHex: /^#[0-9a-fA-F]{6}$/.test(newVarHex.trim())
          ? newVarHex.trim()
          : "#141216",
        stock: Math.max(0, Number.parseInt(newVarStock, 10) || 0),
        priceOverride: parsedPrice,
      };
      const res = await apiFetch<ApiResponse<AdminVariantDto[]>>(
        `/api/v1/admin/products/${detail.productId}/variants`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload),
        }
      );
      toast.success(res.message || "Đã thêm biến thể mới.");
      setNewVarSku("");
      setNewVarPrice("");
      const nextVariants = res.data;
      const nextStock = nextVariants
        .filter((v) => v.active)
        .reduce((acc, v) => acc + v.stock, 0);
      setStock(String(nextStock));
      setDetail((prev) =>
        prev ? { ...prev, variants: nextVariants, stock: nextStock } : prev
      );
      setVariantDrafts(buildVariantDrafts(nextVariants));
      void triggerCatalogRevalidate(detail.productId);
      onSaved();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể thêm biến thể."
      );
    } finally {
      setAddingVariant(false);
    }
  }

  async function handleSaveVariant(variantId: number) {
    if (!detail || savingVariantId !== null) return;
    const draft = variantDrafts[variantId];
    if (!draft) return;
    let parsedOverride: number | null = null;
    if (draft.priceOverride.trim()) {
      parsedOverride = Number.parseInt(draft.priceOverride.trim(), 10);
      if (!Number.isFinite(parsedOverride) || parsedOverride <= 0) {
        toast.error("Giá riêng biến thể phải lớn hơn 0 VNĐ.");
        return;
      }
    }

    setSavingVariantId(variantId);
    try {
      const res = await apiFetch<ApiResponse<AdminVariantDto[]>>(
        `/api/v1/admin/products/${detail.productId}/variants/${variantId}`,
        {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            stock: Math.max(0, Number.parseInt(draft.stock, 10) || 0),
            priceOverride: parsedOverride,
            active: draft.active,
          }),
        }
      );
      toast.success(res.message || "Đã cập nhật biến thể.");
      const nextVariants = res.data;
      const nextStock = nextVariants
        .filter((v) => v.active)
        .reduce((acc, v) => acc + v.stock, 0);
      setStock(String(nextStock));
      setDetail((prev) =>
        prev ? { ...prev, variants: nextVariants, stock: nextStock } : prev
      );
      setVariantDrafts(buildVariantDrafts(nextVariants));
      void triggerCatalogRevalidate(detail.productId);
      onSaved();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể cập nhật biến thể."
      );
    } finally {
      setSavingVariantId(null);
    }
  }

  async function handleConfirmDeleteVariant() {
    if (!detail || !deleteVariantTarget || savingVariantId !== null) return;
    setSavingVariantId(deleteVariantTarget.variantId);
    try {
      const res = await apiFetch<ApiResponse<AdminVariantDto[]>>(
        `/api/v1/admin/products/${detail.productId}/variants/${deleteVariantTarget.variantId}`,
        { method: "DELETE" }
      );
      toast.success(res.message || "Đã xóa/ngừng bán biến thể.");
      setDeleteVariantTarget(null);
      const nextVariants = res.data;
      const nextStock = nextVariants
        .filter((v) => v.active)
        .reduce((acc, v) => acc + v.stock, 0);
      setStock(String(nextStock));
      setDetail((prev) =>
        prev ? { ...prev, variants: nextVariants, stock: nextStock } : prev
      );
      setVariantDrafts(buildVariantDrafts(nextVariants));
      void triggerCatalogRevalidate(detail.productId);
      onSaved();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể xóa biến thể."
      );
    } finally {
      setSavingVariantId(null);
    }
  }

  async function handleUploadGallery(file: File | undefined) {
    if (!detail || !file || uploadingGallery) return;
    if (!validateImageFile(file)) return;
    setUploadingGallery(true);
    try {
      const fd = new FormData();
      fd.set("imageFile", file);
      fd.set("altText", detail.productName);
      fd.set("setPrimary", "false");
      const res = await apiFetch<ApiResponse<ProductImageDto[]>>(
        `/api/v1/admin/products/${detail.productId}/images`,
        { method: "POST", body: fd }
      );
      toast.success(res.message || "Đã thêm ảnh thư viện.");
      setDetail((prev) => (prev ? { ...prev, galleryImages: res.data } : prev));
      void triggerCatalogRevalidate(detail.productId);
      onSaved();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError ? err.message : "Không thể tải ảnh lên."
      );
    } finally {
      setUploadingGallery(false);
    }
  }

  async function handleSetPrimary(imageId: number) {
    if (!detail || galleryBusyId !== null) return;
    setGalleryBusyId(imageId);
    try {
      const res = await apiFetch<ApiResponse<ProductImageDto[]>>(
        `/api/v1/admin/products/${detail.productId}/images/${imageId}/primary`,
        { method: "PATCH" }
      );
      toast.success(res.message || "Đã đặt làm ảnh đại diện.");
      const primaryUrl = res.data.find((i) => i.primary)?.imageUrl;
      setDetail((prev) =>
        prev
          ? {
              ...prev,
              image: primaryUrl || prev.image,
              galleryImages: res.data,
            }
          : prev
      );
      void triggerCatalogRevalidate(detail.productId);
      onSaved();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể đổi ảnh đại diện."
      );
    } finally {
      setGalleryBusyId(null);
    }
  }

  async function handleDeleteImage(imageId: number) {
    if (!detail || galleryBusyId !== null) return;
    setGalleryBusyId(imageId);
    try {
      const res = await apiFetch<ApiResponse<ProductImageDto[]>>(
        `/api/v1/admin/products/${detail.productId}/images/${imageId}`,
        { method: "DELETE" }
      );
      toast.success(res.message || "Đã xóa ảnh khỏi thư viện.");
      const primaryUrl = res.data.find((i) => i.primary)?.imageUrl;
      setDetail((prev) =>
        prev
          ? {
              ...prev,
              image: primaryUrl || prev.image,
              galleryImages: res.data,
            }
          : prev
      );
      void triggerCatalogRevalidate(detail.productId);
      onSaved();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError ? err.message : "Không thể xóa ảnh."
      );
    } finally {
      setGalleryBusyId(null);
    }
  }

  const displayedImage = previewUrl || detail?.image || null;

  return (
    <>
      <Sheet open={open} onOpenChange={onOpenChange}>
        <SheetContent
          side="right"
          className="w-full overflow-y-auto p-0 sm:max-w-2xl"
        >
          <SheetHeader className="border-b border-[var(--sm-border)] py-5 pr-12 pl-6">
            <SheetTitle className="font-heading text-xl">
              {isEditing
                ? `Chỉnh sửa sản phẩm #${productId}`
                : "Thêm sản phẩm mới"}
            </SheetTitle>
            <SheetDescription>
              Quản lý thông tin thiết kế, ảnh đại diện và tồn kho từng biến thể
              Size/Màu.
            </SheetDescription>
          </SheetHeader>

          <div className="p-6 pb-20">
            {loadingDetail ? (
              <div className="space-y-4">
                <div className="h-12 animate-pulse rounded-2xl bg-muted" />
                <div className="h-64 animate-pulse rounded-2xl bg-muted" />
              </div>
            ) : detailError && isEditing ? (
              <div className="rounded-2xl border border-destructive/30 bg-destructive/5 p-6 text-center">
                <p className="text-sm font-medium text-foreground">
                  {detailError}
                </p>
                <div className="mt-4 flex items-center justify-center gap-2">
                  <Button
                    type="button"
                    size="sm"
                    data-testid="admin-product-drawer-retry"
                    className="rounded-full"
                    onClick={() => {
                      setDetailError(null);
                      setDetailRetryTick((t) => t + 1);
                    }}
                  >
                    Thử lại
                  </Button>
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    className="rounded-full"
                    onClick={() => onOpenChange(false)}
                  >
                    Đóng bảng
                  </Button>
                </div>
              </div>
            ) : (
              <Tabs
                value={isEditing ? activeTab : "basic"}
                onValueChange={(v) => setActiveTab(String(v))}
              >
                <TabsList className="mb-5 flex h-auto w-full flex-wrap justify-start gap-1 group-data-horizontal/tabs:h-auto">
                  <TabsTrigger value="basic">Thông tin cơ bản</TabsTrigger>
                  <TabsTrigger value="variants" disabled={!isEditing}>
                    Biến thể ({detail?.variants.length ?? 0})
                  </TabsTrigger>
                  <TabsTrigger value="gallery" disabled={!isEditing}>
                    Thư viện ảnh ({detail?.galleryImages.length ?? 0})
                  </TabsTrigger>
                </TabsList>

                {/* Tab 1: Basic Info + Drag & Drop Upload */}
                <TabsContent value="basic">
                  <form onSubmit={handleSaveBasic} className="space-y-4">
                    <div className="grid gap-4 sm:grid-cols-12">
                      <div className="sm:col-span-4">
                        <label
                          onDragOver={(e) => {
                            e.preventDefault();
                            setDragging(true);
                          }}
                          onDragLeave={() => setDragging(false)}
                          onDrop={handleDrop}
                          className={cn(
                            "group relative flex aspect-[4/5] cursor-pointer flex-col items-center justify-center overflow-hidden rounded-2xl border-2 border-dashed bg-muted/40 transition-colors",
                            dragging
                              ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)]/30"
                              : "border-[var(--sm-border)] hover:border-[var(--sm-gold)]"
                          )}
                        >
                          <SimmenImage
                            src={displayedImage}
                            alt="Xem trước ảnh sản phẩm"
                            fill
                            sizes="(max-width: 640px) 100vw, 220px"
                            className="object-cover"
                          />
                          <div className="absolute inset-0 flex flex-col items-center justify-center bg-black/45 p-3 text-center text-white opacity-0 transition-opacity group-hover:opacity-100">
                            <Upload className="size-5" />
                            <span className="mt-1.5 text-xs font-medium">
                              Kéo thả hoặc bấm đổi ảnh
                            </span>
                            <span className="mt-0.5 text-[10px] opacity-80">
                              JPG / PNG / WEBP ≤ 5MB
                            </span>
                          </div>
                          <input
                            type="file"
                            accept="image/png,image/jpeg,image/webp"
                            className="sr-only"
                            onChange={(e) => applyFile(e.target.files?.[0])}
                          />
                        </label>
                      </div>

                      <div className="space-y-3 sm:col-span-8">
                        <div>
                          <label className="mb-1 block text-xs font-medium">
                            Tên sản phẩm *
                          </label>
                          <Input
                            required
                            maxLength={150}
                            value={productName}
                            onChange={(e) => setProductName(e.target.value)}
                            data-testid="admin-product-name-input"
                            placeholder="Ví dụ: Áo Polo Dệt Kim Cổ Đức"
                          />
                        </div>

                        <div>
                          <label className="mb-1 block text-xs font-medium">
                            Danh mục *
                          </label>
                          <select
                            value={effectiveCategoryId}
                            onChange={(e) => setCategoryId(e.target.value)}
                            className="w-full rounded-lg border border-input bg-background px-3 py-2 text-sm leading-normal outline-none focus:border-[var(--sm-gold)]"
                          >
                            {categories.map((c) => (
                              <option key={c.categoryId} value={c.categoryId}>
                                {c.categoryName}
                              </option>
                            ))}
                          </select>
                        </div>

                        <div className="grid gap-3 sm:grid-cols-2">
                          <div>
                            <label className="mb-1 block text-xs font-medium">
                              Giá bán (VNĐ) *
                            </label>
                            <Input
                              type="number"
                              min={0}
                              required
                              value={price}
                              onChange={(e) => setPrice(e.target.value)}
                              data-testid="admin-product-price-input"
                              placeholder="590000"
                            />
                          </div>

                          <div>
                            <label className="mb-1 block text-xs font-medium">
                              Tồn kho tổng
                            </label>
                            <Input
                              type="number"
                              min={0}
                              value={stock}
                              onChange={(e) => setStock(e.target.value)}
                              data-testid="admin-product-stock-input"
                            />
                          </div>
                        </div>

                        <div>
                          <label className="mb-1 block text-xs font-medium">
                            Danh sách Size
                          </label>
                          <Input
                            value={sizeList}
                            onChange={(e) => setSizeList(e.target.value)}
                            placeholder="M,L,XL,XXL"
                          />
                        </div>

                        <label className="flex cursor-pointer items-center gap-2 pt-1 text-xs font-medium">
                          <input
                            type="checkbox"
                            checked={active}
                            onChange={(e) => setActive(e.target.checked)}
                            className="size-4 accent-[var(--sm-gold)]"
                          />
                          <span>Đang mở bán trên Storefront</span>
                        </label>
                      </div>
                    </div>

                    <div>
                      <label className="mb-1 block text-xs font-medium">
                        Mô tả thiết kế &amp; chất liệu
                      </label>
                      <Textarea
                        rows={4}
                        maxLength={4000}
                        value={description}
                        onChange={(e) => setDescription(e.target.value)}
                        placeholder="Mô tả chi tiết chất liệu, phom dáng, cách phối..."
                      />
                    </div>

                    <div className="flex justify-end gap-2 border-t border-[var(--sm-border)] pt-4">
                      <Button
                        type="button"
                        variant="outline"
                        onClick={() => onOpenChange(false)}
                      >
                        Đóng
                      </Button>
                      <Button
                        type="submit"
                        disabled={savingBasic}
                        data-testid="admin-product-save-btn"
                      >
                        {savingBasic ? (
                          <>
                            <Loader2 className="size-4 animate-spin" />
                            Đang lưu...
                          </>
                        ) : isEditing ? (
                          "Lưu thay đổi"
                        ) : (
                          "Tạo sản phẩm"
                        )}
                      </Button>
                    </div>
                  </form>
                </TabsContent>

                {/* Tab 2: Variants */}
                <TabsContent value="variants" className="space-y-5">
                  <form
                    onSubmit={handleAddVariant}
                    className="space-y-3 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-4"
                  >
                    <p className="text-xs font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                      Thêm biến thể mới
                    </p>
                    <div className="grid gap-2.5 sm:grid-cols-3">
                      <Input
                        placeholder="SKU (tự sinh nếu trống)"
                        value={newVarSku}
                        onChange={(e) => setNewVarSku(e.target.value)}
                      />
                      <Input
                        required
                        placeholder="Size (M, L, XL...)"
                        value={newVarSize}
                        onChange={(e) => setNewVarSize(e.target.value)}
                      />
                      <Input
                        required
                        placeholder="Tên màu (Đen, Be...)"
                        value={newVarColor}
                        onChange={(e) => setNewVarColor(e.target.value)}
                      />
                      <div className="flex items-center gap-1.5">
                        <input
                          type="color"
                          aria-label="Chọn màu nhanh"
                          value={
                            /^#[0-9a-fA-F]{6}$/.test(newVarHex.trim())
                              ? newVarHex.trim()
                              : "#141216"
                          }
                          onChange={(e) => setNewVarHex(e.target.value)}
                          className="h-9 w-9 shrink-0 cursor-pointer rounded-md border border-input bg-background p-0.5"
                        />
                        <Input
                          placeholder="Hex (#141216)"
                          value={newVarHex}
                          onChange={(e) => setNewVarHex(e.target.value)}
                        />
                      </div>
                      <Input
                        type="number"
                        min={0}
                        required
                        placeholder="Tồn kho"
                        value={newVarStock}
                        onChange={(e) => setNewVarStock(e.target.value)}
                      />
                      <Input
                        type="number"
                        min={0}
                        placeholder="Giá riêng (tùy chọn)"
                        value={newVarPrice}
                        onChange={(e) => setNewVarPrice(e.target.value)}
                      />
                    </div>
                    <div className="flex justify-end">
                      <Button type="submit" size="sm" disabled={addingVariant}>
                        {addingVariant ? (
                          <Loader2 className="size-3.5 animate-spin" />
                        ) : (
                          <Plus className="size-3.5" />
                        )}
                        Thêm biến thể
                      </Button>
                    </div>
                  </form>

                  <div className="space-y-2.5">
                    {detail && detail.variants.length === 0 ? (
                      <div className="rounded-2xl border border-dashed border-[var(--sm-border)] px-4 py-8 text-center text-xs text-[var(--sm-muted)]">
                        Sản phẩm chưa có biến thể màu/size riêng. Hãy thêm biến
                        thể mới ở biểu mẫu phía trên.
                      </div>
                    ) : null}
                    {detail?.variants.map((v) => {
                      const draft = variantDrafts[v.variantId] ?? {
                        stock: String(v.stock),
                        priceOverride:
                          v.priceOverride !== null
                            ? String(v.priceOverride)
                            : "",
                        active: v.active,
                      };
                      return (
                        <div
                          key={v.variantId}
                          className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-3.5"
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <div className="flex items-center gap-2">
                              <span
                                className="size-4 rounded-full border border-[var(--sm-border)]"
                                style={{ backgroundColor: v.colorHex }}
                              />
                              <span className="text-xs font-semibold text-foreground">
                                Size {v.size} • {v.colorName}
                              </span>
                              <span className="sm-tabular text-[11px] text-[var(--sm-muted)]">
                                ({v.sku})
                              </span>
                            </div>
                            <span className="sm-price text-xs font-semibold">
                              {formatVnd(v.effectivePrice)}
                            </span>
                          </div>

                          <div className="mt-3 grid items-end gap-2 sm:grid-cols-12">
                            <div className="sm:col-span-2">
                              <label className="text-[10px] text-[var(--sm-muted)]">
                                Tồn kho
                              </label>
                              <Input
                                type="number"
                                min={0}
                                value={draft.stock}
                                onChange={(e) =>
                                  setVariantDrafts((prev) => ({
                                    ...prev,
                                    [v.variantId]: {
                                      ...draft,
                                      stock: e.target.value,
                                    },
                                  }))
                                }
                                className="h-8 text-xs"
                              />
                            </div>
                            <div className="sm:col-span-4">
                              <label className="text-[10px] text-[var(--sm-muted)]">
                                Giá riêng (trống = gốc)
                              </label>
                              <Input
                                type="number"
                                min={0}
                                value={draft.priceOverride}
                                onChange={(e) =>
                                  setVariantDrafts((prev) => ({
                                    ...prev,
                                    [v.variantId]: {
                                      ...draft,
                                      priceOverride: e.target.value,
                                    },
                                  }))
                                }
                                className="h-8 text-xs"
                              />
                            </div>
                            <label className="flex h-8 cursor-pointer items-center gap-1.5 text-xs whitespace-nowrap sm:col-span-2">
                              <input
                                type="checkbox"
                                checked={draft.active}
                                onChange={(e) =>
                                  setVariantDrafts((prev) => ({
                                    ...prev,
                                    [v.variantId]: {
                                      ...draft,
                                      active: e.target.checked,
                                    },
                                  }))
                                }
                                className="accent-[var(--sm-gold)]"
                              />
                              <span>Bán</span>
                            </label>
                            <div className="flex items-center justify-end gap-1.5 sm:col-span-4">
                              <Button
                                type="button"
                                size="xs"
                                disabled={savingVariantId === v.variantId}
                                onClick={() =>
                                  void handleSaveVariant(v.variantId)
                                }
                              >
                                <Check className="size-3" />
                                Lưu
                              </Button>
                              <Button
                                type="button"
                                size="xs"
                                variant="destructive"
                                aria-label={`Xóa biến thể ${v.sku}`}
                                onClick={() => setDeleteVariantTarget(v)}
                              >
                                <Trash2 className="size-3" />
                              </Button>
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </TabsContent>

                {/* Tab 3: Gallery */}
                <TabsContent value="gallery" className="space-y-4">
                  <label className="flex cursor-pointer items-center justify-center gap-2 rounded-2xl border-2 border-dashed border-[var(--sm-border)] bg-background/60 p-5 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]">
                    {uploadingGallery ? (
                      <Loader2 className="size-4 animate-spin text-[var(--sm-gold)]" />
                    ) : (
                      <ImagePlus className="size-4 text-[var(--sm-gold)]" />
                    )}
                    <span>
                      {uploadingGallery
                        ? "Đang tải ảnh lên..."
                        : "Chọn ảnh thêm vào thư viện sản phẩm (JPG/PNG/WEBP ≤ 5MB)"}
                    </span>
                    <input
                      type="file"
                      accept="image/png,image/jpeg,image/webp"
                      className="sr-only"
                      disabled={uploadingGallery}
                      onChange={(e) => {
                        const file = e.target.files?.[0];
                        e.currentTarget.value = "";
                        void handleUploadGallery(file);
                      }}
                    />
                  </label>

                  {detail && detail.galleryImages.length === 0 ? (
                    <div className="rounded-2xl border border-dashed border-[var(--sm-border)] px-4 py-8 text-center text-xs text-[var(--sm-muted)]">
                      Chưa có ảnh nào trong thư viện sản phẩm.
                    </div>
                  ) : null}

                  <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
                    {detail?.galleryImages.map((img, idx) => (
                      <div
                        key={img.imageId ?? idx}
                        className="overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]"
                      >
                        <div className="relative aspect-[4/5] bg-muted">
                          <SimmenImage
                            src={img.imageUrl}
                            alt={img.altText}
                            fill
                            sizes="(max-width: 640px) 50vw, 200px"
                            className="object-cover"
                          />
                          {img.primary ? (
                            <span className="absolute top-2 left-2 rounded-full bg-[var(--sm-gold)] px-2 py-0.5 text-[10px] font-bold text-[#0b0d11]">
                              Ảnh chính
                            </span>
                          ) : null}
                        </div>
                        {img.imageId ? (
                          <div className="flex items-center justify-between gap-1 p-2">
                            {!img.primary ? (
                              <Button
                                type="button"
                                size="xs"
                                variant="outline"
                                disabled={galleryBusyId === img.imageId}
                                onClick={() =>
                                  void handleSetPrimary(img.imageId!)
                                }
                              >
                                <Star className="size-3" />
                                Đặt chính
                              </Button>
                            ) : (
                              <span className="text-[11px] text-[var(--sm-muted)]">
                                Mặc định
                              </span>
                            )}
                            <Button
                              type="button"
                              size="xs"
                              variant="destructive"
                              aria-label={`Xóa ảnh ${img.altText || detail.productName}`}
                              disabled={galleryBusyId === img.imageId}
                              onClick={() =>
                                void handleDeleteImage(img.imageId!)
                              }
                            >
                              <Trash2 className="size-3" />
                            </Button>
                          </div>
                        ) : null}
                      </div>
                    ))}
                  </div>
                </TabsContent>
              </Tabs>
            )}
          </div>
        </SheetContent>
      </Sheet>

      <Dialog
        open={Boolean(deleteVariantTarget)}
        onOpenChange={(next) => {
          if (!next && savingVariantId === null) setDeleteVariantTarget(null);
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Xác nhận xóa biến thể?</DialogTitle>
            <DialogDescription>
              Biến thể{" "}
              <span className="font-semibold text-foreground">
                {deleteVariantTarget?.sku}
              </span>{" "}
              sẽ bị xóa (hoặc chuyển sang ngừng bán nếu đã phát sinh đơn hàng).
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              disabled={savingVariantId !== null}
              onClick={() => setDeleteVariantTarget(null)}
            >
              Hủy
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={savingVariantId !== null}
              onClick={() => void handleConfirmDeleteVariant()}
            >
              {savingVariantId === deleteVariantTarget?.variantId ? (
                <>
                  <Loader2 className="size-4 animate-spin" />
                  Đang xóa...
                </>
              ) : (
                "Xác nhận xóa"
              )}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
