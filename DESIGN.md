# DESIGN.md — SIMMEN Quiet Luxury Menswear Design System

> Tài liệu chuẩn hóa gu thẩm mỹ, hệ token, component cao cấp và quy chuẩn chuyển động cho toàn bộ frontend `D:\SIMMAN\simmen-fullstack\frontend`. Mọi giao diện được xây dựng bởi AI Agent bắt buộc tuân thủ tài liệu này để đảm bảo đẳng cấp sản phẩm triển khai thực tế, không làm giao diện demo đại trà.

---

## 1. Tuyên Ngôn Thẩm Mỹ & Định Vị Thương Hiệu
- **Aesthetic**: **Quiet Luxury Menswear Việt** (tham chiếu tinh thần Aristino / Massimo Dutti / COS / Routine).
- **Nguyên tắc cốt lõi**:
  - Tôn vinh **ảnh trang phục thật**, đường cắt may, và khoảng trắng editorial rộng rãi (`breathing room`).
  - Sang trọng nhờ **tiết chế**: nền sáng ngà/trắng tinh khiết ở Light mode, đen than sâu ở Dark mode, điểm xuyết Champagne Gold đúng chỗ — tuyệt đối không phô trương màu sắc.
  - Mọi tương tác phải cho cảm giác **cơ khí mượt mà** (Spring/Ease chuẩn), tức thì (Optimistic UI), có chiều sâu (micro-interactions) nhưng không gây rối mắt.

---

## 2. Hệ Màu Chuẩn (`--sm-*` Tokens, Light & Dark WCAG AA)

| Token | Light Mode | Dark Mode | Vai trò sử dụng |
|---|---|---|---|
| `--sm-ivory` / `--sm-bg` | `#faf9f6` | `#0b0d11` | Nền trang tổng thể (editorial warm ivory / deep obsidian) |
| `--sm-surface` | `#ffffff` | `#14171f` | Card, Drawer, Dialog, Popover |
| `--sm-charcoal` | `#1c2029` | `#f3f1ec` | Chữ chính (đảm bảo tương phản ≥ 4.5:1) |
| `--sm-obsidian` | `#0f1115` | `#090b0f` | Header tối / Footer / Button primary |
| `--sm-muted` | `#646a73` | `#9ca3af` | Nhãn phụ, mô tả ngắn, metadata |
| `--sm-border` | `#e7e3da` | `rgba(255,255,255,0.10)` | Đường viền tinh tế 1px |
| `--sm-gold` | `#b8924a` | `#d4b475` | Điểm nhấn thương hiệu, active border, star rating, link hover |
| `--sm-gold-light` | `#d4b475` | `#e3c992` | Hover gold / sheen highlight |
| `--sm-gold-soft` | `#f6efe2` | `rgba(184,146,74,0.14)` | Nền badge hạng thành viên, thông báo Freeship |
| `--sm-price` | `#111318` | `#f8f7f3` | Giá bán chính (`tabular-nums`, sắc nét) |
| `--sm-crimson` | `#9b2226` | `#d94f4f` | **Chỉ dùng** cho badge giảm giá / hết hàng / cảnh báo hủy đơn |

---

## 3. Typography & Nhịp Khoảng Trắng
- **Display / Heading (`font-heading`)**: `'Playfair Display', Georgia, serif` (weight `600–700`, `tracking-tight`). Dùng cho Brand Wordmark `SIMMEN`, tiêu đề Hero, tiêu đề Section editorial, tiêu đề Modal chính.
- **UI / Body / Data (`font-sans`)**: `'Be Vietnam Pro', sans-serif` (weight `400–700`). Dùng cho navigation, form, button, bảng Admin, badge, và giá tiền VND (`tabular-nums`).
- **Quy chuẩn chuẩn hóa**:
  - Tên sản phẩm trên lưới card dùng `line-clamp-2` + `min-h-[2.75rem]` để mọi card thẳng hàng tuyệt đối.
  - Giá bán dùng `font-semibold tabular-nums tracking-tight text-[var(--sm-price)]`; giá gốc gạch ngang dùng `line-through text-[var(--sm-muted)]`.
  - Section spacing rộng thoáng: desktop `py-16 lg:py-24`, mobile `py-10`.

---

## 4. Thư Viện & Pattern Chọn Lọc (High-Craft, Zero Bloat)

