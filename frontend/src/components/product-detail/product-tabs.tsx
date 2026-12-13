"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import {
  CheckCircle2,
  Loader2,
  MessageSquarePlus,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Star,
} from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Textarea } from "@/components/ui/textarea";
import { SheenButton } from "@/components/motion/sheen-button";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { cn } from "@/lib/utils";
import type {
  ApiResponse,
  PageResponse,
  ProductDetailResponse,
  ProductReviewDto,
  RatingStatsDto,
} from "@/types/api";

interface ProductTabsProps {
  productId: number;
  productName: string;
  categoryName: string;
  description: string | null;
  selectedSku?: string;
  initialRatingStats: RatingStatsDto;
  initialReviews: PageResponse<ProductReviewDto>;
  activeTab: string;
  onTabChange: (tab: string) => void;
}

function formatReviewDate(raw: string): string {
  try {
    const dt = new Date(raw);
    if (Number.isNaN(dt.getTime())) return "";
    return new Intl.DateTimeFormat("vi-VN", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
    }).format(dt);
  } catch {
    return "";
  }
}

function StarRow({ rating, sizeClass = "size-3.5" }: { rating: number; sizeClass?: string }) {
  return (
    <div className="inline-flex items-center gap-0.5" aria-label={`${rating} trên 5 sao`}>
      {[1, 2, 3, 4, 5].map((star) => (
        <Star
          key={star}
          className={cn(
            sizeClass,
            star <= rating
              ? "fill-[var(--sm-gold)] text-[var(--sm-gold)]"
              : "text-[var(--sm-border)]"
          )}
        />
      ))}
    </div>
  );
}

