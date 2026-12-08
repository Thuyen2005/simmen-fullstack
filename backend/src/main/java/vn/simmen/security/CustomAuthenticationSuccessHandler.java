package vn.simmen.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class CustomAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final LoginAttemptTracker loginAttemptTracker;
    private final ClientIpResolver clientIpResolver;

    public CustomAuthenticationSuccessHandler(LoginAttemptTracker loginAttemptTracker,
                                              ClientIpResolver clientIpResolver) {
        this.loginAttemptTracker = loginAttemptTracker;
        this.clientIpResolver = clientIpResolver;
        setDefaultTargetUrl("/home?msg=login_success");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        String username = authentication != null ? authentication.getName() : request.getParameter("username");
        loginAttemptTracker.clearFailures(username, clientIpResolver.extractClientIp(request));
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute("loginFailCount");
            session.removeAttribute("CAPTCHA_CODE");
            session.removeAttribute("lastUsername");
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
