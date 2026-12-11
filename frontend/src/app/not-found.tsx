import type { Metadata } from "next";
import { ErrorView } from "@/components/shared/error-view";

export const metadata: Metadata = {
  title: "404 — Không tìm thấy trang",
  robots: { index: false, follow: false },
};

export default function NotFoundPage() {
  return (
    <ErrorView
      code="404"
      eyebrow="SIMMEN ARCHIVE • 404"
      title="Không tìm thấy trang bạn yêu cầu"
      description="Đường dẫn này có thể đã thay đổi hoặc thiết kế bạn đang tìm hiện không còn kinh doanh tại SIMMEN."
      actions={[
        { label: "Về trang chủ", href: "/", variant: "primary" },
        { label: "Khám phá bộ sưu tập", href: "/products", variant: "outline" },
        { label: "Tra cứu đơn hàng", href: "/track-order", variant: "outline" },
      ]}
    />
  );
}
