package com.explorenext.auth.security;

import com.explorenext.auth.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigInteger;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Resolves client IP without trusting client-controlled proxy headers unless the
 * immediate peer is a configured trusted proxy (load balancer / ingress).
 */
@Component
@RequiredArgsConstructor
public class ClientIpResolver {

    private final AppProperties appProperties;

    public String resolve(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String remote = request.getRemoteAddr();
        AppProperties.TrustedProxyProperties trust = appProperties.getTrustedProxy();
        if (trust == null || !trust.isEnabled() || !isTrustedPeer(remote, trust.getTrustedProxies())) {
            return blankToUnknown(remote);
        }

        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            // Rightmost untrusted hop: walk from the right; skip trusted proxies.
            List<String> hops = Arrays.stream(forwarded.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .collect(Collectors.toCollection(ArrayList::new));
            for (int i = hops.size() - 1; i >= 0; i--) {
                String hop = hops.get(i);
                if (!isTrustedPeer(hop, trust.getTrustedProxies())) {
                    return hop;
                }
            }
            if (!hops.isEmpty()) {
                return hops.get(0);
            }
        }

        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return blankToUnknown(remote);
    }

    boolean isTrustedPeer(String ip, String trustedCsv) {
        if (ip == null || ip.isBlank() || trustedCsv == null || trustedCsv.isBlank()) {
            return false;
        }
        for (String entry : trustedCsv.split(",")) {
            String cidr = entry.trim();
            if (cidr.isEmpty()) {
                continue;
            }
            if (matchesCidr(ip, cidr)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesCidr(String ip, String cidrOrIp) {
        try {
            if (!cidrOrIp.contains("/")) {
                return InetAddress.getByName(ip).equals(InetAddress.getByName(cidrOrIp));
            }
            String[] parts = cidrOrIp.split("/", 2);
            InetAddress network = InetAddress.getByName(parts[0]);
            InetAddress address = InetAddress.getByName(ip);
            if (network.getAddress().length != address.getAddress().length) {
                return false;
            }
            int prefix = Integer.parseInt(parts[1]);
            BigInteger networkInt = new BigInteger(1, network.getAddress());
            BigInteger addressInt = new BigInteger(1, address.getAddress());
            BigInteger mask = BigInteger.ONE.shiftLeft(network.getAddress().length * 8 - prefix)
                    .subtract(BigInteger.ONE)
                    .not()
                    .and(BigInteger.ONE.shiftLeft(network.getAddress().length * 8).subtract(BigInteger.ONE));
            // Simpler: compare prefix bits
            int bits = network.getAddress().length * 8;
            BigInteger prefixMask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)
                    .shiftRight(bits - prefix)
                    .shiftLeft(bits - prefix);
            return networkInt.and(prefixMask).equals(addressInt.and(prefixMask));
        } catch (Exception e) {
            return false;
        }
    }

    private static String blankToUnknown(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
