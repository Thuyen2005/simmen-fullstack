package vn.simmen.service;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");

    private final StorageService storageService;

    @Autowired
    public FileStorageService(StorageService storageService) {
        this.storageService = storageService;
    }

    public FileStorageService(@Value("${simmen.upload.dir:uploads}") String uploadDir) {
        this.storageService = new LocalDiskStorageService(uploadDir);
    }

    public static class InvalidUploadException extends RuntimeException {
        public InvalidUploadException(String message) {
            super(message);
        }
    }

    public String storeProductImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidUploadException("Vui lòng chọn tệp hình ảnh.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new InvalidUploadException("Kích thước ảnh tối đa cho phép là 5MB.");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new InvalidUploadException("Tên tệp ảnh không hợp lệ.");
        }
        if (originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw new InvalidUploadException("Tên tệp chứa ký tự không hợp lệ.");
        }

        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex < 0) {
            throw new InvalidUploadException("Định dạng ảnh phải là JPG, JPEG, PNG hoặc WEBP.");
        }
        String ext = originalName.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new InvalidUploadException("Chỉ chấp nhận ảnh .jpg, .jpeg, .png hoặc .webp.");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new InvalidUploadException("Không thể đọc dữ liệu tệp tải lên.");
        }

        if (!matchesImageMagicBytes(ext, content, content.length)) {
            throw new InvalidUploadException("Nội dung tệp không phải ảnh hợp lệ (JPG/PNG/WEBP).");
        }

        try {
            String safeFileName = UUID.randomUUID() + ext;
            String contentType = switch (ext) {
                case ".png" -> "image/png";
                case ".webp" -> "image/webp";
                default -> "image/jpeg";
            };
            return storageService.storeBytes(safeFileName, content, contentType);
        } catch (IllegalArgumentException | IOException e) {
            throw new InvalidUploadException("Lỗi lưu tệp hình ảnh lên máy chủ.");
        }
    }

    public void deleteIfManaged(String storedPath) {
        storageService.deleteIfManaged(storedPath);
    }

    private boolean matchesImageMagicBytes(String ext, byte[] h, int len) {
        if (len < 3) {
            return false;
        }
        return switch (ext) {
            case ".jpg", ".jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case ".png" -> len >= 8
                    && (h[0] & 0xFF) == 0x89
                    && h[1] == 0x50
                    && h[2] == 0x4E
                    && h[3] == 0x47
                    && (h[4] & 0xFF) == 0x0D
                    && (h[5] & 0xFF) == 0x0A
                    && (h[6] & 0xFF) == 0x1A
                    && (h[7] & 0xFF) == 0x0A;
            case ".webp" -> len >= 12
                    && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }
}
