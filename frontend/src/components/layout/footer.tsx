import Link from "next/link";
import { MapPin, Phone, Mail } from "lucide-react";

export function Footer() {
  return (
    <footer
      data-no-print="true"
      className="border-t border-white/10 bg-[var(--sm-obsidian)] text-[#e5e2dc]"
    >
      <div className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:py-16">
        <div className="grid gap-10 sm:grid-cols-2 lg:grid-cols-4">
          <div className="space-y-4">
            <Link
              href="/"
              className="font-heading inline-block text-2xl font-semibold tracking-[0.26em] text-[#faf9f6]"
            >
              SIMMEN
            </Link>
            <p className="text-sm leading-relaxed text-[#a8a49c]">
              Thương hiệu thời trang nam tối giản cao cấp — tôn vinh đường cắt
              may chuẩn mực, chất liệu tự nhiên và phong thái lịch lãm dành cho
              quý ông Việt.
            </p>
          </div>

          <div>
            <h3 className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold-light)] uppercase">
              Mua sắm
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm text-[#c5c1b8]">
              <li>
                <Link
                  href="/products"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Tất cả sản phẩm
                </Link>
              </li>
              <li>
                <Link
                  href="/vouchers"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Kho Voucher ưu đãi
                </Link>
              </li>
              <li>
                <Link
                  href="/wishlist"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Sản phẩm yêu thích
                </Link>
              </li>
              <li>
                <Link
                  href="/showrooms"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Hệ thống Showroom
                </Link>
              </li>
            </ul>
          </div>

          <div>
            <h3 className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold-light)] uppercase">
              Chăm sóc khách hàng
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm text-[#c5c1b8]">
              <li>
                <Link
                  href="/track-order"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Tra cứu đơn hàng
                </Link>
              </li>
              <li>
                <Link
                  href="/policies"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Chính sách đổi trả 30 ngày
                </Link>
              </li>
              <li>
                <Link
                  href="/faq"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Câu hỏi thường gặp (FAQ)
                </Link>
              </li>
              <li>
                <Link
                  href="/about"
                  className="transition-colors hover:text-[var(--sm-gold-light)]"
                >
                  Câu chuyện thương hiệu
                </Link>
              </li>
            </ul>
          </div>

          <div>
            <h3 className="text-xs font-semibold tracking-[0.2em] text-[var(--sm-gold-light)] uppercase">
              Boutique & Liên hệ
            </h3>
            <ul className="mt-4 space-y-3 text-sm text-[#c5c1b8]">
              <li className="flex items-start gap-2.5">
                <MapPin className="mt-0.5 size-4 shrink-0 text-[var(--sm-gold-light)]" />
                <span>77 Nguyễn Huệ, TP. Huế &amp; Showroom Hà Nội, TP.HCM</span>
              </li>
              <li className="flex items-center gap-2.5">
                <Phone className="size-4 shrink-0 text-[var(--sm-gold-light)]" />
                <span className="sm-tabular">1900 6868 (08:30 – 21:30)</span>
              </li>
              <li className="flex items-center gap-2.5">
                <Mail className="size-4 shrink-0 text-[var(--sm-gold-light)]" />
                <span>concierge@simmen.vn</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-12 flex flex-col items-center justify-between gap-4 border-t border-white/10 pt-6 text-xs text-[#8f8b83] sm:flex-row">
          <p>© 2026 SIMMEN Menswear. Bảo lưu mọi quyền.</p>
          <p>Thanh toán an toàn qua COD · VietQR · VNPay</p>
        </div>
      </div>
    </footer>
  );
}
