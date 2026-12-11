"use client";

import dynamic from "next/dynamic";

const AdminDashboardView = dynamic(
  () =>
    import("@/components/admin/admin-dashboard-view").then(
      (mod) => mod.AdminDashboardView
    ),
  {
    ssr: false,
    loading: () => (
      <div className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, idx) => (
            <div
              key={idx}
              className="h-28 animate-pulse rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]"
            />
          ))}
        </div>
        <div className="h-80 animate-pulse rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]" />
      </div>
    ),
  }
);

export function AdminDashboardLoader() {
  return <AdminDashboardView />;
}
