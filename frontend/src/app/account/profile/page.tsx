import type { Metadata } from "next";
import { RouteShell } from "@/components/shared/section-shell";

export const metadata: Metadata = { title: "Hồ sơ cá nhân" };

export default function AccountProfilePage() {
  return (
    <RouteShell
      eyebrow="Tài khoản SIMMEN"
      title="Hồ sơ cá nhân & Đổi mật khẩu"
      description="Cập nhật thông tin liên hệ và bảo mật tài khoản của bạn."
      milestoneRef="F4-2 [P1]"
    />
  );
}
