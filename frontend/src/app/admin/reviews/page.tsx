import type { Metadata } from "next";
import { AdminReviewsView } from "@/components/admin/admin-reviews-view";

export const metadata: Metadata = { title: "Kiểm duyệt Đánh giá" };

export default function AdminReviewsPage() {
  return <AdminReviewsView />;
}
