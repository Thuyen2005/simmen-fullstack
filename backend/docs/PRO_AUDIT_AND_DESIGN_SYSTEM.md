# SIMMEN Pro v2.0 — Audit Toàn Diện & Hệ Thống Thiết Kế (Design System)

> Tài liệu chuẩn hóa lỗi UI/UX/Kỹ thuật của bản v1.0 và quy định bộ Design System v2.0 để đưa SIMMEN từ mức đồ án hoàn chỉnh lên chuẩn **thương mại điện tử cao cấp sẵn sàng triển khai thực tế** (tham chiếu trải nghiệm Shopee / Aristino / Routine / Coolmate).

---

## Phần A — Kiểm Toán Chi Tiết 8 Nhược Điểm Lớn Của Bản v1.0

| # | Bộ phận | Vấn đề hiện tại (v1.0) | Giải pháp nâng cấp (v2.0) |
|---|---------|------------------------|---------------------------|
| 1 | **Bảng màu & Typography** | Dùng `text-warning` (`#ffc107` vàng chanh mặc định của Bootstrap) trên nền trắng và lẫn lộn với `--simmen-gold` (`#c5a059`); giá bán dùng `text-danger` (`#dc3545` đỏ gắt) làm giao diện mất chất menswear cao cấp. | Chuẩn hóa 100% token `--sm-*`: Obsidian `#0f1115`, Charcoal `#1c2029`, Champagne Gold `#b8924a`, Gold Soft `#f6efe2`, Ivory `#faf9f6`, chữ giá bán `--sm-price: #111318` sắc nét, crimson tiết chế `#9b2226` chỉ cho badge giảm giá/cảnh báo. |
| 2 | **Global Shell & Tương tác trực tiếp** | Không có **Live Search Autocomplete**; bấm "Thêm giỏ hàng" tải lại cả trang (`/cart`); dùng `window.confirm()` thô của trình duyệt; thiếu **Toast Notification**; thiếu **Mobile Bottom Nav**; topbar trên màn hình nhỏ bị rớt thành 2 dòng dày. | Gắn Live Search `/api/products/suggest` (debounce 220ms), **Slide-over Mini Cart Drawer** (`/api/cart/**`) với thanh tiến độ Freeship 500k, **Toast Luxury**, **Custom Confirm Modal**, 1-line mobile topbar và Mobile Bottom Nav Bar (`< 768px`). |
| 3 | **Trang chủ & Thẻ sản phẩm** | Hero chỉ là 1 khối tĩnh; 6 danh mục đều dùng icon `bi-tag` giống hệt nhau; thẻ sản phẩm không giới hạn 2 dòng tên khiến lưới card cao thấp không đều; thiếu Quick View modal, Wishlist, và điểm đánh giá sao. | **Hero Editorial Carousel 3 slide** lookbook; **Visual Category Bento Grid** dùng ảnh thật của từng dòng trang phục; **Product Card v2** chuẩn 2-line title clamp, hover Quick View, nút Wishlist tim, và nút thêm nhanh AJAX. |
| 4 | **Bộ lọc Catalog (`/products`)** | Chỉ lọc được theo danh mục, từ khóa và 3 kiểu sort cơ bản; chưa lọc được theo **khoảng giá** và **Size** đang còn mặc. | Bổ sung bộ lọc `minPrice`, `maxPrice`, `size` (`M/L/XL/XXL`) tham số hóa bằng JPA + Active Filter Chips xóa từng điều kiện chỉ với 1 click. |
| 5 | **Trang Chi Tiết (`/product-detail/{id}`)** | Thiếu **Bảng quy đổi Size (Size Guide Modal)** cho vóc dáng nam Việt; thiếu tab chất liệu/bảo quản & **Đánh giá khách hàng**; thiếu zoom ảnh theo chuột và thanh **Sticky Buy Bar** khi cuộn. | Thêm Size Guide Modal (`M`–`XXL` theo chiều cao/cân nặng/ngực), zoom theo vị trí chuột, Tabs thông tin + Đánh giá thật từ DB, AJAX "Thêm vào giỏ" mở Drawer và Sticky Buy Bar. |
| 6 | **Logic Ship 500k & Checkout** | Topbar cam kết *"Miễn phí giao hàng cho đơn từ 500.000đ"* nhưng `checkout.html` & `OrderService` lại hardcode `"Miễn phí"` cho cả đơn dưới 500k; chưa có **Voucher**, Checkout Stepper và Order Timeline. | Tính động phí ship: `< 500.000đ` thu `30.000đ`, `>= 500.000đ` miễn phí `0đ`; thêm **Voucher Engine** (`SIMMEN50K`, `VIP10`, `CHAOBAN`), Checkout Stepper 3 bước và **Order Status Timeline** trực quan. |
| 7 | **Trang lỗi thương hiệu** | Gặp 403/404/500 rơi về Whitelabel Error Page mặc định của Spring Boot. | Tạo bộ trang lỗi `templates/error/403.html`, `404.html`, `500.html` đồng bộ header/footer SIMMEN với nút điều hướng an toàn. |
| 8 | **Admin & Sẵn sàng Production** | Dashboard mới có 1 biểu đồ cột/đường; thiếu **Doughnut Chart trạng thái đơn**, xuất **CSV Excel**, quản lý **Mã giảm giá**, `/actuator/health`, nén Gzip, cache static, `application-prod.properties` và `Dockerfile`. | Bổ sung biểu đồ Doughnut 4 trạng thái đơn, xuất CSV có UTF-8 BOM + chống CSV formula injection, CRUD Voucher Admin, Spring Boot Actuator healthcheck, Gzip + prod profile + Docker multi-stage. |

