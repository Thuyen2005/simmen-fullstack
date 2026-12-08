package vn.simmen.model;

import java.io.Serializable;

public class CartItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer productId;
    private Integer variantId;
    private String sku;
    private String productName;
    private String image;
    private String size;
    private String colorName;
    private String itemKey;
    private long price;
    private int quantity;
    private int stock;

    public CartItem() {
    }

    public CartItem(Integer productId, String productName, String image, String size,
                    long price, int quantity, int stock) {
        this.productId = productId;
        this.productName = productName;
        this.image = image;
        this.size = size;
        this.price = price;
        this.quantity = quantity;
        this.stock = stock;
    }

    public CartItem(Integer productId, Integer variantId, String sku, String productName, String image,
                    String size, String colorName, String itemKey, long price, int quantity, int stock) {
        this.productId = productId;
        this.variantId = variantId;
        this.sku = sku;
        this.productName = productName;
        this.image = image;
        this.size = size;
        this.colorName = colorName;
        this.itemKey = itemKey;
        this.price = price;
        this.quantity = quantity;
        this.stock = stock;
    }

    public String getKey() {
        if (itemKey != null && !itemKey.isBlank()) {
            return itemKey;
        }
        return productId + "_" + (size != null ? size.trim().toUpperCase() : "M");
    }

    public long getSubTotal() {
        return price * (long) quantity;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public Integer getVariantId() {
        return variantId;
    }

    public void setVariantId(Integer variantId) {
        this.variantId = variantId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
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

    public void setItemKey(String itemKey) {
        this.itemKey = itemKey;
    }

    public long getPrice() {
        return price;
    }

    public void setPrice(long price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }
}
