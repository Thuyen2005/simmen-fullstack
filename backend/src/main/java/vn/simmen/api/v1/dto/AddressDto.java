package vn.simmen.api.v1.dto;

import java.time.LocalDateTime;

import vn.simmen.entity.UserAddress;

public record AddressDto(
        Integer addressId,
        String label,
        String receiverName,
        String receiverPhone,
        String addressLine,
        boolean isDefault,
        LocalDateTime createdAt) {

    public static AddressDto from(UserAddress entity) {
        return new AddressDto(
                entity.getAddressId(),
                entity.getLabel(),
                entity.getReceiverName(),
                entity.getReceiverPhone(),
                entity.getAddressLine(),
                Boolean.TRUE.equals(entity.getIsDefault()),
                entity.getCreatedAt());
    }
}
