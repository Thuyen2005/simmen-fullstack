package vn.simmen.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "View_OrderDetails")
public class OrderViewItem {

    @Id
    @Column(name = "detailId", insertable = false, updatable = false)
    private Integer detailId;

    @Column(name = "orderId", insertable = false, updatable = false)
    private Integer orderId;

    @Column(name = "userId", insertable = false, updatable = false)
    private Integer userId;

    @Column(name = "username", insertable = false, updatable = false)
    private String username;

    @Column(name = "accountName", insertable = false, updatable = false)
    private String accountName;

    @Column(name = "orderDate", insertable = false, updatable = false)
    private LocalDateTime orderDate;

    @Column(name = "receiverName", insertable = false, updatable = false)
    private String receiverName;

    @Column(name = "receiverPhone", insertable = false, updatable = false)
    private String receiverPhone;

    @Column(name = "shippingAddress", insertable = false, updatable = false)
    private String shippingAddress;

    @Column(name = "note", insertable = false, updatable = false)
    private String note;

    @Column(name = "paymentMethod", insertable = false, updatable = false)
    private String paymentMethod;

    @Column(name = "status", insertable = false, updatable = false)
    private Integer status;

    @Column(name = "totalAmount", insertable = false, updatable = false)
    private Long totalAmount;

    @Column(name = "productId", insertable = false, updatable = false)
    private Integer productId;

    @Column(name = "productName", insertable = false, updatable = false)
    private String productName;

    @Column(name = "image", insertable = false, updatable = false)
    private String image;

    @Column(name = "size", insertable = false, updatable = false)
    private String size;

    @Column(name = "variantId", insertable = false, updatable = false)
    private Integer variantId;

    @Column(name = "colorName", insertable = false, updatable = false)
    private String colorName;

    @Column(name = "sku", insertable = false, updatable = false)
    private String sku;

    @Column(name = "quantity", insertable = false, updatable = false)
    private Integer quantity;

    @Column(name = "unitPrice", insertable = false, updatable = false)
    private Long unitPrice;

    @Column(name = "subTotal", insertable = false, updatable = false)
    private Long subTotal;

    protected OrderViewItem() {
    }

    public Integer getDetailId() {
        return detailId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public Integer getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getAccountName() {
        return accountName;
    }

    public LocalDateTime getOrderDate() {
        return orderDate;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public String getNote() {
        return note;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public Integer getStatus() {
        return status;
    }

    public Long getTotalAmount() {
        return totalAmount;
    }

    public Integer getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getImage() {
        return image;
    }

    public String getSize() {
        return size;
    }

    public Integer getVariantId() {
        return variantId;
    }

    public String getColorName() {
        return colorName;
    }

    public String getSku() {
        return sku;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public Long getUnitPrice() {
        return unitPrice;
    }

    public Long getSubTotal() {
        return subTotal;
    }
}
