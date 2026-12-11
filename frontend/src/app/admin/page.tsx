import type { Metadata } from "next";
import { AdminDashboardLoader } from "@/components/admin/admin-dashboard-loader";

export const metadata: Metadata = {
  title: "Dashboard Tổng quan",
};

export default function AdminDashboardPage() {
  return <AdminDashboardLoader />;
}
