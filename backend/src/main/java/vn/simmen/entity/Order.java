package vn.simmen.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "Orders")
public class Order {

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_SHIPPING = 1;
    public static final int STATUS_COMPLETED = 2;
    public static final int STATUS_CANCELLED = 3;

    public static final String PAYMENT_UNPAID = "UNPAID";
    public static final String PAYMENT_PENDING = "PENDING";
    public static final String PAYMENT_PAID = "PAID";
    public static final String PAYMENT_FAILED = "FAILED";
    public static final String PAYMENT_EXPIRED = "EXPIRED";
    public static final String PAYMENT_CANCELLED = "CANCELLED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "orderId")
    private Integer orderId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId", nullable = false)
    private User user;

    @Column(name = "orderDate", nullable = false)
    private LocalDateTime orderDate;

    @Column(name = "receiverName", nullable = false, length = 100)
    private String receiverName;

    @Column(name = "receiverPhone", nullable = false, length = 15)
    private String receiverPhone;

    @Column(name = "shippingAddress", nullable = false, length = 255)
    private String shippingAddress;

    @Column(name = "note", length = 255)
    private String note;

    @Column(name = "shippingFee", nullable = false)
    private Long shippingFee = 0L;

    @Column(name = "discountAmount", nullable = false)
    private Long discountAmount = 0L;

    @Column(name = "voucherCode", length = 30)
    private String voucherCode;

    @Column(name = "totalAmount", nullable = false)
    private Long totalAmount;

    @Column(name = "paymentMethod", nullable = false, length = 30)
    private String paymentMethod;

    @Column(name = "paymentStatus", nullable = false, length = 20)
    private String paymentStatus = PAYMENT_UNPAID;

    @Column(name = "status", nullable = false)
    private Integer status;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderDetail> details = new ArrayList<>();

    public Order() {
    }

    public void addDetail(OrderDetail detail) {
        details.add(detail);
        detail.setOrder(this);
    }

    @Transient
    public String getStatusLabel() {
        if (status == null) {
            return "Không xác định";
        }
        return switch (status) {
            case STATUS_PENDING -> "Chờ xác nhận";
            case STATUS_SHIPPING -> "Đang giao";
            case STATUS_COMPLETED -> "Hoàn thành";
            case STATUS_CANCELLED -> "Đã hủy";
            default -> "Không xác định";
        };
    }

    @Transient
    public String getPaymentStatusLabel() {
        if (paymentStatus == null || PAYMENT_UNPAID.equals(paymentStatus)) {
            return "COD".equalsIgnoreCase(paymentMethod) ? "Thanh toán khi nhận" : "Chưa thanh toán";
        }
        return switch (paymentStatus) {
            case PAYMENT_PENDING -> "Chờ thanh toán";
            case PAYMENT_PAID -> "Đã thanh toán";
            case PAYMENT_FAILED -> "Thanh toán lỗi";
            case PAYMENT_EXPIRED -> "Hết hạn thanh toán";
            case PAYMENT_CANCELLED -> "Đã hủy thanh toán";
            default -> paymentStatus;
        };
    }

    @Transient
    public boolean isCancellable() {
        return status != null && status == STATUS_PENDING && !PAYMENT_PAID.equalsIgnoreCase(paymentStatus);
    }

    @Transient
    public int getTotalQuantity() {
        int sum = 0;
        if (details != null) {
            for (OrderDetail d : details) {
                if (d.getQuantity() != null) {
                    sum += d.getQuantity();
                }
            }
        }
        return sum;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LocalDateTime getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(LocalDateTime orderDate) {
        this.orderDate = orderDate;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Long getShippingFee() {
        return shippingFee;
    }

    public void setShippingFee(Long shippingFee) {
        this.shippingFee = shippingFee;
    }

    public Long getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(Long discountAmount) {
        this.discountAmount = discountAmount;
    }

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode;
    }

    public Long getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Long totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus != null ? paymentStatus : PAYMENT_UNPAID;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public List<OrderDetail> getDetails() {
        return details;
    }

    public void setDetails(List<OrderDetail> details) {
        this.details = details;
    }
}
