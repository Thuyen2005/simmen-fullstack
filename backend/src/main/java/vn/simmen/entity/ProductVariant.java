package vn.simmen.entity;

import org.hibernate.Hibernate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "ProductVariants")
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "variantId")
    private Integer variantId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "productId", nullable = false)
    private Product product;

    @Column(name = "sku", nullable = false, length = 50, unique = true)
    private String sku;

    @Column(name = "size", nullable = false, length = 10)
    private String size;

    @Column(name = "colorName", nullable = false, length = 40)
    private String colorName = "Mặc định";

    @Column(name = "colorHex", nullable = false, length = 7)
    private String colorHex = "#141216";

    @Column(name = "stock", nullable = false)
    private Integer stock = 0;

    @Column(name = "priceOverride")
    private Long priceOverride;

    @Column(name = "active", nullable = false)
    private Boolean active = Boolean.TRUE;

    public ProductVariant() {
    }

    @Transient
    public long getEffectivePrice() {
        return getEffectivePrice(null);
    }

    @Transient
    public long getEffectivePrice(Product fallbackProduct) {
        if (priceOverride != null && priceOverride >= 0L) {
            return priceOverride;
        }
        if (product != null && Hibernate.isInitialized(product) && product.getPrice() != null) {
            return product.getPrice();
        }
        if (fallbackProduct != null && fallbackProduct.getPrice() != null) {
            return fallbackProduct.getPrice();
        }
        throw new IllegalStateException(
                "ProductVariant(id=" + variantId + ") missing initialized product price; pass fallbackProduct or fetch product via @EntityGraph.");
    }

    public Integer getVariantId() {
        return variantId;
    }

    public void setVariantId(Integer variantId) {
        this.variantId = variantId;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColorName() {
        return colorName;
    }

    public void setColorName(String colorName) {
        this.colorName = colorName;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Long getPriceOverride() {
        return priceOverride;
    }

    public void setPriceOverride(Long priceOverride) {
        this.priceOverride = priceOverride;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
