package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.WishlistService;

@SpringBootTest
class V1VoucherWishlistApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WishlistService wishlistService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void vouchersEndpointShouldBePublicAndCached() throws Exception {
        mockMvc.perform(get("/api/v1/vouchers"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data[0].code").isNotEmpty());
    }

    @Test
    void wishlistEndpointsShouldRequireAuthAndToggleCleanly() throws Exception {
        mockMvc.perform(get("/api/v1/wishlist"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        User user = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        SimmenUserDetails principal = new SimmenUserDetails(user);
        Integer targetProductId = 5;
        boolean initiallyPresent = wishlistService.getWishlistProductIds(user.getUserId()).contains(targetProductId);

        try {
            if (initiallyPresent) {
                wishlistService.removeFromWishlist(user.getUserId(), targetProductId);
            }

            // Toggle add
            mockMvc.perform(post("/api/v1/wishlist/toggle/" + targetProductId)
                            .with(user(principal))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.inWishlist").value(true))
                    .andExpect(jsonPath("$.data.totalCount", greaterThan(0)));

            // Fetch wishlist
            mockMvc.perform(get("/api/v1/wishlist")
                            .with(user(principal)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.items[0].productId").isNumber());

            // Delete
            mockMvc.perform(delete("/api/v1/wishlist/" + targetProductId)
                            .with(user(principal))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        } finally {
            boolean current = wishlistService.getWishlistProductIds(user.getUserId()).contains(targetProductId);
            if (initiallyPresent && !current) {
                wishlistService.toggleWishlist(user.getUserId(), targetProductId);
            } else if (!initiallyPresent && current) {
                wishlistService.removeFromWishlist(user.getUserId(), targetProductId);
            }
        }
    }
}
