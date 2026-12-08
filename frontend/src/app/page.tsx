import { RouteShell } from "@/components/shared/section-shell";
import { EditorialMarquee } from "@/components/motion/editorial-marquee";

export default function HomePage() {
  return (
    <>
      <RouteShell
        eyebrow="SIMMEN Luxury Design System"
        title="Phong Cách Quý Ông — Chuẩn Mực Tối Giản"
        description="Hệ thống giao diện SIMMEN Quiet Luxury đang sẵn sàng kết nối cùng nền tảng API v1. Các trang bộ sưu tập, tìm kiếm ⌘K và chuyển đổi sáng/tối đã được kích hoạt."
        milestoneRef="F1-4 (Global Shell) → Kế tiếp F2-1 (Trang chủ Editorial)"
        primaryHref="/products"
        primaryLabel="Xem danh mục sản phẩm"
      />
      <EditorialMarquee />
    </>
  );
}
