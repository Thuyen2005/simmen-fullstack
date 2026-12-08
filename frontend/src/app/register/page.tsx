import { Suspense } from "react";
import type { Metadata } from "next";
import { AuthShell } from "@/components/auth/auth-shell";
import { RegisterForm } from "@/components/auth/register-form";

export const metadata: Metadata = {
  title: "Đăng ký thành viên",
  description: "Tạo tài khoản SIMMEN để nhận tích điểm SIMMEN Points và đặt hàng nhanh.",
};

function FormFallback() {
  return (
    <div className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-2">
        <div className="h-11 animate-pulse rounded-xl bg-muted" />
        <div className="h-11 animate-pulse rounded-xl bg-muted" />
      </div>
      <div className="h-11 animate-pulse rounded-xl bg-muted" />
      <div className="h-11 animate-pulse rounded-full bg-muted" />
    </div>
  );
}

export default function RegisterPage() {
  return (
    <AuthShell
      eyebrow="Khách hàng mới"
      title="Đăng ký tài khoản SIMMEN"
      subtitle="Tích điểm ngay từ đơn hàng đầu tiên và lưu sổ địa chỉ giao hàng nhanh."
    >
      <Suspense fallback={<FormFallback />}>
        <RegisterForm />
      </Suspense>
    </AuthShell>
  );
}
