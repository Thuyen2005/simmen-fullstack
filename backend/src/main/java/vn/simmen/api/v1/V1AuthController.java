package vn.simmen.api.v1;

import java.util.Set;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.V1ApiExceptionHandler;
import vn.simmen.api.v1.dto.AuthMeResponse;
import vn.simmen.api.v1.dto.AuthUserDto;
import vn.simmen.api.v1.dto.CsrfTokenResponse;
import vn.simmen.api.v1.dto.ForgotPasswordRequest;
import vn.simmen.api.v1.dto.LoginRequest;
import vn.simmen.api.v1.dto.RegisterOtpChallengeResponse;
import vn.simmen.api.v1.dto.RegisteredUserResponse;
import vn.simmen.api.v1.dto.ResetPasswordRequest;
import vn.simmen.dto.RegisterRequest;
import vn.simmen.entity.User;
import vn.simmen.security.ClientIpResolver;
import vn.simmen.security.LoginAttemptTracker;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.security.SmartBCryptPasswordEncoder;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.CartService;
import vn.simmen.service.NotificationService;
import vn.simmen.service.PasswordResetService;
import vn.simmen.service.RegistrationOtpService;
import vn.simmen.service.RegistrationOtpService.OtpDispatchResult;
import vn.simmen.service.UserService;
import vn.simmen.service.WishlistService;

