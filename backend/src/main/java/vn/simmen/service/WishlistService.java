package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.entity.Product;
import vn.simmen.entity.User;
import vn.simmen.entity.Wishlist;
import vn.simmen.repository.ProductRepository;
import vn.simmen.repository.UserRepository;
import vn.simmen.repository.WishlistRepository;
import vn.simmen.util.PaginationUtils;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public WishlistService(WishlistRepository wishlistRepository,
                           ProductRepository productRepository,
                           UserRepository userRepository) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<Wishlist> getUserWishlist(Integer userId, int page, int size) {
        if (userId == null) {
            return Page.empty();
        }
        int safeSize = Math.max(1, Math.min(size, 48));
        return PaginationUtils.fetchClampedPage(
                page, safeSize, null,
                pageable -> wishlistRepository.findByUser_UserIdOrderByCreatedAtDesc(userId, pageable));
    }

    @Transactional(readOnly = true)
    public Set<Integer> getWishlistProductIds(Integer userId) {
        if (userId == null) {
            return Set.of();
        }
        return new HashSet<>(wishlistRepository.findProductIdsByUserId(userId));
    }

    @Transactional
    public boolean toggleWishlist(Integer userId, Integer productId) {
        if (userId == null || productId == null) {
            throw new IllegalArgumentException("Thông tin yêu cầu không hợp lệ.");
        }
        Optional<Wishlist> existing = wishlistRepository.findByUser_UserIdAndProduct_ProductId(userId, productId);
        if (existing.isPresent()) {
            wishlistRepository.delete(existing.get());
            return false;
        }
        Product product = productRepository.findByProductIdAndActiveTrue(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại hoặc đã ngừng bán."));
        User user = userRepository.getReferenceById(userId);

        Wishlist entry = new Wishlist();
        entry.setUser(user);
        entry.setProduct(product);
        entry.setCreatedAt(LocalDateTime.now());
        wishlistRepository.save(entry);
        return true;
    }

    @Transactional
    public void removeFromWishlist(Integer userId, Integer productId) {
        if (userId != null && productId != null) {
            wishlistRepository.deleteByUser_UserIdAndProduct_ProductId(userId, productId);
        }
    }
}
