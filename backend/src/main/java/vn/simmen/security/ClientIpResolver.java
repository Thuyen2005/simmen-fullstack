package vn.simmen.security;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves the effective client IP address while validating trusted reverse proxies by CIDR.
 */
@Component
public class ClientIpResolver {

    private final boolean trustForwardedFor;
    private final List<CidrBlock> trustedProxyCidrs;

    @Autowired
    public ClientIpResolver(
            @Value("${simmen.ratelimit.trust-forwarded-for:false}") boolean trustForwardedFor,
            @Value("${simmen.ratelimit.trusted-proxies:127.0.0.1,::1,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16}") String trustedProxiesRaw) {
        this(trustForwardedFor, parseProxySet(trustedProxiesRaw));
    }

    public ClientIpResolver(boolean trustForwardedFor, Set<String> trustedProxies) {
        this.trustForwardedFor = trustForwardedFor;
        this.trustedProxyCidrs = parseCidrs(trustedProxies);
    }

    public String extractClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr() != null ? request.getRemoteAddr().trim() : "unknown";
        if (!trustForwardedFor || !isTrustedProxy(remoteAddr)) {
            return remoteAddr;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded == null || forwarded.isBlank()) {
            return remoteAddr;
        }
        String[] hops = forwarded.split(",");
        for (int i = hops.length - 1; i >= 0; i--) {
            String candidate = hops[i].trim();
            if (!candidate.isEmpty() && !isTrustedProxy(candidate)) {
                return candidate;
            }
        }
        String first = hops[0].trim();
        return first.isEmpty() ? remoteAddr : first;
    }

    private boolean isTrustedProxy(String ip) {
        for (CidrBlock cidr : trustedProxyCidrs) {
            if (cidr.matches(ip)) {
                return true;
            }
        }
        return false;
    }

    public static Set<String> parseProxySet(String rawProxies) {
        return Arrays.stream((rawProxies != null ? rawProxies : "").split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private static List<CidrBlock> parseCidrs(Set<String> rawCidrs) {
        if (rawCidrs == null || rawCidrs.isEmpty()) {
            return List.of();
        }
        List<CidrBlock> result = new ArrayList<>();
        for (String raw : rawCidrs) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                String trimmed = raw.trim();
                int slash = trimmed.indexOf('/');
                String ipPart = slash >= 0 ? trimmed.substring(0, slash) : trimmed;
                byte[] addr = InetAddress.getByName(ipPart).getAddress();
                int prefix = slash >= 0 ? Integer.parseInt(trimmed.substring(slash + 1)) : addr.length * 8;
                prefix = Math.max(0, Math.min(prefix, addr.length * 8));
                result.add(new CidrBlock(addr, prefix));
            } catch (Exception ignored) {
            }
        }
        return List.copyOf(result);
    }

    private record CidrBlock(byte[] networkBytes, int prefixBits) {
        boolean matches(String ipRaw) {
            if (ipRaw == null || ipRaw.isBlank()) {
                return false;
            }
            try {
                byte[] addr = InetAddress.getByName(ipRaw.trim()).getAddress();
                if (addr.length != networkBytes.length) {
                    return false;
                }
                int fullBytes = prefixBits / 8;
                int remBits = prefixBits % 8;
                for (int i = 0; i < fullBytes; i++) {
                    if (addr[i] != networkBytes[i]) {
                        return false;
                    }
                }
                if (remBits > 0) {
                    int mask = (0xFF << (8 - remBits)) & 0xFF;
                    return (addr[fullBytes] & mask) == (networkBytes[fullBytes] & mask);
                }
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }
}
