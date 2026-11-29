package com.hendisantika.oauth2.authorizationserver.service;

import com.hendisantika.oauth2.authorizationserver.dto.ClientForm;
import com.hendisantika.oauth2.authorizationserver.dto.ConsentView;
import com.hendisantika.oauth2.authorizationserver.utils.ClientSettingsKeys;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Created by IntelliJ IDEA.
 * Project : authorization-server
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 29/11/26
 * Time: 15.53
 */
@Service
public class ClientAdminService {

    public static final Set<String> SUPPORTED_GRANT_TYPES = Set.of(
            AuthorizationGrantType.CLIENT_CREDENTIALS.getValue(),
            AuthorizationGrantType.AUTHORIZATION_CODE.getValue(),
            AuthorizationGrantType.REFRESH_TOKEN.getValue());

    private final RegisteredClientRepository registeredClientRepository;
    private final JdbcOperations jdbcOperations;
    private final PasswordEncoder passwordEncoder;

    public ClientAdminService(RegisteredClientRepository registeredClientRepository,
                              JdbcOperations jdbcOperations,
                              PasswordEncoder passwordEncoder) {
        this.registeredClientRepository = registeredClientRepository;
        this.jdbcOperations = jdbcOperations;
        this.passwordEncoder = passwordEncoder;
    }

    public List<RegisteredClient> findAll() {
        return jdbcOperations.queryForList(
                        "SELECT client_id FROM oauth2_registered_client ORDER BY client_id", String.class)
                .stream()
                .map(registeredClientRepository::findByClientId)
                .filter(Objects::nonNull)
                .toList();
    }

    public RegisteredClient findByClientId(String clientId) {
        return registeredClientRepository.findByClientId(clientId);
    }

    public ClientForm toForm(RegisteredClient client) {
        ClientForm form = new ClientForm();
        form.setNewClient(false);
        form.setClientId(client.getClientId());
        form.setRedirectUris(ClientSettingsKeys.join(client.getRedirectUris()));
        form.setScopes(ClientSettingsKeys.join(client.getScopes()));
        form.setAuthorities(ClientSettingsKeys.join(ClientSettingsKeys.authorities(client)));
        form.setResourceIds(ClientSettingsKeys.join(ClientSettingsKeys.resourceIds(client)));
        form.setGrantTypes(client.getAuthorizationGrantTypes().stream()
                .map(AuthorizationGrantType::getValue)
                .toList());
        form.setAccessTokenValiditySeconds(client.getTokenSettings().getAccessTokenTimeToLive().toSeconds());
        form.setRefreshTokenValiditySeconds(client.getTokenSettings().getRefreshTokenTimeToLive().toSeconds());
        return form;
    }

