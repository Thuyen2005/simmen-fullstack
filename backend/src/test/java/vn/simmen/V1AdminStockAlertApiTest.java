package vn.simmen;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class V1AdminStockAlertApiTest {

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
    void guardsAdminStockAlertsAndAllowsAdminListAndNotify() throws Exception {
        mockMvc.perform(get("/api/v1/admin/stock-alerts"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/admin/stock-alerts")
                        .with(user("customer").roles("USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/products/5/stock-alerts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"restock.vip@simmen.vn\",\"size\":\"L\",\"colorName\":\"Trắng\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/admin/stock-alerts?status=PENDING")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.totalItems", greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/api/v1/admin/stock-alerts/products/5/notify")
                        .with(csrf())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productId", is(5)))
                .andExpect(jsonPath("$.data.notifiedCount", greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/api/v1/admin/stock-alerts/products/5/notify")
                        .with(csrf())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.notifiedCount", is(0)));
    }
}
