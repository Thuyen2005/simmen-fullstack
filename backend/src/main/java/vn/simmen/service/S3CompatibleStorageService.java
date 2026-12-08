package vn.simmen.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.TreeMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
@ConditionalOnProperty(name = "simmen.storage.provider", havingValue = "s3")
public class S3CompatibleStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(S3CompatibleStorageService.class);
    private static final DateTimeFormatter AMZ_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter DATE_STAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd")
            .withZone(ZoneOffset.UTC);

    private final String endpoint;
    private final String region;
    private final String bucket;
    private final String accessKey;
    private final String secretKey;
    private final String publicBaseUrl;
    private final HttpClient httpClient;

    public S3CompatibleStorageService(
            @Value("${simmen.storage.s3.endpoint:}") String endpoint,
            @Value("${simmen.storage.s3.region:auto}") String region,
            @Value("${simmen.storage.s3.bucket:simmen-media}") String bucket,
            @Value("${simmen.storage.s3.access-key:}") String accessKey,
            @Value("${simmen.storage.s3.secret-key:}") String secretKey,
            @Value("${simmen.storage.s3.public-base-url:}") String publicBaseUrl) {
        this.endpoint = trimTrailingSlash(endpoint);
        this.region = (region == null || region.isBlank()) ? "auto" : region.trim();
        this.bucket = (bucket == null || bucket.isBlank()) ? "simmen-media" : bucket.trim();
        this.accessKey = accessKey != null ? accessKey.trim() : "";
        this.secretKey = secretKey != null ? secretKey.trim() : "";
        this.publicBaseUrl = trimTrailingSlash(publicBaseUrl);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @PostConstruct
    public void validateConfig() {
        if (endpoint.isBlank() || bucket.isBlank() || accessKey.isBlank() || secretKey.isBlank()) {
            throw new IllegalStateException(
                    "Thiếu cấu hình S3/R2 bắt buộc (endpoint, bucket, access-key, secret-key) khi simmen.storage.provider=s3.");
        }
    }

    @Override
    public String storeBytes(String safeFilename, byte[] content, String contentType) throws IOException {
        if (endpoint.isBlank() || accessKey.isBlank() || secretKey.isBlank()) {
            throw new IllegalStateException("Chưa cấu hình endpoint/access-key/secret-key cho S3/R2 storage.");
        }
        String key = "products/" + safeFilename;
        URI targetUri = URI.create(endpoint + "/" + bucket + "/" + key);
        String resolvedContentType = (contentType == null || contentType.isBlank())
                ? "application/octet-stream" : contentType;

        Map<String, String> signedHeaders = signRequest(
                "PUT", targetUri, resolvedContentType, content, Instant.now());

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(targetUri)
                .timeout(Duration.ofSeconds(20))
                .PUT(HttpRequest.BodyPublishers.ofByteArray(content));
        signedHeaders.forEach(reqBuilder::header);

        try {
            HttpResponse<String> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("S3/R2 upload failed HTTP " + response.statusCode() + ": " + response.body());
            }
            return buildPublicUrl(key);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("S3/R2 upload interrupted", e);
        }
    }

    @Override
    public void deleteIfManaged(String storedPath) {
        if (storedPath == null || storedPath.isBlank() || endpoint.isBlank() || accessKey.isBlank() || secretKey.isBlank()) {
            return;
        }
        String key = extractObjectKey(storedPath);
        if (key == null || key.isBlank()) {
            return;
        }
        try {
            URI targetUri = URI.create(endpoint + "/" + bucket + "/" + key);
            Map<String, String> signedHeaders = signRequest(
                    "DELETE", targetUri, null, new byte[0], Instant.now());
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(targetUri)
                    .timeout(Duration.ofSeconds(10))
                    .DELETE();
            signedHeaders.forEach(reqBuilder::header);
            HttpResponse<Void> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.discarding());
            int statusCode = response.statusCode();
            if (statusCode < 200 || (statusCode >= 300 && statusCode != 404)) {
                log.warn("Unexpected S3/R2 delete status={} path={}", statusCode, storedPath);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while deleting S3/R2 object path={}", storedPath);
        } catch (Exception ex) {
            log.warn("Could not delete S3/R2 object path={} reason={}", storedPath, ex.getMessage());
        }
    }

    public String buildPublicUrl(String objectKey) {
        if (!publicBaseUrl.isBlank()) {
            return publicBaseUrl + "/" + objectKey;
        }
        return endpoint + "/" + bucket + "/" + objectKey;
    }

    public Map<String, String> signRequest(String method, URI uri, String contentType, byte[] payload, Instant now) {
        String amzDate = AMZ_DATE_FMT.format(now);
        String dateStamp = DATE_STAMP_FMT.format(now);
        String payloadHash = sha256Hex(payload != null ? payload : new byte[0]);
        String host = uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");

        TreeMap<String, String> canonicalHeaders = new TreeMap<>();
        canonicalHeaders.put("host", host);
        canonicalHeaders.put("x-amz-content-sha256", payloadHash);
        canonicalHeaders.put("x-amz-date", amzDate);
        if (contentType != null && !contentType.isBlank()) {
            canonicalHeaders.put("content-type", contentType);
        }

        StringBuilder headerLines = new StringBuilder();
        StringBuilder signedHeadersList = new StringBuilder();
        for (Map.Entry<String, String> entry : canonicalHeaders.entrySet()) {
            headerLines.append(entry.getKey()).append(':').append(entry.getValue().trim()).append('\n');
            if (signedHeadersList.length() > 0) {
                signedHeadersList.append(';');
            }
            signedHeadersList.append(entry.getKey());
        }

        String canonicalPath = (uri.getRawPath() == null || uri.getRawPath().isEmpty()) ? "/" : uri.getRawPath();
        String canonicalRequest = method + "\n"
                + canonicalPath + "\n"
                + (uri.getRawQuery() != null ? uri.getRawQuery() : "") + "\n"
                + headerLines + "\n"
                + signedHeadersList + "\n"
                + payloadHash;

        String credentialScope = dateStamp + "/" + region + "/s3/aws4_request";
        String stringToSign = "AWS4-HMAC-SHA256\n"
                + amzDate + "\n"
                + credentialScope + "\n"
                + sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));

        byte[] kDate = hmacSha256(("AWS4" + secretKey).getBytes(StandardCharsets.UTF_8), dateStamp);
        byte[] kRegion = hmacSha256(kDate, region);
        byte[] kService = hmacSha256(kRegion, "s3");
        byte[] kSigning = hmacSha256(kService, "aws4_request");
        String signature = hex(hmacSha256(kSigning, stringToSign));

        String authorization = "AWS4-HMAC-SHA256 Credential=" + accessKey + "/" + credentialScope
                + ", SignedHeaders=" + signedHeadersList
                + ", Signature=" + signature;

        TreeMap<String, String> outHeaders = new TreeMap<>(canonicalHeaders);
        outHeaders.remove("host");
        outHeaders.put("Authorization", authorization);
        return outHeaders;
    }

    private String extractObjectKey(String storedPath) {
        if (!publicBaseUrl.isBlank() && storedPath.startsWith(publicBaseUrl + "/")) {
            return storedPath.substring(publicBaseUrl.length() + 1);
        }
        String prefix = endpoint + "/" + bucket + "/";
        if (storedPath.startsWith(prefix)) {
            return storedPath.substring(prefix.length());
        }
        return null;
    }

    private static String trimTrailingSlash(String val) {
        if (val == null || val.isBlank()) {
            return "";
        }
        String trimmed = val.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static byte[] hmacSha256(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot compute HMAC-SHA256", e);
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot compute SHA-256", e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }
}
