package vn.simmen;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.security.SimmenUserDetails;

@SpringBootTest
@Transactional
class V1StorefrontMigrationApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearCounters();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void v1SuggestAndQuickViewShouldReturnWrappedApiResponse() throws Exception {
        mockMvc.perform(get("/api/v1/products/suggest").param("q", "Polo"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.data[*].productName", hasItem(containsString("Polo"))))
                .andExpect(jsonPath("$.data[0].image", startsWith("/")));

        mockMvc.perform(get("/api/v1/products/suggest").param("q", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(0)));

        mockMvc.perform(get("/api/v1/products/1/quick-view"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=60")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.productId").value(1))
                .andExpect(jsonPath("$.data.image", startsWith("/")))
                .andExpect(jsonPath("$.data.sizes", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/v1/products/99999/quick-view"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void v1CartLifecycleShouldSupportGuestCrudAndRejectInvalidQuantity() throws Exception {
        mockMvc.perform(post("/api/v1/cart/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"size\":\"M\",\"quantity\":1}"))
                .andExpect(status().isForbidden());

        MockHttpSession session = new MockHttpSession();

        // Invalid quantity -> 400 ProblemDetail
        mockMvc.perform(post("/api/v1/cart/add")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"size\":\"M\",\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

        // Add product #1
        mockMvc.perform(post("/api/v1/cart/add")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"size\":\"XL\",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalItems").value(1))
                .andExpect(jsonPath("$.data.items", hasSize(1)));

        String itemKey = mockMvc.perform(get("/api/v1/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalItems").value(1))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String key = com.jayway.jsonpath.JsonPath.read(itemKey, "$.data.items[0].key");

        // Update quantity to 2
        mockMvc.perform(post("/api/v1/cart/update")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"key\":\"" + key + "\",\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(2));

        // Remove item
        mockMvc.perform(post("/api/v1/cart/remove")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"key\":\"" + key + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(0));

        // Re-add item then test clear cart (403 without CSRF, 200 with CSRF)
        mockMvc.perform(post("/api/v1/cart/add")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"size\":\"XL\",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(1));

        mockMvc.perform(post("/api/v1/cart/clear").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/cart/clear")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("CLEARED"))
                .andExpect(jsonPath("$.data.totalItems").value(0))
                .andExpect(jsonPath("$.data.items", hasSize(0)));
    }

    @Test
    void v1VoucherValidateAndPaymentStatusShouldEnforceContracts() throws Exception {
        mockMvc.perform(get("/api/v1/vouchers/validate")
                        .param("code", "INVALIDCODE999")
                        .param("subtotal", "400000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.valid").value(false))
                .andExpect(jsonPath("$.data.shippingFee").value(30000));

        mockMvc.perform(get("/api/v1/payments/1/status"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        User user = userRepository.findByUsername("thuyen")
                .orElseThrow(() -> new IllegalStateException("Seed user 'thuyen' missing"));
        SimmenUserDetails principal = new SimmenUserDetails(user);

        mockMvc.perform(get("/api/v1/payments/999999/status")
                        .with(user(principal)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }
}
