"use client";

import { useState, type FormEvent } from "react";
import { CheckCircle2, Loader2, Star } from "lucide-react";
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
import { Textarea } from "@/components/ui/textarea";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { resolveAssetUrl } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { ApiResponse, ProductReviewDto } from "@/types/api";

const STAR_LABELS: Record<number, string> = {
  1: "Chưa hài lòng",
  2: "Cần cải thiện",
  3: "Ổn",
  4: "Rất tốt",
  5: "Xuất sắc",
};

interface VerifiedReviewDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  product: {
    productId: number;
    productName: string;
    productImage?: string | null;
  } | null;
  onSubmitted?: () => void;
}

export function VerifiedReviewDialog({
  open,
  onOpenChange,
  product,
  onSubmitted,
}: VerifiedReviewDialogProps) {
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState("");
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!product || submitting) return;
    const clean = comment.trim();
    if (!clean) {
      toast.error("Vui lòng nhập cảm nhận của bạn về sản phẩm.");
      return;
    }

    setSubmitting(true);
    try {
      const res = await apiFetch<ApiResponse<ProductReviewDto>>(
        `/api/v1/products/${product.productId}/reviews`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ rating, comment: clean }),
        }
      );
      toast.success(res.message || "Cảm ơn bạn đã gửi đánh giá sản phẩm.");
      setComment("");
      setRating(5);
      onOpenChange(false);
      onSubmitted?.();
    } catch (err) {
      toast.error(
        err instanceof ApiClientError
          ? err.message
          : "Không thể gửi đánh giá lúc này."
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Đánh giá thiết kế đã mua</DialogTitle>
          <DialogDescription>
            Chia sẻ trải nghiệm thực tế về chất liệu, đường may và phom dáng.
          </DialogDescription>
        </DialogHeader>

        {product ? (
          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="flex items-center gap-3 rounded-xl border border-[var(--sm-border)] bg-background/60 p-3">
              <div className="size-12 shrink-0 overflow-hidden rounded-lg border border-[var(--sm-border)] bg-muted">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src={resolveAssetUrl(product.productImage)}
                  alt={product.productName}
                  className="size-full object-cover"
                />
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium text-foreground">
                  {product.productName}
                </p>
                <span className="mt-0.5 inline-flex items-center gap-1 text-[11px] font-medium text-[var(--sm-gold)]">
                  <CheckCircle2 className="size-3" />
                  Đánh giá từ đơn hàng đã hoàn tất
                </span>
              </div>
            </div>

            <div>
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-foreground">
                  Mức độ hài lòng
                </span>
                <span className="text-xs font-medium text-[var(--sm-gold)]">
                  {STAR_LABELS[rating]}
                </span>
              </div>
              <div className="mt-2 flex items-center gap-1.5">
                {[1, 2, 3, 4, 5].map((star) => (
                  <button
                    key={star}
                    type="button"
                    aria-label={`Chọn ${star} sao`}
                    onClick={() => setRating(star)}
                    className="rounded-lg p-1.5 transition-transform hover:scale-110"
                  >
                    <Star
                      className={cn(
                        "size-6",
                        star <= rating
                          ? "fill-[var(--sm-gold)] text-[var(--sm-gold)]"
                          : "text-[var(--sm-border)]"
                      )}
                    />
                  </button>
                ))}
              </div>
            </div>

            <div>
              <div className="mb-1.5 flex items-center justify-between text-xs">
                <label
                  htmlFor="verified-review-comment"
                  className="font-medium text-foreground"
                >
                  Nhận xét chi tiết
                </label>
                <span className="sm-tabular text-[var(--sm-muted)]">
                  {comment.length}/500
                </span>
              </div>
              <Textarea
                id="verified-review-comment"
                maxLength={500}
                rows={4}
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                placeholder="Ví dụ: Vải đứng phom, đường chỉ gọn, 1m72 mặc size L vừa đẹp..."
                className="border-[var(--sm-border)] bg-background text-sm"
              />
            </div>

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => onOpenChange(false)}
                disabled={submitting}
              >
                Để sau
              </Button>
              <Button
                type="submit"
                disabled={submitting}
                data-testid="verified-review-submit"
              >
                {submitting ? (
                  <>
                    <Loader2 className="size-4 animate-spin" />
                    Đang gửi...
                  </>
                ) : (
                  "Gửi đánh giá"
                )}
              </Button>
            </DialogFooter>
          </form>
        ) : null}
      </DialogContent>
    </Dialog>
  );
}
