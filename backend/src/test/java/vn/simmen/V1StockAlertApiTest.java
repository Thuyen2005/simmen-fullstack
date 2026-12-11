package vn.simmen;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import vn.simmen.security.RateLimitFilter;

@SpringBootTest
@Transactional
class V1StockAlertApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        rateLimitFilter.clearCounters();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void subscribesGuestAndDeduplicatesPendingStockAlerts() throws Exception {
        String payload = """
                {
                  "email": "Guest.Tester@SIMMEN.vn",
                  "size": "L",
                  "colorName": "Đen"
                }
                """;

        mockMvc.perform(post("/api/v1/products/5/stock-alerts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.productId", is(5)))
                .andExpect(jsonPath("$.data.email", is("guest.tester@simmen.vn")))
                .andExpect(jsonPath("$.data.status", is("PENDING")))
                .andExpect(jsonPath("$.data.alreadySubscribed", is(false)));

        mockMvc.perform(post("/api/v1/products/5/stock-alerts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.alreadySubscribed", is(true)));
    }

    @Test
    void rejectsInvalidEmailOrMissingProduct() throws Exception {
        mockMvc.perform(post("/api/v1/products/5/stock-alerts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"size\":\"M\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/products/999999/stock-alerts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"vip@simmen.vn\",\"size\":\"M\"}"))
                .andExpect(status().isNotFound());
    }
}