Học hỏi tinh hoa từ hệ sinh thái thiết kế hiện đại (`shadcn/ui`, `21st.dev`, `Aceternity UI`, `Magic UI`, `Motion Primitives`, `React Bits`, `mapcn`, `unDraw`), **áp dụng đúng chỗ — không nhồi nhét**:

| Nhóm | Thành phần áp dụng vào SIMMEN | Lưu ý triển khai |
|---|---|---|
| **Core UI** | `shadcn/ui` (`@base-ui/react`) + `lucide-react` | Giữ nét icon mảnh `strokeWidth={1.6}`, đồng nhất kích thước; chuẩn hóa Confirm Dialog thay thế `window.confirm()`. |
| **Motion** | `motion` (`motion/react`) + `lenis` | Tạo bộ `src/components/motion/` tái sử dụng: `Reveal`, `StaggerGrid`, `SheenButton`, `NumberTicker`, `PageTransition`. Bắt buộc `layoutId` cho tab/filter/size pill active; tôn trọng `prefers-reduced-motion`. |
| **Product Card** | Ảnh `aspect-[4/5]`, hover zoom `scale-[1.03]` / đổi ảnh phụ | Thanh **Quick Add Size** (`M / L / XL / XXL`) + **Quick View** hiện ở đáy ảnh khi hover (và dễ bấm trên mobile); nút Wishlist tim có spring pop. |
| **Editorial Sections** | Hero Split-Line Reveal, Category **Bento Grid**, **Editorial Marquee** | Marquee chạy mượt giới thiệu chất liệu (Vải Cotton Supima, Linen Ý, Len Merino) & cam kết (Freeship 500k, Đổi trả 30 ngày). |
| **Search & Cart** | Command Palette `⌘K` (`cmdk`) + **Mini Cart Drawer** (`Sheet`) | `⌘K` có từ khóa gợi ý nhanh, lịch sử tìm kiếm gần đây, gợi ý kèm ảnh & giá; Mini Cart có thanh tiến độ Freeship `500.000đ` với `NumberTicker`. |
| **Bản đồ Showroom** | **`mapcn`** (MapLibre + `shadcn/ui`) tại `/showrooms` | Bản đồ tương tác hiển thị chi nhánh boutique SIMMEN, đồng bộ Light/Dark style, click pin xem giờ mở cửa & chỉ đường. |
| **Empty & Error** | SVG tối giản đổi màu theo token `--sm-gold` / `currentColor` | Phong cách editorial line-art (tinh thần `unDraw`) cho giỏ hàng trống, không tìm thấy sản phẩm, 403/404/500 — luôn có nút CTA rõ ràng. |
| **Charts & Print** | `Recharts v3` (Admin) + `@media print` (Hóa đơn) | Bảng màu biểu đồ dùng `--sm-gold`, `--sm-charcoal`, `--sm-muted`; hóa đơn in sạch không dính header/sidebar. |

---

## 5. Quy Tắc Chống Làm Loãng & Chống Giao Diện "AI Đại Trà" (Anti-Patterns)
- **CẤM màu SaaS neon**: Không dùng gradient tím/xanh/hồng phát sáng, glow sặc sỡ kiểu dashboard crypto/AI startup.
- **CẤM màu Bootstrap lệch gu**: Không dùng vàng chanh `#ffc107`, xanh dương gắt `#0d6efd`, hay đỏ tươi `#dc3545` cho giá bán.
- **CẤM cài thư viện dư thừa / trùng lặp**: Không cài thêm `animejs` hay `framer-motion` khi đã có `motion`; không nhúng cảnh 3D `Spline` nặng nề kéo tụt LCP trên trang bán quần áo; không dùng icon 3D màu mè (`3dicons`).
- **CẤM link chết & ảnh vỡ**: Không để `href="#"` hay đường dẫn dẫn ra 404; mọi `<img>` / `<Image>` phải có `alt` chuẩn, tỉ lệ khung cố định chống CLS và fallback khi lỗi.
- **CẤM vỡ layout & thiếu trạng thái**: Mọi thao tác bất đồng bộ đều phải có **Skeleton / Loading state** (không giật khung), **Error boundary + nút Thử lại**, và tương thích mượt trên **Mobile `390×844`** lẫn **Desktop `1440×900`**.
