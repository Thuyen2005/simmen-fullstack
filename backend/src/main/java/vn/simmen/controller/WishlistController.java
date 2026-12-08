package vn.simmen.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.simmen.security.SimmenUserDetails;
import vn.simmen.service.WishlistService;
import vn.simmen.util.PaginationUtils;

@Controller
@RequestMapping("/wishlist")
public class WishlistController {

    private static final int WISHLIST_PAGE_SIZE = 12;

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public String viewWishlist(@AuthenticationPrincipal SimmenUserDetails principal,
                               @RequestParam(name = "page", required = false) String page,
                               Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        Page<vn.simmen.entity.Wishlist> wishlistPage = wishlistService
                .getUserWishlist(principal.getUserId(), PaginationUtils.parsePage(page), WISHLIST_PAGE_SIZE);
        model.addAttribute("wishlistPage", wishlistPage);
        model.addAttribute("wishlistItems", wishlistPage.getContent());
        model.addAttribute("currentPage", wishlistPage.getNumber() + 1);
        model.addAttribute("totalPages", Math.max(1, wishlistPage.getTotalPages()));
        model.addAttribute("pageTitle", "Sản phẩm yêu thích - SIMMEN");
        return "wishlist";
    }

    @PostMapping("/remove")
    public String removeItem(@AuthenticationPrincipal SimmenUserDetails principal,
                             @RequestParam("productId") Integer productId) {
        if (principal == null) {
            return "redirect:/login";
        }
        wishlistService.removeFromWishlist(principal.getUserId(), productId);
        return "redirect:/wishlist?msg=removed";
    }
}
