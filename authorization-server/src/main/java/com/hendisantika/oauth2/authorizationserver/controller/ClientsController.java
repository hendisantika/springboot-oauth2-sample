package com.hendisantika.oauth2.authorizationserver.controller;

import com.hendisantika.oauth2.authorizationserver.dto.ClientForm;
import com.hendisantika.oauth2.authorizationserver.service.ClientAdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Created by IntelliJ IDEA.
 * Project : authorization-server
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 2019-04-20
 * Time: 05:57
 */
@Controller
@RequestMapping("/clients")
@PreAuthorize("hasRole('OAUTH_ADMIN')")
public class ClientsController {

    private final ClientAdminService clientAdminService;

    public ClientsController(ClientAdminService clientAdminService) {
        this.clientAdminService = clientAdminService;
    }

    @GetMapping("/form")
    public String showEditForm(@RequestParam(value = "client", required = false) String clientId, Model model) {
        ClientForm form = new ClientForm();
        if (clientId != null) {
            RegisteredClient client = clientAdminService.findByClientId(clientId);
            if (client == null) {
                return "redirect:/";
            }
            form = clientAdminService.toForm(client);
        }
        model.addAttribute("clientForm", form);
        return "form";
    }

    @PostMapping("/edit")
    public String editClient(@ModelAttribute("clientForm") ClientForm clientForm, Model model) {
        try {
            clientAdminService.save(clientForm);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "form";
        }
        return "redirect:/";
    }

    @PostMapping("/{clientId}/delete")
    public String deleteClient(@PathVariable("clientId") String clientId) {
        clientAdminService.delete(clientId);
        return "redirect:/";
    }
}
