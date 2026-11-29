package com.nexusapi.platform.security;

import com.nexusapi.common.AuthenticatedUser;
import com.nexusapi.common.Roles;
import com.nexusapi.persistence.entity.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class JwtTokenService {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final String issuer;
    private final long accessTokenMinutes;
    private final long refreshTokenDays;

    public JwtTokenService(JwtEncoder encoder, JwtDecoder decoder,
                           @Value("${nexus.security.jwt.issuer:NEXUSAPI}") String issuer,
                           @Value("${nexus.security.jwt.access-minutes:15}") long accessTokenMinutes,
                           @Value("${nexus.security.jwt.refresh-days:7}") long refreshTokenDays) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.issuer = issuer;
        this.accessTokenMinutes = accessTokenMinutes;
        this.refreshTokenDays = refreshTokenDays;
    }

    public String generateAccessToken(UserAccount user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer).subject(user.getEmail()).issuedAt(now)
                .expiresAt(now.plusSeconds(accessTokenMinutes * 60))
                .claim("type", "access")
                .claim("uid", user.getId().toString())
                .claim("org", user.getOrganization().getId().toString())
                .claim("roles", user.getRole().name())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public String generateClientAccessToken(String clientId, java.util.UUID organizationId, String scopes) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer).subject(clientId).issuedAt(now)
                .expiresAt(now.plusSeconds(accessTokenMinutes * 60))
                .claim("type", "access")
                .claim("cid", clientId)
                .claim("org", organizationId.toString())
                .claim("roles", "DEVELOPER")
                .claim("scopes", scopes)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public String generateRefreshToken(UserAccount user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer).subject(user.getEmail()).issuedAt(now)
                .expiresAt(now.plusSeconds(refreshTokenDays * 86400))
                .claim("type", "refresh")
                .claim("uid", user.getId().toString())
                .claim("org", user.getOrganization().getId().toString())
                .claim("roles", user.getRole().name())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public Jwt decode(String token) {
        return decoder.decode(token);
    }

    public boolean isRefreshToken(Jwt jwt) {
        return "refresh".equals(jwt.getClaimAsString("type"));
    }

    public AuthenticatedUser principal(Jwt jwt) {
        Set<String> roles = claimList(jwt, "roles").stream().map(r -> r.startsWith("ROLE_") ? r : "ROLE_" + r).collect(Collectors.toSet());
        String userId = jwt.getClaimAsString("uid");
        String orgId = jwt.getClaimAsString("org");
        return new AuthenticatedUser(userId == null ? null : java.util.UUID.fromString(userId),
                orgId == null ? null : java.util.UUID.fromString(orgId), jwt.getSubject(), roles);
    }

    public List<String> claimList(Jwt jwt, String name) {
        Object value = jwt.getClaims().get(name);
        if (value == null) return List.of();
        if (value instanceof List<?> list) return list.stream().map(String::valueOf).toList();
        return Arrays.stream(String.valueOf(value).split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
