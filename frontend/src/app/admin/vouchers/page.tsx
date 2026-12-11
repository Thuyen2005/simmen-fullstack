import type { Metadata } from "next";
import { AdminVouchersView } from "@/components/admin/admin-vouchers-view";

export const metadata: Metadata = { title: "Quản lý Mã giảm giá" };

export default function AdminVouchersPage() {
  return <AdminVouchersView />;
}
