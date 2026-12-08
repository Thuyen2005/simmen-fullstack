package vn.simmen.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import vn.simmen.dto.CurrentUserView;
import vn.simmen.entity.Category;
import vn.simmen.model.ShoppingCart;
import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.AppBaseUrlResolver;
import vn.simmen.service.CartService;
import vn.simmen.service.CategoryService;
import vn.simmen.service.NotificationService;
import vn.simmen.service.WishlistService;
import vn.simmen.util.WebAssetUtils;

@ControllerAdvice
public class GlobalModelAttributes {

    public static final class AssetHelper {
        public String url(String imagePath) {
            return WebAssetUtils.resolveAssetSrc(imagePath);
        }
    }

    public static final class PagerHelper {
        /** Returns up to 5 consecutive 1-based page numbers around {@code currentPage}. */
        public List<Integer> window(int currentPage, int totalPages) {
            if (totalPages <= 1) {
                return List.of(1);
            }
            int safeCurrent = Math.max(1, Math.min(currentPage, totalPages));
            int start;
            int end;
            if (totalPages <= 7) {
                start = 1;
                end = totalPages;
            } else {
                start = Math.max(1, safeCurrent - 2);
                end = Math.min(totalPages, start + 4);
                start = Math.max(1, end - 4);
            }
            List<Integer> pages = new ArrayList<>();
            for (int i = start; i <= end; i++) {
                pages.add(i);
            }
            return List.copyOf(pages);
        }
    }

    private static final AssetHelper ASSET_HELPER = new AssetHelper();
    private static final PagerHelper PAGER_HELPER = new PagerHelper();

    private final CategoryService categoryService;
    private final CartService cartService;
    private final WishlistService wishlistService;
    private final NotificationService notificationService;
    private final AppBaseUrlResolver appBaseUrlResolver;

    public GlobalModelAttributes(CategoryService categoryService,
                                 CartService cartService,
                                 WishlistService wishlistService,
                                 NotificationService notificationService,
                                 AppBaseUrlResolver appBaseUrlResolver) {
        this.categoryService = categoryService;
        this.cartService = cartService;
        this.wishlistService = wishlistService;
        this.notificationService = notificationService;
        this.appBaseUrlResolver = appBaseUrlResolver;
    }

    @ModelAttribute("assets")
    public AssetHelper populateAssets() {
        return ASSET_HELPER;
    }

    @ModelAttribute("pager")
    public PagerHelper populatePager() {
        return PAGER_HELPER;
    }

    @ModelAttribute("csrfExpired")
    public boolean populateCsrfExpired(HttpServletRequest request) {
        return request != null && Boolean.TRUE.equals(request.getAttribute("csrfExpired"));
    }

    @ModelAttribute("canonicalUrl")
    public String populateCanonicalUrl(HttpServletRequest request) {
        if (request == null || isNonViewRequest(request) || !"GET".equalsIgnoreCase(request.getMethod())) {
            return null;
        }
        String uri = request.getRequestURI();
        String ctx = request.getContextPath() != null ? request.getContextPath() : "";
        String path = (uri != null && !ctx.isEmpty() && uri.startsWith(ctx))
                ? uri.substring(ctx.length())
                : (uri != null ? uri : "");
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        if ("/".equals(path)) {
            path = "/home";
        }
        if ("/products".equals(path)) {
            Integer cid = vn.simmen.util.PaginationUtils.parsePositiveInt(request.getParameter("cid"));
            if (cid != null) {
                path = path + "?cid=" + cid;
            }
        }
        return appBaseUrlResolver.resolve(request) + path;
    }

    @ModelAttribute("defaultOgImage")
    public String populateDefaultOgImage(HttpServletRequest request) {
        if (isNonViewRequest(request)) {
            return null;
        }
        return appBaseUrlResolver.resolve(request) + "/images_simmen/sp21.jpg";
    }

    @ModelAttribute("categories")
    public List<Category> populateCategories(HttpServletRequest request) {
        if (isNonViewRequest(request)) {
            return List.of();
        }
        return categoryService.getAllCategories();
    }

    @ModelAttribute("currentUser")
    public CurrentUserView populateCurrentUser(HttpServletRequest request) {
        if (isNonViewRequest(request)) {
            return null;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SimmenUserDetails details) {
            return new CurrentUserView(
                    details.getUserId(),
                    details.getUsername(),
                    details.getFullName(),
                    details.getRole());
        }
        return null;
    }

    @ModelAttribute("cartItemCount")
    public int populateCartItemCount(HttpServletRequest request) {
        if (isNonViewRequest(request)) {
            return 0;
        }
        HttpSession session = request.getSession(false);
        ShoppingCart cart = cartService.getCart(session, false);
        return cart.getTotalItems();
    }

    @ModelAttribute("wishlistProductIds")
    public Set<Integer> populateWishlistProductIds(HttpServletRequest request) {
        if (isNonViewRequest(request) || isAdminRequest(request) || isNonGetRequest(request)) {
            return Set.of();
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SimmenUserDetails details) {
            return wishlistService.getWishlistProductIds(details.getUserId());
        }
        return Set.of();
    }

    @ModelAttribute("unreadNotificationCount")
    public long populateUnreadNotificationCount(HttpServletRequest request) {
        if (isNonViewRequest(request) || isAdminRequest(request) || isNonGetRequest(request)) {
            return 0L;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SimmenUserDetails details) {
            return notificationService.getUnreadCount(details.getUserId());
        }
        return 0L;
    }

    @ModelAttribute
    public void ensureCsrfTokenBeforeRender(HttpServletRequest request) {
        if (isNonViewRequest(request)) {
            return;
        }
        CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (token != null) {
            token.getToken();
        }
    }

    private boolean isNonViewRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return false;
        }
        String ctx = request.getContextPath() != null ? request.getContextPath() : "";
        return uri.startsWith(ctx + "/api/")
                || uri.startsWith(ctx + "/captcha/")
                || uri.startsWith(ctx + "/actuator/")
                || uri.equals(ctx + "/robots.txt")
                || uri.equals(ctx + "/sitemap.xml");
    }

    private boolean isNonGetRequest(HttpServletRequest request) {
        String method = request != null ? request.getMethod() : null;
        return method != null && !"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method);
    }

    private boolean isAdminRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return false;
        }
        String ctx = request.getContextPath() != null ? request.getContextPath() : "";
        return uri.equals(ctx + "/admin") || uri.startsWith(ctx + "/admin/");
    }
}
