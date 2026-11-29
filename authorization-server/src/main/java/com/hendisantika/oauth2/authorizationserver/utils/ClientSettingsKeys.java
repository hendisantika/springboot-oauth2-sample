package com.hendisantika.oauth2.authorizationserver.utils;

import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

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
public final class ClientSettingsKeys {

    /**
     * Comma separated roles granted to a client for the {@code client_credentials} grant.
     */
    public static final String AUTHORITIES = "settings.client.custom.authorities";

    /**
     * Comma separated resource IDs (JWT audience) the client may access.
     */
    public static final String RESOURCE_IDS = "settings.client.custom.resource-ids";

    private ClientSettingsKeys() {
    }

    public static Set<String> authorities(RegisteredClient client) {
        return split(client.getClientSettings().getSetting(AUTHORITIES));
    }

    public static Set<String> resourceIds(RegisteredClient client) {
        return split(client.getClientSettings().getSetting(RESOURCE_IDS));
    }

    public static Set<String> split(String value) {
        if (!StringUtils.hasText(value)) {
            return Set.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static String join(Collection<String> values) {
        return values == null ? "" : String.join(",", values);
    }
}
