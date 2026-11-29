package com.hendisantika.oauth2.authorizationserver.config;

import com.hendisantika.oauth2.authorizationserver.domain.Credentials;
import com.hendisantika.oauth2.authorizationserver.repository.CredentialRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : authorization-server
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 2019-04-19
 * Time: 06:51
 */
public class JdbcUserDetails implements UserDetailsService {

    private final CredentialRepository credentialRepository;

    public JdbcUserDetails(CredentialRepository credentialRepository) {
        this.credentialRepository = credentialRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Credentials credentials = credentialRepository.findByName(username);
        if (credentials == null) {
            throw new UsernameNotFoundException("User " + username + " can not be found");
        }
        List<SimpleGrantedAuthority> authorities = credentials.getAuthorities().stream()
                .map(authority -> new SimpleGrantedAuthority(authority.getAuthority()))
                .toList();
        return new User(credentials.getName(), credentials.getPassword(), credentials.isEnabled(),
                true, true, true, authorities);
    }
}
