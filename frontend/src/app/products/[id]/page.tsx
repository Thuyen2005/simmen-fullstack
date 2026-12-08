import { Suspense } from "react";
import { BrandLoader } from "@/components/shared/brand-loader";
import { RouteShell } from "@/components/shared/section-shell";

async function ProductDetailShell({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  return (
    <RouteShell
      eyebrow={`Sản phẩm #${id}`}
      title={`Chi tiết Thiết kế #${id}`}
      description="Trang chi tiết sản phẩm với thư viện ảnh phóng to, chọn biến thể màu & size theo tồn kho thực, gợi ý size thông minh và đánh giá khách hàng."
      milestoneRef="F2-3 [P0]"
    />
  );
}

export default function ProductDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  return (
    <Suspense fallback={<BrandLoader />}>
      <ProductDetailShell params={params} />
    </Suspense>
  );
}