export function ProductTabs({
  productId,
  productName,
  categoryName,
  description,
  selectedSku,
  initialRatingStats,
  initialReviews,
  activeTab,
  onTabChange,
}: ProductTabsProps) {
  const { auth } = useStorefront();
  const [ratingStats, setRatingStats] = useState<RatingStatsDto>(initialRatingStats);
  const [reviewsPage, setReviewsPage] = useState<PageResponse<ProductReviewDto>>(initialReviews);
  const [selectedStar, setSelectedStar] = useState<number | null>(null);
  const [loadingReviews, setLoadingReviews] = useState(false);

  // Review submission state
  const [formRating, setFormRating] = useState(5);
  const [formComment, setFormComment] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const loadReviews = async (starFilter: number | null, page: number) => {
    setLoadingReviews(true);
    try {
      const params = new URLSearchParams();
      params.set("reviewPage", String(page));
      params.set("reviewSize", "6");
      if (starFilter !== null) {
        params.set("rating", String(starFilter));
      }
      const res = await fetch(
        `/api/v1/products/${productId}?${params.toString()}`,
        { cache: "no-store" }
      );
      if (!res.ok) {
        throw new Error("Không thể tải đánh giá.");
      }
      const json = (await res.json()) as ApiResponse<ProductDetailResponse>;
      if (json.success && json.data) {
        setRatingStats(json.data.ratingStats);
        setReviewsPage(json.data.reviews);
      }
    } catch {
      toast.error("Không thể cập nhật danh sách đánh giá lúc này.");
    } finally {
      setLoadingReviews(false);
    }
  };

  const handleStarFilter = (star: number | null) => {
    setSelectedStar(star);
    void loadReviews(star, 1);
  };

  const handleReviewSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const clean = formComment.trim();
    if (!clean) {
      toast.error("Vui lòng nhập nhận xét của bạn về sản phẩm.");
      return;
    }
    setSubmitting(true);
    try {
      const res = await apiFetch<ApiResponse<ProductReviewDto>>(
        `/api/v1/products/${productId}/reviews`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            rating: formRating,
            comment: clean,
          }),
        }
      );
      toast.success(res.message || "Cảm ơn bạn đã gửi đánh giá.");
      setFormComment("");
      setFormRating(5);
      setSelectedStar(null);
      await loadReviews(null, 1);
    } catch (err) {
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể gửi đánh giá lúc này.";
      toast.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  const totalCount = ratingStats.totalReviews || 0;

  return (
    <section
      id="product-tabs"
      className="mt-14 border-t border-[var(--sm-border)] pt-10"
    >
      <Tabs
        value={activeTab}
        onValueChange={(val) => onTabChange(String(val))}
      >
        <TabsList
          variant="line"
          className="mb-6 flex h-auto w-full flex-wrap justify-start gap-2 border-b border-[var(--sm-border)] pb-1 group-data-horizontal/tabs:h-auto"
        >
          <TabsTrigger value="description" className="px-4 py-2 text-sm">
            Mô tả thiết kế
          </TabsTrigger>
          <TabsTrigger value="care" className="px-4 py-2 text-sm">
            Chất liệu &amp; Bảo quản
          </TabsTrigger>
          <TabsTrigger value="reviews" className="px-4 py-2 text-sm">
            Đánh giá khách hàng ({totalCount})
          </TabsTrigger>
        </TabsList>

        <TabsContent value="description" className="space-y-4">
          <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 sm:p-8">
            <div className="mb-4 flex flex-wrap items-center gap-3">
              <Badge variant="outline" className="border-[var(--sm-gold)]/45 text-[var(--sm-gold)]">
                {categoryName || "SIMMEN Signature"}
              </Badge>
              {selectedSku ? (
                <span className="sm-tabular text-xs text-[var(--sm-muted)]">
                  SKU: {selectedSku}
                </span>
              ) : null}
            </div>
            <h2 className="font-heading text-xl font-semibold text-foreground">
              {productName}
            </h2>
            <p className="mt-3 max-w-3xl text-sm leading-relaxed text-[var(--sm-muted)] sm:text-base">
              {description ||
                "Thiết kế nằm trong dòng sản phẩm chủ lực của SIMMEN, chú trọng tỷ lệ cầu vai, đường cắt may tinh giản và cảm giác thoải mái khi mặc suốt ngày dài."}
            </p>
            <ul className="mt-6 grid gap-3 text-sm text-foreground sm:grid-cols-2">
              <li className="flex items-start gap-2.5">
                <Sparkles className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold)]" />
                <span>Phom dáng tinh chỉnh theo tỷ lệ hình thể nam giới Việt Nam.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <CheckCircle2 className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold)]" />
                <span>Đường may tỉ mỉ, giữ độ đứng dáng và hạn chế nhăn nhàu.</span>
              </li>
            </ul>
          </div>
        </TabsContent>

        <TabsContent value="care" className="space-y-4">
          <div className="grid gap-6 md:grid-cols-2">
            <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6">
              <h3 className="font-heading text-lg font-semibold text-foreground">
                Hướng dẫn bảo quản chuẩn Atelier
              </h3>
              <ul className="mt-4 space-y-2.5 text-sm leading-relaxed text-[var(--sm-muted)]">
                <li>• Giặt máy chế độ nhẹ với nước lạnh dưới 30°C hoặc giặt tay với sản phẩm cùng tông màu.</li>
                <li>• Sử dụng túi giặt cho trang phục dệt kim / Polo để bảo vệ bề mặt sợi vải.</li>
                <li>• Phơi bằng móc vai bản rộng nơi thoáng gió, tránh ánh nắng trực tiếp gắt.</li>
                <li>• Ủi hơi nước ở nhiệt độ trung bình (dưới 150°C), lộn trái mặt vải tối màu khi ủi.</li>
              </ul>
            </div>

            <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6">
              <h3 className="font-heading text-lg font-semibold text-foreground">
                Cam kết dịch vụ SIMMEN
              </h3>
              <ul className="mt-4 space-y-3 text-sm text-[var(--sm-muted)]">
                <li className="flex items-start gap-2.5">
                  <RefreshCw className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold)]" />
                  <span>Đổi size hoặc đổi mẫu miễn phí trong 30 ngày nếu sản phẩm còn nguyên tem mác.</span>
                </li>
                <li className="flex items-start gap-2.5">
                  <ShieldCheck className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold)]" />
                  <span>Kiểm tra sản phẩm trước khi thanh toán đơn hàng giao tận nơi toàn quốc.</span>
                </li>
              </ul>
            </div>
          </div>
        </TabsContent>

        <TabsContent value="reviews" className="space-y-8">
          <div className="grid gap-8 lg:grid-cols-12">
            {/* Left summary + form */}
            <div className="space-y-6 lg:col-span-5">
              <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6">
                <div className="flex items-end gap-4">
                  <div>
                    <span className="font-heading sm-tabular text-4xl font-bold text-foreground">
                      {ratingStats.averageRating.toFixed(1)}
                    </span>
                    <span className="text-sm text-[var(--sm-muted)]"> / 5.0</span>
                  </div>
                  <div className="pb-1">
                    <StarRow rating={Math.round(ratingStats.averageRating)} sizeClass="size-4" />
                    <p className="mt-1 text-xs text-[var(--sm-muted)]">
                      Dựa trên {totalCount} đánh giá thực tế
                    </p>
                  </div>
                </div>

                <div className="mt-5 space-y-2">
                  {[5, 4, 3, 2, 1].map((star) => {
                    const count =
                      ratingStats.starCounts?.[String(star)] ?? 0;
                    const pct =
                      totalCount > 0 ? Math.round((count / totalCount) * 100) : 0;
                    return (
                      <button
                        key={star}
                        type="button"
                        onClick={() =>
                          handleStarFilter(selectedStar === star ? null : star)
                        }
                        className="flex w-full items-center gap-2.5 text-left text-xs transition-opacity hover:opacity-80"
                      >
                        <span className="sm-tabular w-9 font-medium text-foreground">
                          {star} sao
                        </span>
                        <div className="h-2 flex-1 overflow-hidden rounded-full bg-muted">
                          <div
                            className="h-full rounded-full bg-[var(--sm-gold)] transition-all duration-300"
                            style={{ width: `${pct}%` }}
                          />
                        </div>
                        <span className="sm-tabular w-9 text-right text-[var(--sm-muted)]">
                          {count}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Write review */}
              <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6">
                <h3 className="font-heading flex items-center gap-2 text-lg font-semibold text-foreground">
                  <MessageSquarePlus className="size-4 text-[var(--sm-gold)]" />
                  <span>Gửi đánh giá của bạn</span>
                </h3>

                {auth?.authenticated ? (
                  <form onSubmit={handleReviewSubmit} className="mt-4 space-y-4">
                    <div>
                      <span className="mb-2 block text-xs font-medium text-foreground">
                        Mức độ hài lòng
                      </span>
                      <div className="flex items-center gap-1.5">
                        {[1, 2, 3, 4, 5].map((star) => (
                          <button
                            key={star}
                            type="button"
                            onClick={() => setFormRating(star)}
                            aria-label={`Chọn ${star} sao`}
                            className="rounded-md p-1 transition-transform hover:scale-110"
                          >
                            <Star
                              className={cn(
                                "size-5",
                                star <= formRating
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
                        <label htmlFor="review-comment" className="font-medium">
                          Cảm nhận về chất liệu &amp; phom dáng
                        </label>
                        <span className="sm-tabular text-[var(--sm-muted)]">
                          {formComment.length}/500
                        </span>
                      </div>
                      <Textarea
                        id="review-comment"
                        maxLength={500}
                        rows={4}
                        value={formComment}
                        onChange={(e) => setFormComment(e.target.value)}
                        placeholder="Chia sẻ chiều cao, cân nặng và size bạn đã chọn để giúp khách hàng khác..."
                        className="border-[var(--sm-border)] bg-background text-sm"
                      />
                    </div>

                    <SheenButton
                      type="submit"
                      variant="obsidian"
                      disabled={submitting}
                      className="w-full"
                    >
                      {submitting ? "Đang gửi đánh giá..." : "Gửi đánh giá"}
                    </SheenButton>
                  </form>
                ) : (
                  <div className="mt-3 space-y-3 text-sm text-[var(--sm-muted)]">
                    <p>
                      Đăng nhập tài khoản SIMMEN để gửi nhận xét thực tế cho
                      thiết kế này.
                    </p>
                    <Link
                      href={`/login?next=${encodeURIComponent(`/products/${productId}`)}`}
                      className="inline-flex rounded-full border border-[var(--sm-gold)] px-4 py-2 text-xs font-semibold text-foreground transition-colors hover:bg-[var(--sm-gold-soft)]"
                    >
                      Đăng nhập để đánh giá
                    </Link>
                  </div>
                )}
              </div>
            </div>

            {/* Right list */}
            <div className="space-y-4 lg:col-span-7">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => handleStarFilter(null)}
                    className={cn(
                      "rounded-full border px-3 py-1 text-xs font-medium transition-colors",
                      selectedStar === null
                        ? "border-[var(--sm-gold)] bg-[var(--sm-obsidian)] text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                        : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground hover:border-[var(--sm-gold)]"
                    )}
                  >
                    Tất cả
                  </button>
                  {[5, 4, 3, 2, 1].map((star) => (
                    <button
                      key={star}
                      type="button"
                      onClick={() => handleStarFilter(star)}
                      className={cn(
                        "rounded-full border px-3 py-1 text-xs font-medium transition-colors",
                        selectedStar === star
                          ? "border-[var(--sm-gold)] bg-[var(--sm-obsidian)] text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                          : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground hover:border-[var(--sm-gold)]"
                      )}
                    >
                      {star} sao
                    </button>
                  ))}
                </div>
                {loadingReviews ? (
                  <Loader2 className="size-4 animate-spin text-[var(--sm-gold)]" />
                ) : null}
              </div>

              {reviewsPage.items.length === 0 ? (
                <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center text-sm text-[var(--sm-muted)]">
                  {selectedStar !== null
                    ? `Chưa có đánh giá ${selectedStar} sao cho sản phẩm này.`
                    : "Chưa có đánh giá nào. Hãy là người đầu tiên chia sẻ trải nghiệm về sản phẩm."}
                </div>
              ) : (
                <div className="space-y-3">
                  {reviewsPage.items.map((rev) => (
                    <article
                      key={rev.reviewId}
                      className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex items-center gap-2.5">
                          <span className="flex size-8 items-center justify-center rounded-full bg-[var(--sm-gold-soft)] text-xs font-semibold text-[var(--sm-gold)] uppercase">
                            {(rev.authorName || "K").slice(0, 1)}
                          </span>
                          <div>
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-sm font-semibold text-foreground">
                                {rev.authorName}
                              </span>
                              {rev.verifiedBuyer ? (
                                <span className="inline-flex items-center gap-1 rounded-full border border-[var(--sm-gold)]/40 bg-[var(--sm-gold-soft)] px-2 py-0.5 text-[10px] font-semibold text-[var(--sm-gold)]">
                                  <CheckCircle2 className="size-3" />
                                  <span>Đã mua hàng</span>
                                </span>
                              ) : null}
                            </div>
                            <div className="mt-0.5">
                              <StarRow rating={rev.rating} />
                            </div>
                          </div>
                        </div>
                        <span className="text-xs text-[var(--sm-muted)]">
                          {formatReviewDate(rev.createdAt)}
                        </span>
                      </div>
                      <p className="mt-3 text-sm leading-relaxed text-foreground">
                        {rev.comment}
                      </p>
                    </article>
                  ))}
                </div>
              )}

              {reviewsPage.totalPages > 1 ? (
                <div className="flex items-center justify-end gap-2 pt-2">
                  <button
                    type="button"
                    disabled={!reviewsPage.hasPrevious || loadingReviews}
                    onClick={() =>
                      void loadReviews(selectedStar, reviewsPage.page - 1)
                    }
                    className="rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3.5 py-1.5 text-xs font-medium text-foreground disabled:opacity-40"
                  >
                    Trước
                  </button>
                  <span className="sm-tabular text-xs text-[var(--sm-muted)]">
                    Trang {reviewsPage.page} / {reviewsPage.totalPages}
                  </span>
                  <button
                    type="button"
                    disabled={!reviewsPage.hasNext || loadingReviews}
                    onClick={() =>
                      void loadReviews(selectedStar, reviewsPage.page + 1)
                    }
                    className="rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3.5 py-1.5 text-xs font-medium text-foreground disabled:opacity-40"
                  >
                    Sau
                  </button>
                </div>
              ) : null}
            </div>
          </div>
        </TabsContent>
      </Tabs>
    </section>
  );
}
