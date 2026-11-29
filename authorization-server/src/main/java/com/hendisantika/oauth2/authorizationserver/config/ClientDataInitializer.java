package com.hendisantika.oauth2.authorizationserver.config;

import com.hendisantika.oauth2.authorizationserver.dto.ClientForm;
import com.hendisantika.oauth2.authorizationserver.service.ClientAdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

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
@Component
public class ClientDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ClientDataInitializer.class);

    private final ClientAdminService clientAdminService;

    public ClientDataInitializer(ClientAdminService clientAdminService) {
        this.clientAdminService = clientAdminService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (clientAdminService.findByClientId("curl_client") != null) {
            return;
        }
        ClientForm form = new ClientForm();
        form.setClientId("curl_client");
        form.setClientSecret("user");
        form.setScopes("read,write");
        form.setGrantTypes(List.of("client_credentials"));
        form.setRedirectUris("http://127.0.0.1");
        form.setAuthorities("ROLE_PRODUCT_ADMIN");
        form.setResourceIds("product_api");
        form.setAccessTokenValiditySeconds(7200L);
        clientAdminService.save(form);
        log.info("Registered default OAuth2 client 'curl_client'");
    }
}
