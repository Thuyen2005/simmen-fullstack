package vn.simmen.api.v1.admin;

import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import vn.simmen.api.v1.admin.dto.AdminUserDto;
import vn.simmen.api.v1.admin.dto.AdminUserRoleRequest;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.entity.User;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.UserService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/admin/users")
public class V1AdminUserController {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final UserService userService;

    public V1AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminUserDto>>> listUsers(
            @RequestParam(name = "q", required = false) String qParam,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        String cleanKeyword = PaginationUtils.clampKeyword(qParam, 100);
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_PAGE_SIZE)) : DEFAULT_PAGE_SIZE;

        Page<User> userPage = userService.searchUserEntitiesForAdmin(cleanKeyword, page, size);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(PageResponse.from(userPage, AdminUserDto::from)));
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<ApiResponse<Map<String, Object>>> toggleActive(
            @PathVariable("id") Integer id,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean nextActive = userService.toggleUserActive(id, principal.getUserId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(
                        nextActive ? "Đã mở khóa tài khoản." : "Đã khóa tài khoản và đăng xuất các phiên hiện tại.",
                        Map.of("userId", id, "active", nextActive)));
    }

    @PatchMapping("/{id}/role")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateRole(
            @PathVariable("id") Integer id,
            @Valid @RequestBody AdminUserRoleRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        userService.updateUserRole(id, request.role(), principal.getUserId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(
                        "Đã cập nhật vai trò người dùng.",
                        Map.of("userId", id, "role", request.role(), "roleName", request.role() == 1 ? "ADMIN" : "USER")));
    }
}
