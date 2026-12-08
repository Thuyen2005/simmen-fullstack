package vn.simmen.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "simmen.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalDiskStorageService implements StorageService {

    private final Path uploadRoot;

    public LocalDiskStorageService(@Value("${simmen.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String storeBytes(String safeFilename, byte[] content, String contentType) throws IOException {
        if (safeFilename == null || safeFilename.isBlank()
                || safeFilename.contains("..") || safeFilename.contains("/") || safeFilename.contains("\\")) {
            throw new IllegalArgumentException("Tên tệp không hợp lệ.");
        }
        Files.createDirectories(uploadRoot);
        Path target = uploadRoot.resolve(safeFilename).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Đường dẫn lưu tệp không hợp lệ.");
        }
        Files.write(target, content);
        return "uploads/" + safeFilename;
    }

    @Override
    public void deleteIfManaged(String storedPath) {
        if (storedPath == null || !storedPath.startsWith("uploads/")) {
            return;
        }
        String fileName = storedPath.substring("uploads/".length());
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return;
        }
        try {
            Path target = uploadRoot.resolve(fileName).normalize();
            if (target.startsWith(uploadRoot)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
        }
    }
}
