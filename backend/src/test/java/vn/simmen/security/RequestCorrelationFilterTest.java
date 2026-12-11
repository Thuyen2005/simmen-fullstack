package vn.simmen.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestCorrelationFilterTest {

    private final RequestCorrelationFilter filter = new RequestCorrelationFilter();

    @Test
    void generatesRequestIdWhenMissingAndCleansMdc() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/products");
        MockHttpServletResponse res = new MockHttpServletResponse();

        final String[] capturedMdc = new String[1];
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest request, jakarta.servlet.ServletResponse response) {
                capturedMdc[0] = MDC.get(RequestCorrelationFilter.MDC_KEY);
            }
        };

        filter.doFilter(req, res, chain);

        String headerId = res.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER);
        assertNotNull(headerId);
        assertTrue(headerId.matches("^[A-Za-z0-9._-]{1,64}$"));
        assertEquals(headerId, capturedMdc[0]);
        assertNull(MDC.get(RequestCorrelationFilter.MDC_KEY));
    }

    @Test
    void echoesValidIncomingRequestId() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/actuator/health");
        req.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "req-simmen-123.abc");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, new MockFilterChain());

        assertEquals("req-simmen-123.abc", res.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER));
        assertNull(MDC.get(RequestCorrelationFilter.MDC_KEY));
    }

    @Test
    void replacesUnsafeIncomingRequestId() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/actuator/health");
        String unsafe = "bad id\r\nInjected: true";
        req.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, unsafe);
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, new MockFilterChain());

        String resolved = res.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER);
        assertNotNull(resolved);
        assertNotEquals(unsafe, resolved);
        assertTrue(resolved.matches("^[A-Za-z0-9._-]{1,64}$"));
    }
}
