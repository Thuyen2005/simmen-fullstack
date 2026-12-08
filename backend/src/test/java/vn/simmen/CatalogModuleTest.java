package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.Product;
import vn.simmen.util.PaginationUtils;
import vn.simmen.util.WebAssetUtils;

@SpringBootTest
class CatalogModuleTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void homeShouldDisplayCategoriesNewestAndBestSellers() throws Exception {
        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("categories", hasSize(6)))
                .andExpect(model().attribute("newestProducts", hasSize(8)))
                .andExpect(model().attribute("bestSellingProducts", hasSize(4)))
                .andExpect(content().string(containsString("Áo Polo Nam")))
                .andExpect(content().string(containsString("Hàng mới về")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void productsShouldSupportPaginationFilterSearchAndSort() throws Exception {
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalProducts", 24L))
                .andExpect(model().attribute("totalPages", 3))
                .andExpect(model().attribute("products", hasSize(8)));

        mockMvc.perform(get("/products").param("cid", "1"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalProducts", 4L))
                .andExpect(model().attribute("products", hasSize(4)));

        mockMvc.perform(get("/products").param("keyword", "Polo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalProducts", 5L));

        mockMvc.perform(get("/products").param("cid", "1").param("keyword", "Polo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalProducts", 4L));

        MvcResult ascRes = mockMvc.perform(get("/products").param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andReturn();
        List<Product> ascList = (List<Product>) ascRes.getModelAndView().getModel().get("products");
        assertTrue(ascList.get(0).getPrice() <= ascList.get(1).getPrice());

        MvcResult descRes = mockMvc.perform(get("/products").param("sort", "price_desc"))
                .andExpect(status().isOk())
                .andReturn();
        List<Product> descList = (List<Product>) descRes.getModelAndView().getModel().get("products");
        assertTrue(descList.get(0).getPrice() >= descList.get(1).getPrice());

        // Price range & Size filters
        mockMvc.perform(get("/products").param("minPrice", "500000").param("maxPrice", "1000000"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalProducts", 8L));

        mockMvc.perform(get("/products").param("size", "XXL"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalProducts", 20L));

        // Edge case: minPrice > maxPrice resets maxPrice cleanly without empty-list regression
        mockMvc.perform(get("/products").param("minPrice", "900000").param("maxPrice", "300000"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("minPrice", 900000L))
                .andExpect(model().attribute("totalProducts", org.hamcrest.Matchers.greaterThan(0L)));

        // Edge case: invalid cid & negative page
        MvcResult edgeRes = mockMvc.perform(get("/products").param("cid", "abc").param("page", "-5"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(1, edgeRes.getModelAndView().getModel().get("currentPage"));
    }

    @Test
    void productDetailShouldRenderSizesAndHandleInvalidId() throws Exception {
        mockMvc.perform(get("/product-detail/1"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("relatedProducts", hasSize(3)))
                .andExpect(content().string(containsString("Chọn Size:")))
                .andExpect(content().string(containsString("XXL")));

        mockMvc.perform(get("/product-detail/99999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products?error=not_found"));

        mockMvc.perform(get("/product-detail/abc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products?error=not_found"));

        // Review guards: unauthenticated -> /login, invalid bounds & non-existent product -> review_invalid
        mockMvc.perform(post("/product-detail/1/reviews").with(csrf())
                        .param("rating", "5")
                        .param("comment", "Anonymous attempt"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).with(csrf())
                        .param("username", "thuyen")
                        .param("password", "123"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/product-detail/99999/reviews").session(session).with(csrf())
                        .param("rating", "5")
                        .param("comment", "Missing product"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/product-detail/99999?error=review_invalid#reviews-tab-anchor"))
                .andExpect(flash().attributeExists("reviewErrorMessage"));
    }

    @Test
    void webAssetAndPaginationUtilsShouldNormalizeCleanly() throws Exception {
        assertEquals("https://cdn.simmen.vn/p1.jpg", WebAssetUtils.resolveAssetSrc("https://cdn.simmen.vn/p1.jpg"));
        assertEquals("/uploads/a.jpg", WebAssetUtils.resolveAssetSrc("/uploads/a.jpg"));
        assertEquals("/images_simmen/sp1.jpg", WebAssetUtils.resolveAssetSrc("images_simmen/sp1.jpg"));
        assertEquals("/images_simmen/default.jpg", WebAssetUtils.resolveAssetSrc(null));
        assertEquals("/images_simmen/default.jpg", WebAssetUtils.resolveAssetSrc("   "));

        assertEquals("https://cdn.simmen.vn/p1.jpg",
                WebAssetUtils.toAbsoluteAssetUrl("https://simmen.vn/", "https://cdn.simmen.vn/p1.jpg"));
        assertEquals("https://simmen.vn/images_simmen/sp1.jpg",
                WebAssetUtils.toAbsoluteAssetUrl("https://simmen.vn/", "images_simmen/sp1.jpg"));

        assertNull(PaginationUtils.parsePositiveInt(null));
        assertNull(PaginationUtils.parsePositiveInt("-1"));
        assertNull(PaginationUtils.parsePositiveInt("0"));
        assertNull(PaginationUtils.parsePositiveInt("abc"));
        assertEquals(42, PaginationUtils.parsePositiveInt(" 42 "));

        assertNull(PaginationUtils.parseNonNegativeLong("-5"));
        assertEquals(0L, PaginationUtils.parseNonNegativeLong(" 0 "));
        assertEquals(1, PaginationUtils.parsePage("bad"));
        assertEquals(1, PaginationUtils.parsePage("-3"));
        assertEquals(7, PaginationUtils.parsePage("7"));

        MvcResult detailRes = mockMvc.perform(get("/product-detail/1"))
                .andExpect(status().isOk())
                .andReturn();
        String lcpImage = String.valueOf(detailRes.getModelAndView().getModel().get("lcpImage"));
        assertTrue(lcpImage.startsWith("/"));
        assertFalse(lcpImage.startsWith("//"));

        mockMvc.perform(get("/assets/js/simmen-ui.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("resolveImageSrc")));

        mockMvc.perform(get("/products").param("cid", "1").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("canonicalUrl", org.hamcrest.Matchers.endsWith("/products?cid=1")))
                .andExpect(model().attributeExists("availableSizes"));

        mockMvc.perform(get("/products").param("cid", "abc"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("canonicalUrl", org.hamcrest.Matchers.endsWith("/products")));

        var pager = new vn.simmen.controller.GlobalModelAttributes.PagerHelper();
        assertEquals(java.util.List.of(1), pager.window(1, 0));
        assertEquals(java.util.List.of(1), pager.window(1, 1));
        assertEquals(java.util.List.of(1, 2, 3, 4, 5), pager.window(3, 5));
        assertEquals(java.util.List.of(1, 2, 3, 4, 5, 6, 7), pager.window(4, 7));
        assertEquals(java.util.List.of(6, 7, 8, 9, 10), pager.window(8, 15));
        assertEquals(java.util.List.of(1, 2, 3, 4, 5), pager.window(0, 15));
        assertEquals(java.util.List.of(11, 12, 13, 14, 15), pager.window(99, 15));
        assertEquals(java.util.List.of(1, 2, 3, 4, 5), pager.window(1, 20));
        assertEquals(java.util.List.of(8, 9, 10, 11, 12), pager.window(10, 20));
        assertEquals(java.util.List.of(16, 17, 18, 19, 20), pager.window(20, 20));

        mockMvc.perform(get("/product-detail/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("aria-labelledby=\"desc-tab\"")))
                .andExpect(content().string(containsString("aria-labelledby=\"reviews-tab\"")))
                .andExpect(content().string(containsString("id=\"smQvImage\"")))
                .andExpect(content().string(containsString("width=\"400\" height=\"500\"")));

        // LIKE wildcard characters %, _, [ are escaped cleanly without matching all products
        assertEquals("%100!% !_![a]!!%", PaginationUtils.escapeLikePattern("100% _[A]!"));
        mockMvc.perform(get("/products").param("keyword", "%"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Quần Jeans Nam Xanh Indigo Wash Nhẹ")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Áo Polo SIMMEN Pique Đen"))));
        mockMvc.perform(get("/products").param("keyword", "%%"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không tìm thấy sản phẩm nào")));
        mockMvc.perform(get("/products").param("keyword", "___"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Không tìm thấy sản phẩm nào")));
    }
}
