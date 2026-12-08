package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.User;
import vn.simmen.repository.ProductReviewRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.security.SimmenUserDetails;

@SpringBootTest
class V1CatalogApiTest {

    private static final Pattern REVIEW_ID_PATTERN = Pattern.compile("\"reviewId\"\\s*:\\s*(\\d+)");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductReviewRepository productReviewRepository;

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

    @Test
    void productReviewsShouldSupportStarFilterVerifiedBuyerAndAuthenticatedCreation() throws Exception {
        // 1. Star filter on GET /api/v1/products/1?rating=5
        mockMvc.perform(get("/api/v1/products/1")
                        .param("rating", "5")
                        .param("reviewPage", "1")
                        .param("reviewSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reviews.items[*].rating", everyItem(is(5))))
                .andExpect(jsonPath("$.data.reviews.items[*].verifiedBuyer").isArray())
                .andExpect(jsonPath("$.data.ratingStats.starCounts", hasKey("5")));

        // 2. Unauthenticated review submission -> 401 JSON
        mockMvc.perform(post("/api/v1/products/1/reviews")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Chất vải rất thoáng\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        User user = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        SimmenUserDetails principal = new SimmenUserDetails(user);

        // 3. Invalid validation -> 400 ProblemDetail with fieldErrors
        mockMvc.perform(post("/api/v1/products/1/reviews")
                        .with(user(principal))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":6,\"comment\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.rating").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.comment").isNotEmpty());

        // 4. Valid authenticated review submission -> 201 Created, then clean up DB
        Integer createdReviewId = null;
        try {
            MvcResult created = mockMvc.perform(post("/api/v1/products/1/reviews")
                            .with(user(principal))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"rating\":5,\"comment\":\"Đường may sắc nét, phom vừa vặn chuẩn nam Việt.\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.reviewId").isNumber())
                    .andExpect(jsonPath("$.data.rating").value(5))
                    .andExpect(jsonPath("$.data.verifiedBuyer").isBoolean())
                    .andReturn();

            Matcher m = REVIEW_ID_PATTERN.matcher(created.getResponse().getContentAsString());
            if (m.find()) {
                createdReviewId = Integer.valueOf(m.group(1));
            }
        } finally {
            if (createdReviewId != null && createdReviewId > 0) {
                productReviewRepository.deleteById(createdReviewId);
            }
        }
    }
}
