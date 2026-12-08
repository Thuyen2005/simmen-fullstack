import type { Metadata } from "next";
import { ShowroomsView } from "@/components/showrooms/showrooms-view";

export const metadata: Metadata = {
  title: "Hệ thống Showroom",
  description:
    "Tìm kiếm boutique SIMMEN gần bạn tại Huế, Hà Nội, TP.HCM và Đà Nẵng — trải nghiệm thử đồ và chỉnh sửa form dáng miễn phí.",
};

export default function ShowroomsPage() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14">
      <header className="mb-10 border-b border-[var(--sm-border)] pb-8">
        <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          SIMMEN BOUTIQUES
        </span>
        <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          Hệ thống Showroom &amp; Atelier
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-[var(--sm-muted)]">
          Trải nghiệm trực tiếp chất liệu, dịch vụ đo cắt chỉnh gấu miễn phí và
          đổi trả 30 ngày tại toàn bộ chi nhánh SIMMEN trên toàn quốc.
        </p>
      </header>

      <ShowroomsView />
    </div>
  );
}
