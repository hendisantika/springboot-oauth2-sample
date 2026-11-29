package com.hendisantika.oauth2.authorizationserver.dto;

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
public record ConsentView(String registeredClientId, String clientId, String scopes) {
}
