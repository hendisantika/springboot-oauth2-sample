package com.hendisantika.oauth2.authorizationserver.controller;

import com.hendisantika.oauth2.authorizationserver.service.ClientAdminService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Created by IntelliJ IDEA.
 * Project : authorization-server
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 2019-04-20
 * Time: 05:54
 */
@Controller
public class LoginController {

    private final ClientAdminService clientAdminService;

    public LoginController(ClientAdminService clientAdminService) {
        this.clientAdminService = clientAdminService;
    }

    @GetMapping("/")
    public String root(Authentication authentication, Model model) {
        model.addAttribute("approvals", clientAdminService.findConsents(authentication.getName()));
        boolean oauthAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_OAUTH_ADMIN".equals(authority.getAuthority()));
        if (oauthAdmin) {
            model.addAttribute("clients", clientAdminService.findAll());
        }
        return "index";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/approval/revoke")
    public String revokeApproval(@RequestParam("registeredClientId") String registeredClientId,
                                 Authentication authentication) {
        clientAdminService.revokeConsent(registeredClientId, authentication.getName());
        return "redirect:/";
    }
}
