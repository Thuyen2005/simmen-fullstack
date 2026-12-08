import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Kiểm duyệt Đánh giá" };

export default function AdminReviewsPage() {
  return (
    <RouteShell
      eyebrow="SIMMEN Admin"
      title="Kiểm duyệt Đánh giá Sản phẩm"
      description="Xem, ẩn/hiện hoặc xóa các đánh giá vi phạm quy chuẩn cộng đồng."
      milestoneRef="F5-4 [P1]"
    />
  );
}
