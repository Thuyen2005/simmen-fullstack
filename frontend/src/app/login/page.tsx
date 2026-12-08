import { Suspense } from "react";
import type { Metadata } from "next";
import { AuthShell } from "@/components/auth/auth-shell";
import { LoginForm } from "@/components/auth/login-form";

export const metadata: Metadata = {
  title: "Đăng nhập",
  description: "Đăng nhập tài khoản SIMMEN để theo dõi đơn hàng và ưu đãi thành viên.",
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

export default function LoginPage() {
  return (
    <AuthShell
      eyebrow="Thành viên SIMMEN"
      title="Đăng nhập tài khoản"
      subtitle="Giỏ hàng hiện tại của bạn sẽ được giữ nguyên ngay sau khi đăng nhập."
    >
      <Suspense fallback={<FormFallback />}>
        <LoginForm />
      </Suspense>
    </AuthShell>
  );
}