---

## Phần B — SIMMEN Design System v2.0

### 1. Bảng màu chuẩn (`--sm-*` tokens)
```css
:root {
    --sm-obsidian: #0f1115;
    --sm-charcoal: #1c2029;
    --sm-gold: #b8924a;
    --sm-gold-light: #d4b475;
    --sm-gold-soft: #f6efe2;
    --sm-ivory: #faf9f6;
    --sm-surface: #ffffff;
    --sm-border: #e7e3da;
    --sm-muted: #646a73;
    --sm-price: #111318;
    --sm-crimson: #9b2226;
    --sm-ease: cubic-bezier(0.22, 1, 0.36, 1);
}
```
- **Quy tắc nghiêm ngặt**: KHÔNG dùng `text-warning` (`#ffc107`) cho icon/nhãn vàng; dùng `.sm-gold-text` (`var(--sm-gold)`). KHÔNG dùng `text-danger` cho giá bán; dùng `.sm-price` (`var(--sm-price)`).

### 2. Typography & Scale
- **Display / Headings**: `'Playfair Display', Georgia, serif` (trọng lượng `600–800`), áp dụng cho `.simmen-heading`, tiêu đề hero, tiêu đề modal chính, brand wordmark `SIMMEN`.
- **UI Body / Data**: `'Be Vietnam Pro', 'Segoe UI', Roboto, sans-serif` (trọng lượng `400–700`), hiển thị dấu tiếng Việt sắc nét ở nút bấm, badge, bảng Admin và form nhập liệu.
- **Line-clamp chuẩn hóa**: Mọi tiêu đề sản phẩm trong lưới dùng `.sm-line-clamp-2` (`min-height: 2.75rem`) để hàng card thẳng tắp trên mọi độ phân giải.

### 3. Quy chuẩn Component Chính
1. **Header & Search**: Topbar 1 dòng trên mobile (`d-none d-sm-inline` ẩn dòng phụ); Navbar glassmorphic `.scrolled`; ô tìm kiếm `#smLiveSearchInput` mở dropdown gợi ý sản phẩm trực tiếp kèm ảnh + giá.
2. **Mini Cart Drawer (`#smCartDrawer`)**: Bootstrap Offcanvas trượt từ phải, hiển thị thanh tiến độ Freeship `500.000đ`, tăng/giảm/xóa từng dòng qua `/api/cart/**` không reload trang.
3. **Toast & Custom Confirm Modal**: `#smToastContainer` góc phải dưới; `#smConfirmModal` thay thế 100% `window.confirm()` bằng thuộc tính `data-confirm="..."`.
4. **Hero Editorial & Category Bento**: Carousel 3 slide tỉ lệ cân đối, gradient overlay tối sang trọng; 6 thẻ danh mục dùng ảnh thật (`sp01`, `sp05`, `sp09`, `sp13`, `sp17`, `sp21`).
5. **Product Card v2**: Tỉ lệ ảnh `4/5`, góc phải trên có nút Wishlist tim, đáy ảnh hiện thanh Quick View + Thêm nhanh khi hover, thân thẻ có danh mục, tiêu đề 2 dòng, size pills thu gọn, giá bán `--sm-price`.
6. **Checkout Stepper & Order Timeline**: Thanh 3 bước (`Giỏ hàng` → `Giao hàng & COD` → `Hoàn tất`); trang chi tiết đơn có Timeline trạng thái (`0 → 1 → 2` hoặc `3 Đã hủy`).
