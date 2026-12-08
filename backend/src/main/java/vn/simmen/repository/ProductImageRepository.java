package vn.simmen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.simmen.entity.ProductImage;

public interface ProductImageRepository extends JpaRepository<ProductImage, Integer> {

    List<ProductImage> findByProduct_ProductIdOrderByIsPrimaryDescSortOrderAscImageIdAsc(Integer productId);

    boolean existsByImageUrl(String imageUrl);
}
