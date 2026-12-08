package vn.simmen.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.simmen.api.v1.common.ApiResourceNotFoundException;
import vn.simmen.api.v1.dto.AddressRequest;
import vn.simmen.entity.UserAddress;
import vn.simmen.repository.UserAddressRepository;
import vn.simmen.repository.UserRepository;

@Service
public class UserAddressService {

    public static final int MAX_ADDRESSES_PER_USER = 10;

    private final UserAddressRepository addressRepository;
    private final UserRepository userRepository;

    public UserAddressService(UserAddressRepository addressRepository,
                              UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserAddress> getAddresses(Integer userId) {
        if (userId == null) {
            return List.of();
        }
        return addressRepository.findByUser_UserIdOrderByIsDefaultDescAddressIdDesc(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    public UserAddress createAddress(Integer userId, AddressRequest req) {
        if (userId == null) {
            throw new IllegalArgumentException("Vui lòng đăng nhập.");
        }
        long existingCount = addressRepository.countByUser_UserId(userId);
        if (existingCount >= MAX_ADDRESSES_PER_USER) {
            throw new IllegalArgumentException(
                    "Bạn chỉ có thể lưu tối đa " + MAX_ADDRESSES_PER_USER + " địa chỉ giao hàng.");
        }
        boolean makeDefault = Boolean.TRUE.equals(req.isDefault()) || existingCount == 0L;
        if (makeDefault) {
            addressRepository.clearDefaultForUser(userId);
        }

        UserAddress entity = new UserAddress();
        entity.setUser(userRepository.getReferenceById(userId));
        entity.setLabel(normalizeLabel(req.label()));
        entity.setReceiverName(req.receiverName().trim());
        entity.setReceiverPhone(req.receiverPhone().trim());
        entity.setAddressLine(req.addressLine().trim());
        entity.setIsDefault(makeDefault);
        entity.setCreatedAt(LocalDateTime.now());
        return addressRepository.save(entity);
    }

    @Transactional(rollbackFor = Exception.class)
    public UserAddress updateAddress(Integer userId, Integer addressId, AddressRequest req) {
        UserAddress entity = addressRepository.findByAddressIdAndUser_UserId(addressId, userId)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy địa chỉ đã lưu."));

        if (Boolean.TRUE.equals(req.isDefault())) {
            addressRepository.clearDefaultForUser(userId);
            entity.setIsDefault(Boolean.TRUE);
        }
        entity.setLabel(normalizeLabel(req.label()));
        entity.setReceiverName(req.receiverName().trim());
        entity.setReceiverPhone(req.receiverPhone().trim());
        entity.setAddressLine(req.addressLine().trim());
        return addressRepository.save(entity);
    }

    @Transactional(rollbackFor = Exception.class)
    public UserAddress setDefault(Integer userId, Integer addressId) {
        UserAddress entity = addressRepository.findByAddressIdAndUser_UserId(addressId, userId)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy địa chỉ đã lưu."));
        addressRepository.clearDefaultForUser(userId);
        entity.setIsDefault(Boolean.TRUE);
        return addressRepository.save(entity);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteAddress(Integer userId, Integer addressId) {
        UserAddress entity = addressRepository.findByAddressIdAndUser_UserId(addressId, userId)
                .orElseThrow(() -> new ApiResourceNotFoundException("Không tìm thấy địa chỉ đã lưu."));
        boolean wasDefault = Boolean.TRUE.equals(entity.getIsDefault());
        addressRepository.delete(entity);
        addressRepository.flush();

        if (wasDefault) {
            List<UserAddress> remaining = addressRepository.findByUser_UserIdOrderByIsDefaultDescAddressIdDesc(userId);
            if (!remaining.isEmpty()) {
                UserAddress nextDefault = remaining.get(0);
                nextDefault.setIsDefault(Boolean.TRUE);
                addressRepository.save(nextDefault);
            }
        }
    }

    private String normalizeLabel(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Nhà riêng";
        }
        String clean = raw.trim();
        return clean.length() > 50 ? clean.substring(0, 50) : clean;
    }
}