    /**
     * Creates a new client or updates an existing one. The secret is only changed when provided.
     *
     * @throws IllegalArgumentException when the submitted client is invalid
     */
    @Transactional
    public RegisteredClient save(ClientForm form) {
        if (!StringUtils.hasText(form.getClientId())) {
            throw new IllegalArgumentException("Client ID is required");
        }
        RegisteredClient existing = registeredClientRepository.findByClientId(form.getClientId().trim());
        if (form.isNewClient() && existing != null) {
            throw new IllegalArgumentException("Client '" + form.getClientId() + "' already exists");
        }
        if (!form.isNewClient() && existing == null) {
            throw new IllegalArgumentException("Client '" + form.getClientId() + "' does not exist");
        }

        List<String> grantTypes = new ArrayList<>(form.getGrantTypes() == null ? List.of() : form.getGrantTypes());
        grantTypes.retainAll(SUPPORTED_GRANT_TYPES);
        if (grantTypes.isEmpty()) {
            grantTypes.add(AuthorizationGrantType.AUTHORIZATION_CODE.getValue());
            grantTypes.add(AuthorizationGrantType.REFRESH_TOKEN.getValue());
        }

        RegisteredClient.Builder builder = existing != null
                ? RegisteredClient.withId(existing.getId()).clientIdIssuedAt(existing.getClientIdIssuedAt())
                : RegisteredClient.withId(UUID.randomUUID().toString());

        String clientSecret;
        if (StringUtils.hasText(form.getClientSecret())) {
            clientSecret = passwordEncoder.encode(form.getClientSecret());
        } else if (existing != null) {
            clientSecret = existing.getClientSecret();
        } else {
            throw new IllegalArgumentException("Client secret is required for a new client");
        }

        Duration accessTtl = Duration.ofSeconds(positiveOr(form.getAccessTokenValiditySeconds(), 7200));
        Duration refreshTtl = Duration.ofSeconds(positiveOr(form.getRefreshTokenValiditySeconds(), 3600));

        RegisteredClient client = builder
                .clientId(form.getClientId().trim())
                .clientName(form.getClientId().trim())
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantTypes(types -> grantTypes.forEach(value -> types.add(new AuthorizationGrantType(value))))
                .redirectUris(uris -> uris.addAll(ClientSettingsKeys.split(form.getRedirectUris())))
                .scopes(scopes -> scopes.addAll(ClientSettingsKeys.split(form.getScopes())))
                .clientSettings(ClientSettings.builder()
                        .requireAuthorizationConsent(true)
                        .setting(ClientSettingsKeys.AUTHORITIES,
                                ClientSettingsKeys.join(ClientSettingsKeys.split(form.getAuthorities())))
                        .setting(ClientSettingsKeys.RESOURCE_IDS,
                                ClientSettingsKeys.join(ClientSettingsKeys.split(form.getResourceIds())))
                        .build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenTimeToLive(accessTtl)
                        .refreshTokenTimeToLive(refreshTtl)
                        .build())
                .build();

        if (existing != null) {
            // Editing a client invalidates every issued token and consent.
            removeAuthorizations(existing.getId());
        }
        registeredClientRepository.save(client);
        return client;
    }

    @Transactional
    public void delete(String clientId) {
        RegisteredClient client = registeredClientRepository.findByClientId(clientId);
        if (client == null) {
            return;
        }
        removeAuthorizations(client.getId());
        jdbcOperations.update("DELETE FROM oauth2_registered_client WHERE id = ?", client.getId());
    }

    public List<ConsentView> findConsents(String principalName) {
        return jdbcOperations.query("""
                        SELECT c.registered_client_id, r.client_id, c.authorities
                        FROM oauth2_authorization_consent c
                        JOIN oauth2_registered_client r ON r.id = c.registered_client_id
                        WHERE c.principal_name = ?
                        ORDER BY r.client_id
                        """,
                (rs, rowNum) -> new ConsentView(
                        rs.getString("registered_client_id"),
                        rs.getString("client_id"),
                        rs.getString("authorities").replace("SCOPE_", "")),
                principalName);
    }

    /**
     * Revokes the consent of a user for a client and removes all tokens issued to that client for the user.
     */
    @Transactional
    public void revokeConsent(String registeredClientId, String principalName) {
        jdbcOperations.update(
                "DELETE FROM oauth2_authorization_consent WHERE registered_client_id = ? AND principal_name = ?",
                registeredClientId, principalName);
        jdbcOperations.update(
                "DELETE FROM oauth2_authorization WHERE registered_client_id = ? AND principal_name = ?",
                registeredClientId, principalName);
    }

    private void removeAuthorizations(String registeredClientId) {
        jdbcOperations.update("DELETE FROM oauth2_authorization_consent WHERE registered_client_id = ?",
                registeredClientId);
        jdbcOperations.update("DELETE FROM oauth2_authorization WHERE registered_client_id = ?",
                registeredClientId);
    }

    private static long positiveOr(Long value, long defaultValue) {
        return value != null && value > 0 ? value : defaultValue;
    }
}
