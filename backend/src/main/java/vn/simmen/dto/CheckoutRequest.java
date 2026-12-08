package vn.simmen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CheckoutRequest {

    @NotBlank(message = "Vui lòng nhập họ tên người nhận.")
    @Size(max = 100, message = "Họ tên người nhận tối đa 100 ký tự.")
    private String receiverName;

    @NotBlank(message = "Vui lòng nhập số điện thoại nhận hàng.")
    @Pattern(regexp = "^0\\d{8,10}$", message = "Số điện thoại phải bắt đầu bằng 0 và gồm 9–11 chữ số.")
    private String receiverPhone;

    @NotBlank(message = "Vui lòng nhập địa chỉ giao hàng.")
    @Size(max = 255, message = "Địa chỉ giao hàng tối đa 255 ký tự.")
    private String shippingAddress;

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự.")
    private String note;

    @Size(max = 30, message = "Mã giảm giá tối đa 30 ký tự.")
    private String voucherCode;

    @Pattern(regexp = "^(?i)(COD|VIETQR|VNPAY)$", message = "Phương thức thanh toán không hợp lệ.")
    private String paymentMethod = "COD";

    public CheckoutRequest() {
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
        this.receiverPhone = receiverPhone != null ? receiverPhone.trim() : null;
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

    public String getVoucherCode() {
        return voucherCode;
    }

    public void setVoucherCode(String voucherCode) {
        this.voucherCode = voucherCode;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod != null ? paymentMethod.trim() : null;
    }
}
