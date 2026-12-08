import { Suspense } from "react";
import type { Metadata } from "next";
import { AuthShell } from "@/components/auth/auth-shell";
import { ResetPasswordForm } from "@/components/auth/reset-password-form";

export const metadata: Metadata = {
  title: "Đặt lại mật khẩu",
  description: "Thiết lập mật khẩu mới an toàn cho tài khoản SIMMEN của bạn.",
};

function FormFallback() {
  return (
    <div className="space-y-4">
      <div className="h-11 animate-pulse rounded-xl bg-muted" />
      <div className="h-11 animate-pulse rounded-xl bg-muted" />
      <div className="h-11 animate-pulse rounded-full bg-muted" />
    </div>
  );
}

export default function ResetPasswordPage() {
  return (
    <AuthShell
      eyebrow="Bảo mật tài khoản"
      title="Thiết lập mật khẩu mới"
      subtitle="Chọn mật khẩu mới có ít nhất 6 ký tự và giữ kín thông tin đăng nhập của bạn."
    >
      <Suspense fallback={<FormFallback />}>
        <ResetPasswordForm />
      </Suspense>
    </AuthShell>
  );
}
