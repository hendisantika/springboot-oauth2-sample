package com.hendisantika.oauth2.resourceserver;

import com.hendisantika.oauth2.resourceserver.config.ResourcesServerConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResourceServerApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anonymousRequestIsRejected() throws Exception {
        mockMvc.perform(get("/product"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void readScopeCanListProducts() throws Exception {
        mockMvc.perform(get("/product").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_read"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("product_1"));
    }

    @Test
    void missingReadScopeIsForbidden() throws Exception {
        mockMvc.perform(get("/product").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_write"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void productDetailRequiresProductAdminRole() throws Exception {
        mockMvc.perform(get("/product/2").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_read"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void rolesAreMappedFromAuthoritiesClaim() throws Exception {
        mockMvc.perform(get("/product/2").with(jwt()
                        .jwt(token -> token
                                .claim("scope", "read write")
                                .claim("authorities", List.of("ROLE_PRODUCT_ADMIN")))
                        .authorities(ResourcesServerConfiguration.authoritiesConverter())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("product_2"))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void productAdminCanSearchByName() throws Exception {
        mockMvc.perform(get("/product/search/").param("name", "_1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_read"),
                                new SimpleGrantedAuthority("ROLE_PRODUCT_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("product_1"));
    }
}
