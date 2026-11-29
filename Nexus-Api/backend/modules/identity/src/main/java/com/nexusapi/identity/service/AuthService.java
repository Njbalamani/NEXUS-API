package com.nexusapi.identity.service;

import com.nexusapi.common.ApiException;
import com.nexusapi.common.Roles;
import com.nexusapi.common.enums.AccountStatus;
import com.nexusapi.common.enums.Role;
import com.nexusapi.identity.dto.*;
import com.nexusapi.persistence.entity.OAuthClient;
import com.nexusapi.persistence.entity.Organization;
import com.nexusapi.persistence.entity.UserAccount;
import com.nexusapi.persistence.repository.OAuthClientRepository;
import com.nexusapi.persistence.repository.UserRepository;
import com.nexusapi.platform.audit.AuditService;
import com.nexusapi.platform.config.CurrentUser;
import com.nexusapi.platform.crypto.KeyUtil;
import com.nexusapi.platform.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class AuthService {
    private final IdentityService identityService;
    private final UserRepository users;
    private final OAuthClientRepository clients;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final AuditService auditService;
    private final CurrentUser currentUser;
    private final long accessTokenMinutes;

    public AuthService(IdentityService identityService, UserRepository users, OAuthClientRepository clients,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtTokenService jwtTokenService, AuditService auditService, CurrentUser currentUser,
                       @Value("${nexus.security.jwt.access-minutes:15}") long accessTokenMinutes) {
        this.identityService = identityService;
        this.users = users;
        this.clients = clients;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.auditService = auditService;
        this.currentUser = currentUser;
        this.accessTokenMinutes = accessTokenMinutes;
    }

    public UserResponse register(RegisterRequest request) {
        Organization org = identityService.createOrganization(
                request.organizationName() == null || request.organizationName().isBlank()
                        ? request.fullName() + " Organization" : request.organizationName(),
                extractDomain(request.email()), "STARTER");
        UserAccount user = new UserAccount();
        user.setOrganization(org);
        user.setEmail(request.email().toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setRole(Role.OWNER);
        user.setStatus(AccountStatus.ACTIVE);
        UserAccount saved = users.save(user);
        auditService.log("USER_REGISTERED", "USER", saved.getId().toString(), saved.getEmail());
        return new UserResponse(saved.getId(), org.getId(), saved.getEmail(), saved.getFullName(),
                saved.getRole().name(), saved.getStatus().name(), saved.getCreatedAt());
    }

    public TokenResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().toLowerCase(Locale.ROOT), request.password()));
        UserAccount user = users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials"));
        auditService.log("USER_LOGGED_IN", "USER", user.getId().toString(), user.getEmail());
        return TokenResponse.of(jwtTokenService.generateAccessToken(user), jwtTokenService.generateRefreshToken(user),
                accessTokenMinutes * 60, user.getEmail(), user.getRole().name());
    }

    public TokenResponse refresh(String refreshToken) {
        Jwt jwt;
        try { jwt = jwtTokenService.decode(refreshToken); }
        catch (Exception e) { throw ApiException.unauthorized("Invalid refresh token"); }
        if (!jwtTokenService.isRefreshToken(jwt)) throw ApiException.unauthorized("Invalid refresh token type");
        String uid = jwt.getClaimAsString("uid");
        UserAccount user = users.findById(UUID.fromString(uid))
                .orElseThrow(() -> ApiException.unauthorized("User no longer exists"));
        if (user.getStatus() != AccountStatus.ACTIVE) throw ApiException.unauthorized("Account is not active");
        return TokenResponse.of(jwtTokenService.generateAccessToken(user), jwtTokenService.generateRefreshToken(user),
                accessTokenMinutes * 60, user.getEmail(), user.getRole().name());
    }

    public UserResponse me() {
        var principal = currentUser.required();
        UserAccount user = users.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return new UserResponse(user.getId(), user.getOrganization().getId(), user.getEmail(), user.getFullName(),
                user.getRole().name(), user.getStatus().name(), user.getCreatedAt());
    }

    public OAuthClientResponse createClient(OAuthClientRequest request) {
        var principal = currentUser.required();
        UUID orgId = request.organizationId() == null ? principal.organizationId() : request.organizationId();
        identityService.requireOrgAccess(orgId);
        Organization org = orgId.equals(principal.organizationId())
                ? users.findById(principal.userId()).orElseThrow().getOrganization()
                : identityService.findOrganization(orgId);
        String clientId = "nx_client_" + KeyUtil.generateOpaqueToken().substring(0, 16);
        String secret = KeyUtil.generateOpaqueToken();
        OAuthClient client = new OAuthClient();
        client.setOrganization(org);
        client.setClientId(clientId);
        client.setClientSecretHash(KeyUtil.sha256Hex(secret));
        client.setScopes(request.scopes() == null || request.scopes().isBlank() ? "api:read,api:write" : request.scopes());
        client.setEnabled(true);
        OAuthClient saved = clients.save(client);
        auditService.log("OAUTH_CLIENT_CREATED", "OAUTH_CLIENT", saved.getId().toString(), clientId);
        return new OAuthClientResponse(saved.getId(), clientId, secret, saved.getScopes(), saved.isEnabled(), saved.getCreatedAt());
    }

    public TokenResponse oauthToken(OAuthTokenRequest request) {
        String grant = request.grant_type() == null ? "" : request.grant_type();
        return switch (grant) {
            case "password" -> login(new LoginRequest(request.username(), request.password()));
            case "refresh_token" -> refresh(request.refresh_token());
            case "client_credentials" -> clientCredentials(request);
            default -> throw ApiException.badRequest("Unsupported grant_type");
        };
    }

    private TokenResponse clientCredentials(OAuthTokenRequest request) {
        OAuthClient client = clients.findByClientId(request.client_id())
                .orElseThrow(() -> ApiException.unauthorized("Invalid client credentials"));
        if (!client.isEnabled() || !KeyUtil.sha256Hex(request.client_secret() == null ? "" : request.client_secret()).equals(client.getClientSecretHash())) {
            throw ApiException.unauthorized("Invalid client credentials");
        }
        String token = jwtTokenService.generateClientAccessToken(client.getClientId(), client.getOrganization().getId(), client.getScopes());
        return new TokenResponse(token, null, "Bearer", accessTokenMinutes * 60,
                client.getScopes(), client.getClientId(), Roles.DEVELOPER);
    }

    private String extractDomain(String email) {
        int at = email.lastIndexOf('@');
        return at > 0 ? email.substring(at + 1) : null;
    }
}
