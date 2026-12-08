package vn.simmen.service;

import java.io.IOException;

public interface StorageService {

    String storeBytes(String safeFilename, byte[] content, String contentType) throws IOException;

    void deleteIfManaged(String storedPath);
}
