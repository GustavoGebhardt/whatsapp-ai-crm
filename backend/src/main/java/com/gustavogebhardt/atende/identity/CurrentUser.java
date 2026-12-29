package com.gustavogebhardt.atende.identity;

import com.gustavogebhardt.atende.shared.ApiException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CurrentUser {

    public UserAccount require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw ApiException.unauthorized("Autenticação necessária.");
        }
        return new UserAccount(
                UUID.fromString(jwt.getSubject()),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("name"),
                Role.valueOf(jwt.getClaimAsString("role"))
        );
    }

    public boolean isAdmin() {
        return require().role() == Role.ADMIN;
    }
}
