package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.dto.AdminUserView;
import vn.simmen.dto.PasswordChangeRequest;
import vn.simmen.dto.ProfileUpdateRequest;
import vn.simmen.dto.RegisterRequest;
import vn.simmen.entity.User;
import vn.simmen.repository.UserRepository;
import vn.simmen.security.SmartBCryptPasswordEncoder;
import vn.simmen.util.PaginationUtils;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    public static class UserNotFoundException extends RuntimeException {
        public UserNotFoundException(String message) {
            super(message);
        }
    }

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       SessionRegistry sessionRegistry) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(Integer userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return userRepository.findById(userId);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByUsername(username.trim());
    }

    @Transactional(readOnly = true)
    public void validateRegistrationCandidate(RegisterRequest req) {
        String cleanUsername = req.getUsername().trim();
        String cleanEmail = req.getEmail().trim();

        if (SmartBCryptPasswordEncoder.exceedsBcryptLimit(req.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu không được vượt quá 72 byte UTF-8.");
        }
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không trùng khớp.");
        }
        if (userRepository.existsByUsernameIgnoreCase(cleanUsername)) {
            throw new IllegalArgumentException("Tên đăng nhập này đã được sử dụng.");
        }
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalArgumentException("Email này đã được đăng ký cho tài khoản khác.");
        }
    }

    @Transactional
    public User register(RegisterRequest req) {
        validateRegistrationCandidate(req);
        String cleanUsername = req.getUsername().trim();
        String cleanEmail = req.getEmail().trim();

        User user = new User();
        user.setUsername(cleanUsername);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setFullName(req.getFullName().trim());
        user.setEmail(cleanEmail);
        user.setPhone(req.getPhone() != null ? req.getPhone().trim() : "");
        user.setAddress(req.getAddress() != null ? req.getAddress().trim() : "");
        user.setRole(0);
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());
        User saved = userRepository.save(user);
        log.info("Registered new customer userId={} username={}", saved.getUserId(), saved.getUsername());
        return saved;
    }

    @Transactional
    public User updateProfile(Integer userId, ProfileUpdateRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        String cleanEmail = req.getEmail().trim();
        if (userRepository.existsByEmailIgnoreCaseAndUserIdNot(cleanEmail, userId)) {
            throw new IllegalArgumentException("Email này đã được sử dụng bởi tài khoản khác.");
        }

        user.setFullName(req.getFullName().trim());
        user.setEmail(cleanEmail);
        user.setPhone(req.getPhone() != null ? req.getPhone().trim() : "");
        user.setAddress(req.getAddress() != null ? req.getAddress().trim() : "");
        User saved = userRepository.save(user);
        log.info("Updated profile userId={} username={}", saved.getUserId(), saved.getUsername());
        return saved;
    }

    @Transactional
    public void changePassword(Integer userId, PasswordChangeRequest req) {
        changePassword(userId, req, null);
    }

    @Transactional
    public void changePassword(Integer userId, PasswordChangeRequest req, String currentSessionId) {
        if (SmartBCryptPasswordEncoder.exceedsBcryptLimit(req.getNewPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới không được vượt quá 72 byte UTF-8.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác.");
        }
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới xác nhận không khớp.");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
        expireActiveSessions(user.getUsername(), currentSessionId);
        log.info("Password changed for userId={} (expired other active sessions)", userId);
    }

    @Transactional(readOnly = true)
    public Page<AdminUserView> searchUsersForAdmin(String keyword, int page, int pageSize) {
        return searchUserEntitiesForAdmin(keyword, page, pageSize).map(AdminUserView::from);
    }

    @Transactional(readOnly = true)
    public Page<User> searchUserEntitiesForAdmin(String keyword, int page, int pageSize) {
        String cleanKeyword = PaginationUtils.clampKeyword(keyword, 100);
        String pattern = PaginationUtils.escapeLikePattern(cleanKeyword);
        Sort sort = Sort.by(Sort.Order.asc("userId"));
        return PaginationUtils.fetchClampedPage(
                page, pageSize, sort,
                pageable -> userRepository.searchAdminUsers(pattern, pageable));
    }

    @Transactional
    public boolean toggleUserActive(Integer targetUserId, Integer currentAdminId) {
        if (targetUserId == null || targetUserId.equals(currentAdminId)) {
            throw new IllegalArgumentException("Không thể tự khóa tài khoản Quản trị đang đăng nhập.");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new UserNotFoundException("Không tìm thấy tài khoản người dùng."));
        boolean nextActive = !Boolean.TRUE.equals(user.getActive());
        if (!nextActive && Integer.valueOf(1).equals(user.getRole())
                && userRepository.countByRoleAndActiveTrue(1) <= 1) {
            throw new IllegalArgumentException("Không thể khóa Quản trị viên hoạt động cuối cùng.");
        }
        user.setActive(nextActive);
        userRepository.save(user);
        if (!nextActive) {
            expireActiveSessions(user.getUsername());
        }
        log.info("AdminId={} toggled userId={} active={}", currentAdminId, targetUserId, nextActive);
        return nextActive;
    }

    @Transactional
    public void updateUserRole(Integer targetUserId, Integer newRole, Integer currentAdminId) {
        if (newRole == null || (newRole != 0 && newRole != 1)) {
            throw new IllegalArgumentException("Vai trò người dùng không hợp lệ.");
        }
        if (targetUserId == null || (targetUserId.equals(currentAdminId) && newRole != 1)) {
            throw new IllegalArgumentException("Không thể tự hạ quyền tài khoản Quản trị đang đăng nhập.");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new UserNotFoundException("Không tìm thấy tài khoản người dùng."));
        if (Integer.valueOf(1).equals(user.getRole()) && newRole == 0
                && Boolean.TRUE.equals(user.getActive())
                && userRepository.countByRoleAndActiveTrue(1) <= 1) {
            throw new IllegalArgumentException("Không thể hạ quyền Quản trị viên hoạt động cuối cùng.");
        }
        user.setRole(newRole);
        userRepository.save(user);
        if (newRole == 0) {
            expireActiveSessions(user.getUsername());
        }
        log.info("AdminId={} changed role for userId={} to role={}", currentAdminId, targetUserId, newRole);
    }

    public void expireActiveSessions(String username) {
        expireActiveSessions(username, null);
    }

    public void expireActiveSessions(String username, String excludeSessionId) {
        if (username == null || sessionRegistry == null) {
            return;
        }
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails ud && username.equalsIgnoreCase(ud.getUsername())) {
                for (SessionInformation info : sessionRegistry.getAllSessions(principal, false)) {
                    if (excludeSessionId != null && excludeSessionId.equals(info.getSessionId())) {
                        continue;
                    }
                    info.expireNow();
                }
            }
        }
    }
}
