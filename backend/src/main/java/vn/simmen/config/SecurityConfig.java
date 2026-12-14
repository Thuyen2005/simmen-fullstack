package vn.simmen.config;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.session.SessionInformationExpiredStrategy;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import vn.simmen.repository.UserRepository;
import vn.simmen.security.ClientIpResolver;
import vn.simmen.security.CustomAuthenticationFailureHandler;
import vn.simmen.security.CustomAuthenticationSuccessHandler;
import vn.simmen.security.LoginAttemptTracker;
import vn.simmen.security.LoginCaptchaFilter;
import vn.simmen.security.RateLimitFilter;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.security.SmartBCryptPasswordEncoder;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomAuthenticationSuccessHandler successHandler;
    private final CustomAuthenticationFailureHandler failureHandler;

    @Value("${simmen.ratelimit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${simmen.ratelimit.window-seconds:60}")
    private long rateLimitWindowSeconds;

    @Value("${simmen.ratelimit.auth-max-requests:60}")
    private int rateLimitAuthMax;

    @Value("${simmen.ratelimit.api-max-requests:120}")
    private int rateLimitApiMax;

    @Value("${simmen.ratelimit.trust-forwarded-for:false}")
    private boolean rateLimitTrustForwardedFor;

    @Value("${simmen.ratelimit.trusted-proxies:127.0.0.1,::1,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16}")
    private String rateLimitTrustedProxies;

    @Value("${simmen.ratelimit.max-buckets:10000}")
    private int rateLimitMaxBuckets;

    @Value("${simmen.storage.s3.public-base-url:}")
    private String s3PublicBaseUrl;

    @Value("${simmen.cors.allowed-origins:http://localhost:3000,http://localhost:3001}")
    private String corsAllowedOrigins;

    public SecurityConfig(CustomAuthenticationSuccessHandler successHandler,
                          CustomAuthenticationFailureHandler failureHandler) {
        this.successHandler = successHandler;
        this.failureHandler = failureHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new SmartBCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(
                "Content-Type",
                "X-XSRF-TOKEN",
                "X-CSRF-TOKEN",
                "X-Requested-With",
                "X-Request-Id",
                "Accept"));
        config.setExposedHeaders(List.of("X-Request-Id"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        source.registerCorsConfiguration("/captcha/**", config);
        source.registerCorsConfiguration("/images_simmen/**", config);
        source.registerCorsConfiguration("/uploads/**", config);
        return source;
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public RateLimitFilter rateLimitFilter(ClientIpResolver clientIpResolver) {
        return new RateLimitFilter(
                rateLimitEnabled,
                rateLimitWindowSeconds,
                rateLimitAuthMax,
                rateLimitApiMax,
                clientIpResolver,
                rateLimitMaxBuckets);
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> disableRateLimitAutoRegistration(RateLimitFilter rateLimitFilter) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(rateLimitFilter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   RateLimitFilter rateLimitFilter,
                                                   LoginAttemptTracker loginAttemptTracker,
                                                   ClientIpResolver clientIpResolver,
                                                   UserRepository userRepository) throws Exception {
        RequestMatcher apiMatcher = request -> isApiRequest(request);
        DefaultRedirectStrategy expiredRedirect = new DefaultRedirectStrategy();
        SessionInformationExpiredStrategy expiredStrategy = event -> {
            HttpServletRequest req = event.getRequest();
            HttpServletResponse res = event.getResponse();
            boolean locked = false;
            if (event.getSessionInformation().getPrincipal() instanceof SimmenUserDetails details) {
                boolean active = userRepository.findById(details.getUserId())
                        .map(u -> Boolean.TRUE.equals(u.getActive()))
                        .orElse(false);
                if (!active) {
                    locked = true;
                }
            }
            if (isApiRequest(req)) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.setCharacterEncoding(StandardCharsets.UTF_8.name());
                res.setContentType("application/problem+json;charset=UTF-8");
                if (locked) {
                    res.getWriter().write(
                            "{\"type\":\"urn:simmen:problem:account_locked\",\"title\":\"Account Locked\",\"status\":401,\"detail\":\"Tài khoản của bạn đã bị khóa bởi quản trị viên.\",\"error\":\"ACCOUNT_LOCKED\",\"message\":\"Tài khoản của bạn đã bị khóa bởi quản trị viên.\"}");
                } else {
                    res.getWriter().write(
                            "{\"type\":\"urn:simmen:problem:session_expired\",\"title\":\"Session Expired\",\"status\":401,\"detail\":\"Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.\",\"error\":\"SESSION_EXPIRED\",\"message\":\"Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.\"}");
                }
                return;
            }
            String ctx = req.getContextPath();
            String base = (ctx != null ? ctx : "") + "/login?error=";
            expiredRedirect.sendRedirect(req, res, base + (locked ? "locked" : "session_expired"));
        };

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/payments/vietqr-webhook"))
            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(new LoginCaptchaFilter(loginAttemptTracker, clientIpResolver), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/product-detail/**").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/api/v1/auth/csrf", "/api/v1/auth/me",
                        "/api/v1/home", "/api/v1/categories",
                        "/api/v1/vouchers", "/api/v1/vouchers/validate",
                        "/api/v1/cart",
                        "/api/v1/products", "/api/v1/products/**",
                        "/api/v1/orders/track",
                        "/api/v1/payments/config",
                        "/api/v1/payments/vnpay-verify").permitAll()
                .requestMatchers(HttpMethod.POST,
                        "/api/v1/auth/login", "/api/v1/auth/register", "/api/v1/auth/register/send-otp",
                        "/api/v1/auth/logout", "/api/v1/auth/forgot-password",
                        "/api/v1/auth/reset-password",
                        "/api/v1/cart/add", "/api/v1/cart/update", "/api/v1/cart/remove", "/api/v1/cart/clear",
                        "/api/v1/products/*/stock-alerts",
                        "/api/v1/payments/vietqr-webhook").permitAll()
                .requestMatchers("/", "/home", "/products", "/products/**", "/vouchers",
                        "/cart", "/cart/**", "/api/products/**", "/api/cart/**", "/api/vouchers/**",
                        "/api/payments/vnpay-ipn", "/api/payments/vnpay-return",
                        "/assets/**", "/images_simmen/**", "/uploads/**",
                        "/login", "/register", "/forgot-password", "/reset-password",
                        "/captcha/**", "/error",
                        "/actuator/health", "/robots.txt", "/sitemap.xml", "/favicon.ico").permitAll()
                .requestMatchers("/admin/**", "/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .headers(headers -> headers
                .frameOptions(frame -> frame.deny())
                .referrerPolicy(ref -> ref.policy(
                        ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .permissionsPolicyHeader(pp -> pp.policy("camera=(), microphone=(), geolocation=()"))
                .httpStrictTransportSecurity(hsts -> hsts
                        .includeSubDomains(true)
                        .maxAgeInSeconds(31536000))
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; "
                        + "script-src 'self' https://cdn.jsdelivr.net; "
                        + "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net https://fonts.googleapis.com; "
                        + "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com data:; "
                        + "img-src 'self' data: blob: https://img.vietqr.io https://*.pexels.com https://*.unsplash.com"
                        + buildExtraImgSrcOrigin() + "; "
                        + "connect-src 'self' https://cdn.jsdelivr.net; "
                        + "object-src 'none'; "
                        + "base-uri 'self'; "
                        + "frame-ancestors 'none'; "
                        + "form-action 'self'"))
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation(fixation -> fixation.migrateSession())
                .maximumSessions(-1)
                .sessionRegistry(sessionRegistry())
                .expiredSessionStrategy(expiredStrategy)
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(successHandler)
                .failureHandler(failureHandler)
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .defaultAuthenticationEntryPointFor((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write(
                            "{\"type\":\"urn:simmen:problem:unauthorized\",\"title\":\"Unauthorized\",\"status\":401,\"detail\":\"Vui lòng đăng nhập để sử dụng tính năng này.\",\"error\":\"UNAUTHORIZED\",\"message\":\"Vui lòng đăng nhập để sử dụng tính năng này.\"}");
                }, apiMatcher)
                .defaultAuthenticationEntryPointFor(
                        new LoginUrlAuthenticationEntryPoint("/login"), AnyRequestMatcher.INSTANCE)
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    if (accessDeniedException instanceof CsrfException) {
                        if (isApiRequest(request)) {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(
                                    "{\"type\":\"urn:simmen:problem:forbidden\",\"title\":\"Forbidden\",\"status\":403,\"detail\":\"Phiên làm việc hết hạn hoặc thiếu CSRF token.\",\"error\":\"FORBIDDEN\",\"message\":\"Phiên làm việc hết hạn hoặc thiếu CSRF token.\"}");
                        } else {
                            request.setAttribute("csrfExpired", Boolean.TRUE);
                            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token");
                        }
                    } else if (isApiRequest(request)) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        response.getWriter().write(
                                "{\"type\":\"urn:simmen:problem:forbidden\",\"title\":\"Forbidden\",\"status\":403,\"detail\":\"Bạn không có quyền thực hiện thao tác này.\",\"error\":\"FORBIDDEN\",\"message\":\"Bạn không có quyền thực hiện thao tác này.\"}");
                    } else {
                        response.sendRedirect(request.getContextPath() + "/home?error=access_denied");
                    }
                })
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/home?msg=logout_success")
                .invalidateHttpSession(true)
                .permitAll()
            );
        return http.build();
    }

    private String buildExtraImgSrcOrigin() {
        if (s3PublicBaseUrl == null || s3PublicBaseUrl.isBlank()) {
            return "";
        }
        String trimmed = s3PublicBaseUrl.trim();
        if (trimmed.contains(";") || trimmed.contains(" ") || trimmed.contains("\n") || trimmed.contains("\r")) {
            return "";
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            String authority = uri.getRawAuthority();
            if (("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && authority != null && !authority.isBlank()) {
                return " " + scheme.toLowerCase() + "://" + authority;
            }
        } catch (IllegalArgumentException ignored) {
            return "";
        }
        return "";
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String ctx = request.getContextPath() != null ? request.getContextPath() : "";
        return uri != null && uri.startsWith(ctx + "/api/");
    }
}
