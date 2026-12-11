import type { Metadata } from "next";
import { ErrorView } from "@/components/shared/error-view";

export const metadata: Metadata = {
  title: "403 — Không có quyền truy cập",
  robots: { index: false, follow: false },
};

export default function ForbiddenPage() {
  return (
    <ErrorView
      code="403"
      eyebrow="SIMMEN SECURITY • 403"
      title="Khu vực giới hạn quyền truy cập"
      description="Tài khoản hiện tại không đủ quyền truy cập tài nguyên này. Vui lòng đăng nhập bằng tài khoản quản trị hoặc quay lại Storefront."
      actions={[
        { label: "Đăng nhập tài khoản khác", href: "/login", variant: "primary" },
        { label: "Về trang chủ", href: "/", variant: "outline" },
      ]}
    />
  );
}
