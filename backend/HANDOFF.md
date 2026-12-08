# HANDOFF — SIMMEN_SPRING

## 1. Trạng thái hiện tại
- **Hoàn tất Ca Sáng (3/3 chặng)**: `R6-6.0 [P1]` (`37d2e54`), `R6-3.2 [P0]` (`1caad38`), và `R6-4.1 [P0]` (đã pass test + Browser E2E 8081).
- Kết quả `.\mvnw.cmd test`: **119 / 119 PASS** (`0` FAIL, `0` ERROR, `0` SKIPPED).
- Đã kiểm tra xong toàn bộ 16 ảnh trong `D:\SIMMAN\Lỗi giao diện`: 6 lỗi thật đã sửa gọn, 5 nhóm cảnh báo giả/chủ đích thiết kế đã phân loại rõ.

## 2. File vừa cập nhật cuối chặng (`R6-4.1`)
- `src/main/resources/db/migration/V11__allow_cancelled_payment_status.sql`
- `Order.java`, `PaymentTransaction.java`, `OrderRepository.java`, `PaymentTransactionRepository.java`
- `PaymentGatewayService.java`, `OrderService.java`, `payment.html`, `PaymentGatewayTest.java`

## 3. 3 việc kế tiếp (Round 6)
1. **`R6-1.1 [P1]`**: Dọn file upload mồ côi qua `TransactionSynchronizationManager` khi rollback `@Transactional` trong `ProductService`.
2. **`R6-2.1 [P1]`**: Bổ sung composite & covering index cho `Orders`, `Notifications`, `StatsService` (chú ý đặt tên Flyway `V12` vì `V11` đã dùng cho `R6-4.1`).
3. **`R6-3.3 [P1]`**: Siết `/api/vouchers/**`, fallback mã `LoyaltyService` sang `SecureRandom`/`UUID` & tối ưu `LoginAttemptTracker.evictIfNeeded`.

## 4. Lệnh bàn giao cho phiên kế tiếp
```text
/goal Tiếp tục Round 6 trên D:\SIMMAN\SIMMEN_SPRING từ R6-1.1 [P1], R6-2.1 [P1], R6-3.3 [P1] (lưu ý: V11 đã dùng, migration kế tiếp đặt V12). Tuân thủ 4 Chốt Dừng An Toàn trong AGENTS.md, không đụng cổng 8080 hay D:\SIMMAN\SIMMEN_PREVIEW.
```
