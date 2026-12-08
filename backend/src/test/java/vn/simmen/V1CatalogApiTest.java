package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.security.RateLimitFilter;

@SpringBootTest
class V1CatalogApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void homeAndCategoriesShouldReturnStructuredCatalogWithCacheHeaders() throws Exception {
        mockMvc.perform(get("/api/v1/home"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.freeshipThreshold").value(500000))
                .andExpect(jsonPath("$.data.featuredProducts", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.newestProducts", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.bestSellingProducts", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.categories", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.categories[0].coverImage", startsWith("/")));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=120")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data[0].categoryId").isNumber())
                .andExpect(jsonPath("$.data[0].categoryName").isNotEmpty())
                .andExpect(jsonPath("$.data[0].coverImage", startsWith("/")));
    }

    @Test
    void productsSearchShouldFilterSortPaginateAndHandleBadInputsSafely() throws Exception {
        // Default search + availableSizes
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=30")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.products.page").value(1))
                .andExpect(jsonPath("$.data.products.size").value(12))
                .andExpect(jsonPath("$.data.products.items", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.availableSizes", hasItem("M")));

        // Filtered search by category, keyword, price range, size, sort, pageSize
        mockMvc.perform(get("/api/v1/products")
                        .param("categoryId", "1")
                        .param("q", "Polo")
                        .param("minPrice", "300000")
                        .param("maxPrice", "500000")
                        .param("size", "m")
                        .param("sort", "price_asc")
                        .param("page", "1")
                        .param("pageSize", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.products.size").value(2))
                .andExpect(jsonPath("$.data.products.items", hasSize(lessThanOrEqualTo(2))))
                .andExpect(jsonPath("$.data.products.items[0].productName", containsString("Polo")));

        // Malformed query params fall back gracefully without 500
        mockMvc.perform(get("/api/v1/products")
                        .param("categoryId", "abc")
                        .param("minPrice", "-99")
                        .param("maxPrice", "xyz")
                        .param("sort", "drop_table")
                        .param("page", "-5")
                        .param("pageSize", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.products.page").value(1))
                .andExpect(jsonPath("$.data.products.size").value(48));

        // SQLi payload returns 0 matches safely
        mockMvc.perform(get("/api/v1/products").param("q", "' OR '1'='1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.products.items", hasSize(0)));
    }

    @Test
    void productDetailShouldReturnVariantsGalleryStatsAndProblemDetailErrors() throws Exception {
        mockMvc.perform(get("/api/v1/products/1")
                        .param("reviewPage", "1")
                        .param("reviewSize", "5"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=30")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.productId").value(1))
                .andExpect(jsonPath("$.data.image", startsWith("/")))
                .andExpect(jsonPath("$.data.variants", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.galleryImages", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data.ratingStats.starCounts", hasKey("5")))
                .andExpect(jsonPath("$.data.ratingStats.starCounts", hasKey("1")))
                .andExpect(jsonPath("$.data.reviews.page").value(1))
                .andExpect(jsonPath("$.data.relatedProducts").isArray());

        // Non-existent product -> 404 ProblemDetail NOT_FOUND
        mockMvc.perform(get("/api/v1/products/99999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        // Invalid path id -> 400 ProblemDetail INVALID_PARAMETER
        mockMvc.perform(get("/api/v1/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }
}
