package com.hendisantika.oauth2.authorizationserver;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class AuthorizationServerApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    void clientCredentialsGrantIssuesJwtWithRolesAndAudience() throws Exception {
        String response = mockMvc.perform(post("/oauth2/token")
                        .with(httpBasic("curl_client", "user"))
                        .param("grant_type", "client_credentials")
                        .param("scope", "read write"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isString())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andReturn().getResponse().getContentAsString();

        Jwt jwt = jwtDecoder.decode(JsonPath.read(response, "$.access_token"));
        assertThat(jwt.getSubject()).isEqualTo("curl_client");
        assertThat(jwt.getAudience()).containsExactly("product_api");
        assertThat(jwt.getClaimAsStringList("authorities")).containsExactly("ROLE_PRODUCT_ADMIN");
        assertThat(jwt.getClaimAsStringList("scope")).containsExactlyInAnyOrderElementsOf(List.of("read", "write"));
    }

    @Test
    void invalidClientSecretIsRejected() throws Exception {
        mockMvc.perform(post("/oauth2/token")
                        .with(httpBasic("curl_client", "wrong"))
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jwkSetIsPublic() throws Exception {
        mockMvc.perform(get("/oauth2/jwks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"));
    }

    @Test
    void dashboardRequiresLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void userCanLoginWithDatabaseCredentials() throws Exception {
        mockMvc.perform(formLogin("/login.do").user("oauth_admin").password("user"))
                .andExpect(authenticated().withRoles("OAUTH_ADMIN"))
                .andExpect(redirectedUrl("/"));

        mockMvc.perform(formLogin("/login.do").user("oauth_admin").password("wrong"))
                .andExpect(unauthenticated());
    }

    @Test
    void oauthAdminSeesRegisteredClients() throws Exception {
        mockMvc.perform(get("/").with(user("oauth_admin").roles("OAUTH_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("curl_client")));
    }

    @Test
    void clientManagementIsRestrictedToOauthAdmin() throws Exception {
        mockMvc.perform(get("/clients/form").with(user("product_admin").roles("PRODUCT_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void oauthAdminCanOpenClientForm() throws Exception {
        mockMvc.perform(get("/clients/form").param("client", "curl_client")
                        .with(user("oauth_admin").roles("OAUTH_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Edit client")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("product_api")));
    }

    @Test
    void oauthAdminCanCreateClient() throws Exception {
        mockMvc.perform(post("/clients/edit")
                        .with(user("oauth_admin").roles("OAUTH_ADMIN"))
                        .with(csrf())
                        .param("newClient", "true")
                        .param("clientId", "web_client")
                        .param("clientSecret", "secret")
                        .param("scopes", "read")
                        .param("grantTypes", "client_credentials")
                        .param("accessTokenValiditySeconds", "600"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        mockMvc.perform(post("/oauth2/token")
                        .with(httpBasic("web_client", "secret"))
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expires_in").value(org.hamcrest.Matchers.lessThanOrEqualTo(600)));
    }
}
