package vn.simmen.security;

import java.io.IOException;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class LoginCaptchaFilter extends OncePerRequestFilter {

    private final LoginAttemptTracker loginAttemptTracker;
    private final ClientIpResolver clientIpResolver;

    public LoginCaptchaFilter(LoginAttemptTracker loginAttemptTracker, ClientIpResolver clientIpResolver) {
        this.loginAttemptTracker = loginAttemptTracker;
        this.clientIpResolver = clientIpResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod())
                && "/login".equals(SecurityPathNormalizer.normalizePath(request))) {
            HttpSession existingSession = request.getSession(false);
            String username = request.getParameter("username");
            String clientIp = clientIpResolver.extractClientIp(request);
            int effectiveFailCount = loginAttemptTracker.getEffectiveFailureCount(existingSession, username, clientIp);

            if (effectiveFailCount >= LoginAttemptTracker.CAPTCHA_THRESHOLD) {
                String expected = existingSession != null ? (String) existingSession.getAttribute("CAPTCHA_CODE") : null;
                if (existingSession != null) {
                    existingSession.removeAttribute("CAPTCHA_CODE");
                }
                String provided = request.getParameter("captcha");

                HttpSession targetSession = existingSession != null ? existingSession : request.getSession(true);
                targetSession.setAttribute("loginFailCount", effectiveFailCount);
                targetSession.setAttribute("lastUsername", username != null ? username.trim() : "");

                if (expected == null || provided == null || !expected.equalsIgnoreCase(provided.trim())) {
                    response.sendRedirect(request.getContextPath() + "/login?error=captcha");
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
