import type { Metadata } from "next";
import { AuthShell } from "@/components/auth/auth-shell";
import { ForgotPasswordForm } from "@/components/auth/forgot-password-form";

export const metadata: Metadata = {
  title: "Quên mật khẩu",
  description: "Khôi phục quyền truy cập tài khoản SIMMEN qua Email đã đăng ký.",
};

export default function ForgotPasswordPage() {
  return (
    <AuthShell
      eyebrow="Khôi phục tài khoản"
      title="Quên mật khẩu?"
      subtitle="Nhập địa chỉ email đã đăng ký tài khoản SIMMEN để nhận liên kết đặt lại mật khẩu mới."
    >
      <ForgotPasswordForm />
    </AuthShell>
  );
}
