package vn.simmen.security;

import java.io.IOException;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class CustomAuthenticationFailureHandler implements AuthenticationFailureHandler {

    private final LoginAttemptTracker loginAttemptTracker;
    private final ClientIpResolver clientIpResolver;

    public CustomAuthenticationFailureHandler(LoginAttemptTracker loginAttemptTracker,
                                              ClientIpResolver clientIpResolver) {
        this.loginAttemptTracker = loginAttemptTracker;
        this.clientIpResolver = clientIpResolver;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        HttpSession session = request.getSession(true);
        String username = request.getParameter("username");
        session.setAttribute("lastUsername", username != null ? username.trim() : "");

        if (exception instanceof DisabledException || exception instanceof LockedException) {
            response.sendRedirect(request.getContextPath() + "/login?error=locked");
            return;
        }

        int failCount = 0;
        if (session.getAttribute("loginFailCount") instanceof Integer existing) {
            failCount = existing;
        }
        int trackedCount = loginAttemptTracker.recordFailure(username, clientIpResolver.extractClientIp(request));
        session.setAttribute("loginFailCount", Math.max(failCount + 1, trackedCount));
        response.sendRedirect(request.getContextPath() + "/login?error=bad_credentials");
    }
}
