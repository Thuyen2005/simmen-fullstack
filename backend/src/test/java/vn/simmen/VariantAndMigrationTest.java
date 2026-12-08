package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;

import vn.simmen.dto.CheckoutRequest;
import vn.simmen.dto.ProductForm;
import vn.simmen.entity.Order;
import vn.simmen.entity.Product;
import vn.simmen.entity.ProductImage;
import vn.simmen.entity.ProductVariant;
import vn.simmen.entity.User;
import vn.simmen.model.CartItem;
import vn.simmen.model.ShoppingCart;
import vn.simmen.repository.ProductImageRepository;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.ProductVariantRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.service.CartService;
import vn.simmen.service.InventoryService;
import vn.simmen.service.InventoryService.StockRestoreItem;
import vn.simmen.service.OrderService;
import vn.simmen.service.OrderService.OutOfStockException;
import vn.simmen.service.PasswordResetService;
import vn.simmen.service.ProductService;

@SpringBootTest
class VariantAndMigrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository variantRepository;

    @Autowired
    private ProductImageRepository imageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private CartService cartService;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private PasswordResetService passwordResetService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void flywayShouldPopulateVariantsAndGalleryAndRenderProductDetail() throws Exception {
        Integer flywayV2Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '2' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV2Success);

        Integer flywayV8Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '8' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV8Success);

        Integer v8IdxCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys.indexes WHERE object_id = OBJECT_ID('dbo.Products') AND name IN ('IX_Products_ActiveCategoryPrice', 'IX_Products_ActivePrice')",
                Integer.class);
        assertEquals(2, v8IdxCount);

        Integer v8CheckCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID('dbo.Vouchers') AND name IN ('CK_Vouchers_UsedWithinLimit', 'CK_Vouchers_PercentMax100')",
                Integer.class);
        assertEquals(2, v8CheckCount);
        assertTrue(variantRepository.count() >= 90);
        assertTrue(imageRepository.count() >= 40);

        mockMvc.perform(get("/product-detail/1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("variants", "galleryImages", "selectedVariant"))
                .andExpect(content().string(containsString("smDetailMainImage")))
                .andExpect(content().string(containsString("data-gallery-thumb")))
                .andExpect(content().string(containsString("data-variant-radio")));
    }

    @Test
    void skuStockShouldDeductPerVariantRejectSingleSkuOversellAndRestoreOnCancel() {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        Product p1 = productRepository.findById(1).orElseThrow();
        ProductVariant varM = variantRepository
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "M")
                .orElseThrow();
        int mStockBefore = varM.getStock();
        int totalStockBefore = p1.getStock();

        // Single SKU oversell (> mStockBefore, even though total product stock across sizes is larger)
        ShoppingCart oversellCart = new ShoppingCart();
        oversellCart.getItems().add(new CartItem(
                1, varM.getVariantId(), varM.getSku(), p1.getProductName(), p1.getImage(),
                "M", varM.getColorName(), "1_M", varM.getEffectivePrice(), mStockBefore + 1, mStockBefore));

        CheckoutRequest req = new CheckoutRequest();
        req.setReceiverName("SKU Stock Guard");
        req.setReceiverPhone("0901234567");
        req.setShippingAddress("TP. Huế");

        assertThrows(OutOfStockException.class, () -> orderService.placeOrder(thuyen.getUserId(), oversellCart, req));
        assertEquals(mStockBefore, variantRepository.findById(varM.getVariantId()).orElseThrow().getStock());

        Integer createdOrderId = null;
        try {
            ShoppingCart validCart = new ShoppingCart();
            validCart.getItems().add(new CartItem(
                    1, varM.getVariantId(), varM.getSku(), p1.getProductName(), p1.getImage(),
                    "M", varM.getColorName(), "1_M", varM.getEffectivePrice(), 2, mStockBefore));
            Order order = orderService.placeOrder(thuyen.getUserId(), validCart, req);
            createdOrderId = order.getOrderId();

            assertEquals(mStockBefore - 2, variantRepository.findById(varM.getVariantId()).orElseThrow().getStock());
            assertEquals(totalStockBefore - 2, productRepository.findById(1).orElseThrow().getStock());

            orderService.cancelOrderByCustomer(createdOrderId, thuyen.getUserId());
            assertEquals(mStockBefore, variantRepository.findById(varM.getVariantId()).orElseThrow().getStock());
            assertEquals(totalStockBefore, productRepository.findById(1).orElseThrow().getStock());
        } finally {
            if (createdOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", createdOrderId);
            }
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE variantId = ?", mStockBefore, varM.getVariantId());
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", totalStockBefore);
        }
    }

    @Test
    void adminVariantCrudShouldAddSyncStockAndDelete() throws Exception {
        MockHttpSession adminSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(adminSession).with(csrf())
                .param("username", "admin")
                .param("password", "123"))
                .andExpect(status().is3xxRedirection());

        int stockBefore = productRepository.findById(1).orElseThrow().getStock();
        Integer createdVariantId = null;
        try {
            mockMvc.perform(post("/admin/products/1/variants/save").session(adminSession).with(csrf())
                    .param("sku", "SM-001-TEST-CAM")
                    .param("size", "XL")
                    .param("colorName", "Cam Cháy")
                    .param("colorHex", "#D23800")
                    .param("stock", "5"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?msg=variant_saved#variants-section"));

            createdVariantId = jdbcTemplate.queryForObject(
                    "SELECT variantId FROM dbo.ProductVariants WHERE sku = 'SM-001-TEST-CAM'", Integer.class);
            assertNotNull(createdVariantId);
            assertEquals(stockBefore + 5, productRepository.findById(1).orElseThrow().getStock());

            mockMvc.perform(post("/admin/products/1/variants/" + createdVariantId + "/delete")
                    .session(adminSession).with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/products/1/edit?msg=variant_deleted#variants-section"));
            createdVariantId = null;
            assertEquals(stockBefore, productRepository.findById(1).orElseThrow().getStock());
        } finally {
            if (createdVariantId != null) {
                jdbcTemplate.update("DELETE FROM dbo.ProductVariants WHERE variantId = ?", createdVariantId);
            }
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", stockBefore);
        }
    }

    @Test
    void inventoryServiceShouldGuardEdgeCasesAndRestoreVariantsConsistently() {
        ProductVariant varM = variantRepository
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "M")
                .orElseThrow();
        ProductVariant varL = variantRepository
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "L")
                .orElseThrow();
        int mBefore = varM.getStock();
        int lBefore = varL.getStock();
        int productStockBefore = productRepository.findById(1).orElseThrow().getStock();

        try {
            assertEquals(false, inventoryService.deductVariantStock(1, varM.getVariantId(), 0));
            assertEquals(false, inventoryService.deductVariantStock(1, varM.getVariantId(), mBefore + 100));
            assertEquals(false, inventoryService.deductProductStock(1, 0));

            assertTrue(inventoryService.deductVariantStock(1, varM.getVariantId(), 1));
            assertTrue(inventoryService.deductVariantStock(1, varL.getVariantId(), 1));
            assertEquals(productStockBefore - 2, productRepository.findById(1).orElseThrow().getStock());

            inventoryService.restoreStockForItems(java.util.List.of(
                    new StockRestoreItem(1, varM.getVariantId(), 1),
                    new StockRestoreItem(1, varL.getVariantId(), 1)));
            assertEquals(mBefore, variantRepository.findById(varM.getVariantId()).orElseThrow().getStock());
            assertEquals(lBefore, variantRepository.findById(varL.getVariantId()).orElseThrow().getStock());
            assertEquals(productStockBefore, productRepository.findById(1).orElseThrow().getStock());

            inventoryService.syncProductSummaryFromVariants(1);
            Product refreshed = productRepository.findById(1).orElseThrow();
            assertEquals(productStockBefore, refreshed.getStock());
            assertTrue(refreshed.getSizeList().contains("M"));
        } finally {
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE variantId = ?", mBefore, varM.getVariantId());
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE variantId = ?", lBefore, varL.getVariantId());
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", productStockBefore);
        }
    }

    @Test
    void flywayV6ShouldCreatePerformanceIndexes() {
        Integer flywayV6Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '6' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV6Success);

        Integer indexCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM sys.indexes
                WHERE name IN (
                    'IX_Products_ActiveCreated',
                    'IX_Products_Stock',
                    'IX_ProductReviews_ProductCreated',
                    'IX_OrderDetails_OrderId',
                    'IX_OrderDetails_ProductId',
                    'IX_OrderDetails_VariantId',
                    'IX_Vouchers_ActiveExpires'
                )
                """,
                Integer.class);
        assertEquals(7, indexCount);
    }

    @Test
    void variantUpdateShouldRejectDuplicateSkuOrphanGalleryShouldDeleteAndMultiColorSameSizeShouldResolveInStock() throws Exception {
        ProductVariant existingM = variantRepository
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "M")
                .orElseThrow();
        ProductVariant existingL = variantRepository
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "L")
                .orElseThrow();

        // 1. Reject duplicate SKU on existing variant update (instead of SQL 500)
        assertThrows(IllegalArgumentException.class, () ->
                productService.saveVariantFromAdmin(
                        1,
                        existingL.getVariantId(),
                        existingM.getSku(),
                        existingL.getSize(),
                        existingL.getColorName(),
                        existingL.getColorHex(),
                        existingL.getStock(),
                        existingL.getPriceOverride()));

        // 2. Delete gallery image removes unreferenced managed upload file from disk
        byte[] minimalPng = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, (byte) 0xC4, (byte) 0x89
        };
        MockMultipartFile galleryFile = new MockMultipartFile("imageFile", "orphan-check.png", "image/png", minimalPng);
        productService.addGalleryImage(1, galleryFile, "Orphan Test Image", false);
        var imgs = imageRepository.findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(1);
        var addedImg = imgs.stream()
                .filter(img -> "Orphan Test Image".equals(img.getAltText()))
                .findFirst()
                .orElseThrow();
        String uploadedUrl = addedImg.getImageUrl();
        assertTrue(Files.exists(Paths.get(uploadedUrl)));
        productService.deleteGalleryImage(1, addedImg.getImageId());
        assertTrue(Files.notExists(Paths.get(uploadedUrl)));

        // 3. Multi-color same-size fallback prefers active variant with stock > 0 & syncs SKU/colorName
        int oldMStock = existingM.getStock();
        int totalStockBefore = productRepository.findById(1).orElseThrow().getStock();
        Integer secondColorId = null;
        try {
            productService.saveVariantFromAdmin(1, null, "SM-001-M-ALT", "M", "Rêu", "#2E5A44", 3, null);
            secondColorId = variantRepository.findByProduct_ProductIdOrderByVariantIdAsc(1).stream()
                    .filter(v -> "SM-001-M-ALT".equals(v.getSku()))
                    .findFirst().orElseThrow().getVariantId();
            // Zero out first M variant so second M variant must be chosen when variantId is unspecified
            productService.updateVariantStock(1, existingM.getVariantId(), 0, existingM.getPriceOverride(), true);

            MockHttpSession session = new MockHttpSession();
            CartService.CartResult res = cartService.addItem(session, 1, null, "M", 2);
            assertEquals(CartService.CartResult.ADDED, res);
            ShoppingCart cart = cartService.syncCartWithDatabase(session);
            assertEquals(1, cart.getItems().size());
            assertEquals(secondColorId, cart.getItems().get(0).getVariantId());
            assertEquals("SM-001-M-ALT", cart.getItems().get(0).getSku());
            assertEquals("Rêu", cart.getItems().get(0).getColorName());
        } finally {
            if (secondColorId != null) {
                jdbcTemplate.update("DELETE FROM dbo.ProductVariants WHERE variantId = ?", secondColorId);
            }
            jdbcTemplate.update("UPDATE dbo.ProductVariants SET stock = ? WHERE variantId = ?", oldMStock, existingM.getVariantId());
            jdbcTemplate.update("UPDATE dbo.Products SET stock = ? WHERE productId = 1", totalStockBefore);
        }
    }

    @Test
    void flywayV7AndStatsGroupedQueryAndAdminModelSkipShouldWorkCleanly() throws Exception {
        Integer flywayV7Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '7' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV7Success);

        Integer v7IndexCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM sys.indexes
                WHERE name IN (
                    'IX_Orders_StatusDateId',
                    'IX_ProductVariants_ProductActive',
                    'IX_ProductImages_ProductPrimarySort',
                    'IX_Users_RoleActive'
                )
                """,
                Integer.class);
        assertEquals(4, v7IndexCount);

        MockHttpSession adminSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(adminSession).with(csrf())
                        .param("username", "admin")
                        .param("password", "123"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("stats"))
                .andExpect(model().attribute("unreadNotificationCount", 0L));
    }

    @Test
    void variantGetEffectivePriceShouldFailFastOnUninitializedProxyAndUseFallbackProduct() {
        Product p1 = productRepository.findById(1).orElseThrow();
        ProductVariant uninitializedVariant = variantRepository
                .findFirstByProduct_ProductIdAndSizeIgnoreCaseAndActiveTrueOrderByVariantIdAsc(1, "M")
                .orElseThrow();
        ProductVariant lazyOnly = variantRepository.findById(uninitializedVariant.getVariantId()).orElseThrow();

        assertThrows(IllegalStateException.class, lazyOnly::getEffectivePrice);
        assertEquals(p1.getPrice(), lazyOnly.getEffectivePrice(p1));

        lazyOnly.setPriceOverride(459_000L);
        assertEquals(459_000L, lazyOnly.getEffectivePrice());
        assertEquals(459_000L, lazyOnly.getEffectivePrice(p1));
    }

    @Test
    void flywayV9IndexesTokenPurgeAndNullPatternSearchShouldWork() {
        Integer flywayV9Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '9' AND success = 1",
                Integer.class);
        assertEquals(1, flywayV9Success);

        Integer v9IndexCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM sys.indexes
                WHERE name IN (
                    'IX_Wishlists_UserCreated',
                    'IX_Orders_OrderDateId',
                    'IX_PasswordResetTokens_ExpiresAt'
                )
                """,
                Integer.class);
        assertEquals(3, v9IndexCount);

        // Verify NULL keyword/size short-circuit searches work on both storefront & admin
        assertTrue(productService.searchProducts(null, null, null, null, null, "newest", 1, 8).getTotalElements() >= 24);
        assertTrue(productService.searchProducts(1, "Polo", null, null, "M", "price_asc", 1, 8).getTotalElements() >= 1);
        assertTrue(productService.searchProductsForAdmin(null, null, false, 1, 10).getTotalElements() >= 24);

        // Verify scheduled purge deletes expired & old used tokens without removing valid active tokens
        Integer thuyenId = userRepository.findByUsername("thuyen").orElseThrow().getUserId();
        String expHash = PasswordResetService.sha256Hex("r4-expired-token");
        String oldUsedHash = PasswordResetService.sha256Hex("r4-old-used-token");
        String activeHash = PasswordResetService.sha256Hex("r4-active-token");
        LocalDateTime now = LocalDateTime.now();
        try {
            jdbcTemplate.update(
                    "INSERT INTO dbo.PasswordResetTokens (userId, tokenHash, expiresAt, usedAt) VALUES (?, ?, ?, NULL)",
                    thuyenId, expHash, now.minusMinutes(30));
            jdbcTemplate.update(
                    "INSERT INTO dbo.PasswordResetTokens (userId, tokenHash, expiresAt, usedAt) VALUES (?, ?, ?, ?)",
                    thuyenId, oldUsedHash, now.plusMinutes(10), now.minusDays(2));
            jdbcTemplate.update(
                    "INSERT INTO dbo.PasswordResetTokens (userId, tokenHash, expiresAt, usedAt) VALUES (?, ?, ?, NULL)",
                    thuyenId, activeHash, now.plusMinutes(15));

            int purged = passwordResetService.purgeExpiredTokens(now);
            assertTrue(purged >= 2);
            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dbo.PasswordResetTokens WHERE tokenHash = ?", Integer.class, expHash));
            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dbo.PasswordResetTokens WHERE tokenHash = ?", Integer.class, oldUsedHash));
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM dbo.PasswordResetTokens WHERE tokenHash = ?", Integer.class, activeHash));
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM dbo.PasswordResetTokens WHERE tokenHash IN (?, ?, ?)",
                    expHash, oldUsedHash, activeHash);
        }
    }

    @Test
    void variantSoftDeactivateInactiveOrderGuardPrimaryGalleryDeleteAndImageReplaceOrphanCleanupShouldWork() throws Exception {
        User thuyen = userRepository.findByUsername("thuyen").orElseThrow();
        byte[] minimalPng = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, (byte) 0xC4, (byte) 0x89
        };

        Integer tempProductId = null;
        Integer tempOrderId = null;
        java.util.List<String> trackedUploadedPaths = new java.util.ArrayList<>();

        try {
            // 1. Create a temporary product without uploaded file (initial gallery uses default.jpg)
            ProductForm createForm = new ProductForm();
            createForm.setProductName("R4-5.1 Temp Product");
            createForm.setCategoryId(1);
            createForm.setPrice(350_000L);
            createForm.setStock(6);
            createForm.setSizeList("M,L");
            createForm.setDescription("Temporary lifecycle test product");
            createForm.setActive(true);
            Product created = productService.saveProductFromAdmin(createForm, null);
            tempProductId = created.getProductId();

            // 2. Replace product main image via saveProductFromAdmin twice -> old uploaded file is orphan-cleaned
            ProductForm editForm1 = new ProductForm();
            editForm1.setProductId(tempProductId);
            editForm1.setProductName("R4-5.1 Temp Product");
            editForm1.setCategoryId(1);
            editForm1.setPrice(350_000L);
            editForm1.setStock(6);
            editForm1.setSizeList("M,L");
            editForm1.setDescription("First image replacement");
            editForm1.setActive(true);
            MockMultipartFile firstFile = new MockMultipartFile("imageFile", "r4-first.png", "image/png", minimalPng);
            Product afterFirstUpload = productService.saveProductFromAdmin(editForm1, firstFile);
            String firstPath = afterFirstUpload.getImage();
            trackedUploadedPaths.add(firstPath);
            assertTrue(Files.exists(Paths.get(firstPath)));

            MockMultipartFile secondFile = new MockMultipartFile("imageFile", "r4-second.png", "image/png", minimalPng);
            Product afterSecondUpload = productService.saveProductFromAdmin(editForm1, secondFile);
            String secondPath = afterSecondUpload.getImage();
            trackedUploadedPaths.add(secondPath);
            assertTrue(Files.exists(Paths.get(secondPath)));
            assertTrue(Files.notExists(Paths.get(firstPath)), "Replaced unreferenced main image must be cleaned up");

            // 3. Delete primary gallery image -> auto-promotes next gallery image & deletes orphan file
            MockMultipartFile galleryPrimaryFile = new MockMultipartFile("imageFile", "r4-gal-primary.png", "image/png", minimalPng);
            MockMultipartFile gallerySecondaryFile = new MockMultipartFile("imageFile", "r4-gal-secondary.png", "image/png", minimalPng);
            productService.addGalleryImage(tempProductId, gallerySecondaryFile, "R4 Secondary Gal", false);
            productService.addGalleryImage(tempProductId, galleryPrimaryFile, "R4 Primary Gal", true);

            java.util.List<ProductImage> gallery = imageRepository
                    .findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(tempProductId);
            ProductImage primaryImg = gallery.stream().filter(ProductImage::getIsPrimary).findFirst().orElseThrow();
            String primaryImgUrl = primaryImg.getImageUrl();
            trackedUploadedPaths.add(primaryImgUrl);
            for (ProductImage gi : gallery) {
                trackedUploadedPaths.add(gi.getImageUrl());
            }
            assertTrue(Files.exists(Paths.get(primaryImgUrl)));

            productService.deleteGalleryImage(tempProductId, primaryImg.getImageId());
            assertTrue(Files.notExists(Paths.get(primaryImgUrl)), "Deleted primary gallery file must be removed");
            java.util.List<ProductImage> remainingGallery = imageRepository
                    .findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(tempProductId);
            assertTrue(remainingGallery.stream().anyMatch(ProductImage::getIsPrimary),
                    "Another gallery image must be auto-promoted to primary");
            Product refreshedAfterPrimaryDel = productRepository.findById(tempProductId).orElseThrow();
            ProductImage newPrimary = remainingGallery.stream().filter(ProductImage::getIsPrimary).findFirst().orElseThrow();
            assertEquals(newPrimary.getImageUrl(), refreshedAfterPrimaryDel.getImage());

            // 4. Variant referenced by order -> deleteOrDeactivateVariant soft-deactivates instead of deleting
            java.util.List<ProductVariant> variants = variantRepository.findByProduct_ProductIdOrderByVariantIdAsc(tempProductId);
            ProductVariant orderedVariant = variants.stream()
                    .filter(v -> "M".equalsIgnoreCase(v.getSize())).findFirst().orElseThrow();
            ProductVariant unreferencedVariant = variants.stream()
                    .filter(v -> "L".equalsIgnoreCase(v.getSize())).findFirst().orElseThrow();

            ShoppingCart cart = new ShoppingCart();
            cart.getItems().add(new CartItem(
                    tempProductId, orderedVariant.getVariantId(), orderedVariant.getSku(),
                    created.getProductName(), created.getImage(), "M", orderedVariant.getColorName(),
                    tempProductId + "_V" + orderedVariant.getVariantId(), 350_000L, 1, orderedVariant.getStock()));
            CheckoutRequest req = new CheckoutRequest();
            req.setReceiverName("Variant Guard Test");
            req.setReceiverPhone("0901234567");
            req.setShippingAddress("TP. Huế");
            Order order = orderService.placeOrder(thuyen.getUserId(), cart, req);
            tempOrderId = order.getOrderId();

            // Hard delete works for unreferenced variant; soft-deactivate keeps ordered variant inactive with stock=0
            productService.deleteOrDeactivateVariant(tempProductId, unreferencedVariant.getVariantId());
            assertTrue(variantRepository.findById(unreferencedVariant.getVariantId()).isEmpty());

            productService.deleteOrDeactivateVariant(tempProductId, orderedVariant.getVariantId());
            ProductVariant softDisabled = variantRepository.findById(orderedVariant.getVariantId()).orElseThrow();
            assertEquals(Boolean.FALSE, softDisabled.getActive());
            assertEquals(0, softDisabled.getStock());
            assertEquals(0, productRepository.findById(tempProductId).orElseThrow().getStock());

            // 5. Placing order with deactivated variant is rejected
            ShoppingCart disabledCart = new ShoppingCart();
            disabledCart.getItems().add(new CartItem(
                    tempProductId, softDisabled.getVariantId(), softDisabled.getSku(),
                    created.getProductName(), created.getImage(), "M", softDisabled.getColorName(),
                    tempProductId + "_V" + softDisabled.getVariantId(), 350_000L, 1, 1));
            assertThrows(OutOfStockException.class, () -> orderService.placeOrder(thuyen.getUserId(), disabledCart, req));
        } finally {
            if (tempOrderId != null) {
                jdbcTemplate.update("DELETE FROM dbo.Notifications WHERE linkUrl = ?", "/orders/" + tempOrderId);
                jdbcTemplate.update("DELETE FROM dbo.OrderDetails WHERE orderId = ?", tempOrderId);
                jdbcTemplate.update("DELETE FROM dbo.Orders WHERE orderId = ?", tempOrderId);
            }
            if (tempProductId != null) {
                jdbcTemplate.update("DELETE FROM dbo.ProductImages WHERE productId = ?", tempProductId);
                jdbcTemplate.update("DELETE FROM dbo.ProductVariants WHERE productId = ?", tempProductId);
                jdbcTemplate.update("DELETE FROM dbo.Products WHERE productId = ?", tempProductId);
            }
            for (String p : trackedUploadedPaths) {
                if (p != null && p.startsWith("uploads/")) {
                    Files.deleteIfExists(Paths.get(p));
                }
            }
        }
    }

    @Test
    void flywayV10ViewAndCheckConstraintsShouldWorkAndSurfaceVariantDetails() throws Exception {
        Integer v10Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM dbo.flyway_schema_history WHERE version = '10' AND success = 1",
                Integer.class);
        assertEquals(1, v10Success);

        Integer orderChecks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID('dbo.Orders') AND name IN ('CK_Orders_PaymentMethod', 'CK_Orders_PaymentStatus')",
                Integer.class);
        assertEquals(2, orderChecks);

        Integer txChecks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID('dbo.PaymentTransactions') AND name IN ('CK_PaymentTx_Provider', 'CK_PaymentTx_Status')",
                Integer.class);
        assertEquals(2, txChecks);

        MockHttpSession custSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(custSession).with(csrf())
                        .param("username", "thuyen").param("password", "123"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/orders/1").session(custSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SM-001-")));

        MockHttpSession adminSession = new MockHttpSession();
        mockMvc.perform(post("/login").session(adminSession).with(csrf())
                        .param("username", "admin").param("password", "123"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/admin/orders/1").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SM-001-")));
    }
}
