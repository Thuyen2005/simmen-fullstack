import type { Metadata } from "next";
import { AdminCategoriesView } from "@/components/admin/admin-categories-view";

export const metadata: Metadata = {
  title: "Quản lý Danh mục",
};

export default function AdminCategoriesPage() {
  return <AdminCategoriesView />;
}
