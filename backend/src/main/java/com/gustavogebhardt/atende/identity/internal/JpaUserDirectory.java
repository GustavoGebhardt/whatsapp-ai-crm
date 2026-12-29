package com.gustavogebhardt.atende.identity.internal;

import com.gustavogebhardt.atende.identity.UserAccount;
import com.gustavogebhardt.atende.identity.UserDirectory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class JpaUserDirectory implements UserDirectory {

    private final UserRepository users;

    public JpaUserDirectory(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return users.findById(id).map(this::toAccount);
    }

    @Override
    public List<UserAccount> listActive() {
        return users.findAll().stream()
                .filter(UserEntity::isActive)
                .map(this::toAccount)
                .toList();
    }

    private UserAccount toAccount(UserEntity entity) {
        return new UserAccount(entity.getId(), entity.getEmail(), entity.getDisplayName(), entity.getRole());
    }
}
