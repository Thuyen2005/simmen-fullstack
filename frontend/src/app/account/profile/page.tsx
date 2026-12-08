import type { Metadata } from "next";
import { ProfileView } from "@/components/account/profile-view";

export const metadata: Metadata = {
  title: "Hồ sơ cá nhân",
  description: "Cập nhật thông tin tài khoản và đổi mật khẩu SIMMEN.",
};

export default function AccountProfilePage() {
  return <ProfileView />;
}
