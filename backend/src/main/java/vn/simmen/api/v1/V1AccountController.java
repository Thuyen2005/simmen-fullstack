package vn.simmen.api.v1;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.common.ApiResponse;
import vn.simmen.api.v1.common.PageResponse;
import vn.simmen.api.v1.dto.AddressDto;
import vn.simmen.api.v1.dto.AddressRequest;
import vn.simmen.api.v1.dto.AuthUserDto;
import vn.simmen.api.v1.dto.LoyaltyRedeemResponse;
import vn.simmen.api.v1.dto.LoyaltySummaryDto;
import vn.simmen.api.v1.dto.LoyaltyTransactionDto;
import vn.simmen.api.v1.dto.NotificationDto;
import vn.simmen.api.v1.dto.NotificationsResponse;
import vn.simmen.api.v1.dto.PublicVoucherDto;
import vn.simmen.dto.PasswordChangeRequest;
import vn.simmen.dto.ProfileUpdateRequest;
import vn.simmen.entity.Notification;
import vn.simmen.entity.User;
import vn.simmen.entity.UserAddress;
import vn.simmen.entity.Voucher;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.LoyaltyService;
import vn.simmen.service.NotificationService;
import vn.simmen.service.UserAddressService;
import vn.simmen.service.UserService;
import vn.simmen.util.PaginationUtils;

@RestController
@RequestMapping("/api/v1/account")
public class V1AccountController {

    private static final int DEFAULT_NOTIF_SIZE = 10;
    private static final int MAX_NOTIF_SIZE = 50;

    private final UserService userService;
    private final UserAddressService userAddressService;
    private final LoyaltyService loyaltyService;
    private final NotificationService notificationService;

    public V1AccountController(UserService userService,
                               UserAddressService userAddressService,
                               LoyaltyService loyaltyService,
                               NotificationService notificationService) {
        this.userService = userService;
        this.userAddressService = userAddressService;
        this.loyaltyService = loyaltyService;
        this.notificationService = notificationService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<AuthUserDto>> getProfile(
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User user = userService.findById(principal.getUserId())
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy tài khoản."));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(AuthUserDto.from(user)));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<AuthUserDto>> updateProfile(
            @Valid @RequestBody ProfileUpdateRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User updated = userService.updateProfile(principal.getUserId(), request);
        principal.setFullName(request.getFullName().trim());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Cập nhật thông tin cá nhân thành công.", AuthUserDto.from(updated)));
    }

    @PostMapping("/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody PasswordChangeRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal,
            HttpSession session) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String sessionId = session != null ? session.getId() : null;
        userService.changePassword(principal.getUserId(), request, sessionId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đổi mật khẩu thành công. Các phiên đăng nhập khác đã được đăng xuất.", null));
    }

    @GetMapping("/addresses")
    public ResponseEntity<ApiResponse<List<AddressDto>>> listAddresses(
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        List<AddressDto> items = userAddressService.getAddresses(principal.getUserId()).stream()
                .map(AddressDto::from)
                .toList();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(items));
    }

    @PostMapping("/addresses")
    public ResponseEntity<ApiResponse<AddressDto>> createAddress(
            @Valid @RequestBody AddressRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UserAddress created = userAddressService.createAddress(principal.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã thêm địa chỉ giao hàng.", AddressDto.from(created)));
    }

    @PutMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponse<AddressDto>> updateAddress(
            @PathVariable("addressId") Integer addressId,
            @Valid @RequestBody AddressRequest request,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UserAddress updated = userAddressService.updateAddress(principal.getUserId(), addressId, request);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã cập nhật địa chỉ giao hàng.", AddressDto.from(updated)));
    }

    @PatchMapping("/addresses/{addressId}/default")
    public ResponseEntity<ApiResponse<AddressDto>> setDefaultAddress(
            @PathVariable("addressId") Integer addressId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        UserAddress updated = userAddressService.setDefault(principal.getUserId(), addressId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã đặt làm địa chỉ mặc định.", AddressDto.from(updated)));
    }

    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @PathVariable("addressId") Integer addressId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        userAddressService.deleteAddress(principal.getUserId(), addressId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Đã xóa địa chỉ giao hàng.", null));
    }

    @GetMapping("/loyalty")
    public ResponseEntity<ApiResponse<LoyaltySummaryDto>> getLoyaltySummary(
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User user = userService.findById(principal.getUserId())
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy tài khoản."));
        int points = user.getLoyaltyPoints();
        List<LoyaltyTransactionDto> txs = loyaltyService.getHistory(principal.getUserId()).stream()
                .map(LoyaltyTransactionDto::from)
                .toList();

        LoyaltySummaryDto dto = new LoyaltySummaryDto(
                points,
                AuthUserDto.resolveTier(points),
                LoyaltyService.POINTS_TO_REDEEM_VOUCHER,
                LoyaltyService.REDEEM_VOUCHER_AMOUNT,
                LoyaltyService.REDEEM_VOUCHER_MIN_ORDER,
                points >= LoyaltyService.POINTS_TO_REDEEM_VOUCHER,
                txs);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(dto));
    }

    @PostMapping("/loyalty/redeem")
    public ResponseEntity<ApiResponse<LoyaltyRedeemResponse>> redeemVoucher(
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Voucher voucher = loyaltyService.redeemPointsForVoucher(principal.getUserId());
        User updated = userService.findById(principal.getUserId())
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy tài khoản."));
        int remaining = updated.getLoyaltyPoints();
        String msg = "Đổi thành công voucher " + voucher.getCode() + " trị giá 50.000đ!";

        LoyaltyRedeemResponse dto = new LoyaltyRedeemResponse(
                PublicVoucherDto.from(voucher),
                remaining,
                AuthUserDto.resolveTier(remaining),
                msg);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(msg, dto));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<NotificationsResponse>> getNotifications(
            @AuthenticationPrincipal SimmenUserDetails principal,
            @RequestParam(name = "unreadOnly", defaultValue = "false") boolean unreadOnly,
            @RequestParam(name = "page", required = false, defaultValue = "1") String pageParam,
            @RequestParam(name = "pageSize", required = false) String pageSizeParam) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        int page = PaginationUtils.parsePage(pageParam);
        Integer parsedSize = PaginationUtils.parsePositiveInt(pageSizeParam);
        int size = parsedSize != null ? Math.max(1, Math.min(parsedSize, MAX_NOTIF_SIZE)) : DEFAULT_NOTIF_SIZE;

        Page<Notification> notifPage = notificationService.getUserNotifications(
                principal.getUserId(), unreadOnly, page, size);
        long unreadCount = notificationService.getUnreadCount(principal.getUserId());
        PageResponse<NotificationDto> mapped = PageResponse.from(notifPage, NotificationDto::from);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(new NotificationsResponse(mapped, unreadCount)));
    }

    @PostMapping("/notifications/{notificationId}/read")
    public ResponseEntity<ApiResponse<Map<String, Object>>> markNotificationRead(
            @PathVariable("notificationId") Integer notificationId,
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        boolean updated = notificationService.markAsRead(notificationId, principal.getUserId());
        long unreadCount = notificationService.getUnreadCount(principal.getUserId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(Map.of("updated", updated, "unreadCount", unreadCount)));
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<ApiResponse<Map<String, Object>>> markAllNotificationsRead(
            @AuthenticationPrincipal SimmenUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        int count = notificationService.markAllAsRead(principal.getUserId());
        long unreadCount = notificationService.getUnreadCount(principal.getUserId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(
                        "Đã đánh dấu đã đọc " + count + " thông báo.",
                        Map.of("updatedCount", count, "unreadCount", unreadCount)));
    }
}
