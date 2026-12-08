import { Suspense } from "react";
import type { Metadata } from "next";
import { BrandLoader } from "@/components/shared/brand-loader";
import { VoucherCenterView } from "@/components/vouchers/voucher-center-view";
import { serverApiGet } from "@/lib/server-api";
import type { PublicVoucherDto } from "@/types/api";

export const metadata: Metadata = {
  title: "Kho Ưu Đãi & Voucher",
  description:
    "Sưu tầm mã giảm giá SIMMEN và đặc quyền miễn phí vận chuyển toàn quốc dành cho khách hàng thành viên.",
};

async function VoucherCenterContent() {
  const res = await serverApiGet<PublicVoucherDto[]>("/api/v1/vouchers");
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14">
      <header className="mb-10 border-b border-[var(--sm-border)] pb-8">
        <span className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
          SIMMEN PRIVILEGES
        </span>
        <h1 className="font-heading mt-2 text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
          Kho Voucher &amp; Đặc quyền Thành viên
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-[var(--sm-muted)]">
          Sao chép nhanh mã ưu đãi bên dưới và áp dụng trực tiếp tại bước thanh
          toán — kết hợp tự động cùng chính sách Freeship đơn từ 500.000₫.
        </p>
      </header>

      <VoucherCenterView vouchers={res.data ?? []} error={res.error} />
    </div>
  );
}

export default function VouchersPage() {
  return (
    <Suspense fallback={<BrandLoader label="Đang tải kho ưu đãi..." />}>
      <VoucherCenterContent />
    </Suspense>
  );
}
