package vn.simmen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.AopTestUtils;

import vn.simmen.dto.ProductForm;
import vn.simmen.entity.User;
import vn.simmen.entity.Voucher;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.LoginAttemptTracker;
import vn.simmen.service.LoyaltyService;
import vn.simmen.service.ProductService;

@SpringBootTest
class F15HardeningTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private LoyaltyService loyaltyService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void rollbackOnProductSaveShouldCleanupOrphanUploadedFile() throws Exception {
        Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
        long beforeCount;
        try (var stream = Files.list(uploadDir)) {
            beforeCount = stream.filter(Files::isRegularFile).count();
        }

        byte[] pngHeader = new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
        MockMultipartFile validPng = new MockMultipartFile(
                "imageFile", "rollback-test.png", "image/png", pngHeader);

        ProductForm badForm = new ProductForm();
        badForm.setCategoryId(1);
        badForm.setProductName("RollbackTest-" + "X".repeat(200));
        badForm.setPrice(399_000L);
        badForm.setStock(5);
        badForm.setSizeList("M,L");
        badForm.setActive(true);

        assertThrows(Exception.class, () -> productService.saveProductFromAdmin(badForm, validPng));

        long afterCount;
        try (var stream = Files.list(uploadDir)) {
            afterCount = stream.filter(Files::isRegularFile).count();
        }
        assertEquals(beforeCount, afterCount, "Uploaded orphan file must be deleted on transaction rollback");
    }

    @Test
    void flywayV12PerformanceAndCoveringIndexesShouldExist() {
        List<String> expectedIndexes = List.of(
                "IX_Orders_UserStatusDate",
                "IX_Orders_StatusDateAmount",
                "IX_OrderDetails_ProductCovering",
                "IX_Notifications_UserUnreadCovering");

        Integer foundCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(DISTINCT name)
                FROM sys.indexes
                WHERE name IN (?, ?, ?, ?)
                """,
                Integer.class,
                expectedIndexes.get(0),
                expectedIndexes.get(1),
                expectedIndexes.get(2),
                expectedIndexes.get(3));

        assertEquals(4, foundCount);
    }

    @Test
    void loginAttemptTrackerShouldEvictBoundedEntriesSafely() {
        LoginAttemptTracker tracker = new LoginAttemptTracker(10);
        for (int i = 0; i < 30; i++) {
            int count = tracker.recordFailure("user_" + i, "10.0.0." + i);
            assertEquals(1, count);
        }
        assertEquals(1, tracker.getFailureCount("user_29", "10.0.0.29"));
        assertEquals(2, tracker.recordFailure("user_29", "10.0.0.29"));
        tracker.clearFailures("user_29", "10.0.0.29");
        assertEquals(0, tracker.getFailureCount("user_29", "10.0.0.29"));
    }

    @Test
    void loyaltyServiceShouldGenerateUniqueVoucherCodesAndRedeemCleanly() throws Exception {
        LoyaltyService rawService = AopTestUtils.getTargetObject(loyaltyService);
        Method genMethod = LoyaltyService.class.getDeclaredMethod("generateUniqueVoucherCode");
        genMethod.setAccessible(true);
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 25; i++) {
            String code = (String) genMethod.invoke(rawService);
            assertNotNull(code);
            assertTrue(code.startsWith("SMPT-"));
            assertTrue(codes.add(code), "Generated voucher code should be unique");
        }

        String testUsername = "f15_loyalty_u";
        String redeemedCode = null;
        jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUsername);
        try {
            User u = new User();
            u.setUsername(testUsername);
            u.setPassword("$2a$10$dummyhashdummyhashdummyhashdummyhashdummyhashdu");
            u.setFullName("F15 Loyalty Tester");
            u.setEmail("f15_loyalty_u@simmen.vn");
            u.setRole(0);
            u.setActive(true);
            u.setLoyaltyPoints(600);
            u.setCreatedAt(LocalDateTime.now());
            User savedUser = userRepository.save(u);

            Voucher redeemed = loyaltyService.redeemPointsForVoucher(savedUser.getUserId());
            redeemedCode = redeemed.getCode();
            assertNotNull(redeemedCode);
            assertTrue(redeemedCode.startsWith("SMPT-"));

            User reloaded = userRepository.findById(savedUser.getUserId()).orElseThrow();
            assertEquals(100, reloaded.getLoyaltyPoints());
        } finally {
            if (redeemedCode != null) {
                jdbcTemplate.update("DELETE FROM Vouchers WHERE code = ?", redeemedCode);
            }
            jdbcTemplate.update("DELETE FROM Users WHERE username = ?", testUsername);
        }
    }
}
