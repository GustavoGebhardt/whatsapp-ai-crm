package com.gustavogebhardt.atende.identity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserDirectory {

    Optional<UserAccount> findById(UUID id);

    List<UserAccount> listActive();
}
