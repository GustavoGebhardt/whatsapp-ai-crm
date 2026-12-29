package com.gustavogebhardt.atende.identity;

import java.util.UUID;

public record UserAccount(
        UUID id,
        String email,
        String displayName,
        Role role
) {
}
