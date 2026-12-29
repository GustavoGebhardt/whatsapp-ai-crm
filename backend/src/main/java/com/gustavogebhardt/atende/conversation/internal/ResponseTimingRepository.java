package com.gustavogebhardt.atende.conversation.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface ResponseTimingRepository extends JpaRepository<ResponseTimingEntity, UUID> {

    @Query("select avg(t.responseMs) from ResponseTimingEntity t")
    Double averageResponseMs();
}