@RestController
@RequestMapping("/api/v1/auth")
public class V1AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionRegistry sessionRegistry;
    private final LoginAttemptTracker loginAttemptTracker;
    private final ClientIpResolver clientIpResolver;
    private final UserService userService;
    private final CartService cartService;
    private final WishlistService wishlistService;
    private final NotificationService notificationService;
    private final PasswordResetService passwordResetService;
    private final RegistrationOtpService registrationOtpService;
    private final AppBaseUrlResolver appBaseUrlResolver;

    public V1AuthController(AuthenticationManager authenticationManager,
                            SecurityContextRepository securityContextRepository,
                            SessionRegistry sessionRegistry,
                            LoginAttemptTracker loginAttemptTracker,
                            ClientIpResolver clientIpResolver,
                            UserService userService,
                            CartService cartService,
                            WishlistService wishlistService,
                            NotificationService notificationService,
                            PasswordResetService passwordResetService,
                            RegistrationOtpService registrationOtpService,
                            AppBaseUrlResolver appBaseUrlResolver) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.sessionRegistry = sessionRegistry;
        this.loginAttemptTracker = loginAttemptTracker;
        this.clientIpResolver = clientIpResolver;
        this.userService = userService;
        this.cartService = cartService;
        this.wishlistService = wishlistService;
        this.notificationService = notificationService;
        this.passwordResetService = passwordResetService;
        this.registrationOtpService = registrationOtpService;
        this.appBaseUrlResolver = appBaseUrlResolver;
    }

    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<CsrfTokenResponse>> csrf(CsrfToken csrfToken) {
        CsrfTokenResponse payload = new CsrfTokenResponse(
                csrfToken.getToken(),
                csrfToken.getHeaderName(),
                csrfToken.getParameterName());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(payload));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthMeResponse>> me(
            @AuthenticationPrincipal SimmenUserDetails principal,
            @RequestParam(name = "username", required = false) String usernameHint,
            HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        int cartItemCount = cartService.getCart(session, false).getTotalItems();
        String clientIp = clientIpResolver.extractClientIp(request);

        if (principal == null) {
            String hint = usernameHint != null ? usernameHint.trim() : null;
            if ((hint == null || hint.isEmpty()) && session != null
                    && session.getAttribute("lastUsername") instanceof String last) {
                hint = last;
            }
            boolean captchaRequired = loginAttemptTracker.requiresCaptcha(session, hint, clientIp);
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .body(ApiResponse.ok(new AuthMeResponse(
                            false, null, cartItemCount, 0L, Set.of(), captchaRequired)));
        }

        User user = userService.findById(principal.getUserId()).orElse(null);
        if (user == null || !Boolean.TRUE.equals(user.getActive())) {
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .body(ApiResponse.ok(new AuthMeResponse(
                            false, null, cartItemCount, 0L, Set.of(), false)));
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(buildAuthenticatedMe(user, cartItemCount)));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {
        String cleanUsername = req.username().trim();
        String clientIp = clientIpResolver.extractClientIp(request);
        HttpSession existingSession = request.getSession(false);

        int effectiveFailures = loginAttemptTracker.getEffectiveFailureCount(existingSession, cleanUsername, clientIp);
        if (effectiveFailures >= LoginAttemptTracker.CAPTCHA_THRESHOLD) {
            String expected = existingSession != null ? (String) existingSession.getAttribute("CAPTCHA_CODE") : null;
            if (existingSession != null) {
                existingSession.removeAttribute("CAPTCHA_CODE");
            }
            String provided = req.captcha() != null ? req.captcha().trim() : "";
            if (provided.isEmpty() || expected == null || !expected.equalsIgnoreCase(provided)) {
                HttpSession targetSession = existingSession != null ? existingSession : request.getSession(true);
                targetSession.setAttribute("loginFailCount", effectiveFailures);
                targetSession.setAttribute("lastUsername", cleanUsername);
                String errCode = provided.isEmpty() ? "CAPTCHA_REQUIRED" : "INVALID_CAPTCHA";
                String detail = provided.isEmpty()
                        ? "Vui lòng nhập mã xác nhận (CAPTCHA) để tiếp tục đăng nhập."
                        : "Mã xác nhận (CAPTCHA) không chính xác. Vui lòng thử lại.";
                ProblemDetail problem = V1ApiExceptionHandler.buildProblem(
                        HttpStatus.BAD_REQUEST, "Captcha Required", detail, errCode, request);
                problem.setProperty("captchaRequired", true);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body(problem);
            }
        }

        try {
            Authentication auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(cleanUsername, req.password()));

            HttpSession session = request.getSession(true);
            request.changeSessionId();

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            sessionRegistry.registerNewSession(session.getId(), auth.getPrincipal());
            loginAttemptTracker.clearFailures(auth.getName(), clientIp);
            session.removeAttribute("loginFailCount");
            session.removeAttribute("CAPTCHA_CODE");
            session.removeAttribute("lastUsername");

            SimmenUserDetails details = (SimmenUserDetails) auth.getPrincipal();
            User user = userService.findById(details.getUserId())
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy hồ sơ người dùng."));
            int cartItemCount = cartService.getCart(session, false).getTotalItems();
            return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công.", buildAuthenticatedMe(user, cartItemCount)));
        } catch (DisabledException | LockedException ex) {
            ProblemDetail problem = V1ApiExceptionHandler.buildProblem(
                    HttpStatus.FORBIDDEN,
                    "Account Locked",
                    "Tài khoản của bạn hiện đang bị khóa. Vui lòng liên hệ quản trị viên.",
                    "ACCOUNT_LOCKED",
                    request);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .body(problem);
        } catch (AuthenticationException ex) {
            HttpSession targetSession = request.getSession(true);
            int sessionFail = (targetSession.getAttribute("loginFailCount") instanceof Integer c) ? c : 0;
            int tracked = loginAttemptTracker.recordFailure(cleanUsername, clientIp);
            int nextFail = Math.max(sessionFail + 1, tracked);
            targetSession.setAttribute("loginFailCount", nextFail);
            targetSession.setAttribute("lastUsername", cleanUsername);

            boolean captchaRequired = nextFail >= LoginAttemptTracker.CAPTCHA_THRESHOLD;
            int remaining = Math.max(0, LoginAttemptTracker.CAPTCHA_THRESHOLD - nextFail);
            ProblemDetail problem = V1ApiExceptionHandler.buildProblem(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid Credentials",
                    "Tên đăng nhập hoặc mật khẩu không chính xác.",
                    "BAD_CREDENTIALS",
                    request);
            problem.setProperty("captchaRequired", captchaRequired);
            problem.setProperty("remainingAttemptsBeforeCaptcha", remaining);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .body(problem);
        }
    }

    @PostMapping("/register/send-otp")
    public ResponseEntity<ApiResponse<RegisterOtpChallengeResponse>> sendRegisterOtp(
            @Valid @RequestBody RegisterRequest req) {
        userService.validateRegistrationCandidate(req);
        OtpDispatchResult dispatch = registrationOtpService.issueOtp(req.getEmail(), req.getFullName());
        RegisterOtpChallengeResponse payload = new RegisterOtpChallengeResponse(
                dispatch.maskedEmail(),
                dispatch.expiresInSeconds(),
                dispatch.resendCooldownSeconds(),
                registrationOtpService.isOtpRequired());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(
                        "Mã xác thực gồm 6 chữ số đã được gửi tới " + dispatch.maskedEmail() + ".",
                        payload));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisteredUserResponse>> register(@Valid @RequestBody RegisterRequest req) {
        userService.validateRegistrationCandidate(req);
        boolean hasOtp = req.getOtp() != null && !req.getOtp().isBlank();
        if (registrationOtpService.isOtpRequired() || hasOtp) {
            registrationOtpService.verifyAndConsumeOtp(req.getEmail(), req.getOtp());
        }
        User created = userService.register(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Đăng ký tài khoản thành công.", RegisteredUserResponse.from(created)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            sessionRegistry.removeSessionInformation(session.getId());
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, auth);
        return ResponseEntity.ok(ApiResponse.ok("Đăng xuất thành công.", null));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req,
                                                            HttpServletRequest request) {
        String safeEmail = req.email().trim();
        if (safeEmail.length() > PasswordResetService.MAX_EMAIL_LENGTH) {
            safeEmail = safeEmail.substring(0, PasswordResetService.MAX_EMAIL_LENGTH);
        }
        passwordResetService.requestPasswordReset(safeEmail, appBaseUrlResolver.resolve(request));
        return ResponseEntity.ok(ApiResponse.ok(
                "Nếu email tồn tại trong hệ thống, hướng dẫn đặt lại mật khẩu đã được gửi.", null));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequest req,
                                           HttpServletRequest request) {
        if (SmartBCryptPasswordEncoder.exceedsBcryptLimit(req.newPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới không được vượt quá 72 byte UTF-8.");
        }
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new IllegalArgumentException("Xác nhận mật khẩu không khớp.");
        }
        boolean success = passwordResetService.resetPassword(req.token().trim(), req.newPassword());
        if (!success) {
            ProblemDetail problem = V1ApiExceptionHandler.buildProblem(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Reset Token",
                    "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.",
                    "INVALID_RESET_TOKEN",
                    request);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .body(problem);
        }
        return ResponseEntity.ok(ApiResponse.ok("Đặt lại mật khẩu thành công. Vui lòng đăng nhập lại.", null));
    }

    private AuthMeResponse buildAuthenticatedMe(User user, int cartItemCount) {
        long unreadCount = notificationService.getUnreadCount(user.getUserId());
        Set<Integer> wishlistIds = wishlistService.getWishlistProductIds(user.getUserId());
        return new AuthMeResponse(
                true,
                AuthUserDto.from(user),
                cartItemCount,
                unreadCount,
                wishlistIds,
                false);
    }
}
