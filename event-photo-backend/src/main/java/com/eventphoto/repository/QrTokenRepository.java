package com.eventphoto.repository;

import com.eventphoto.entity.QrToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QrTokenRepository extends JpaRepository<QrToken, UUID> {
    Optional<QrToken> findByToken(String token);
    List<QrToken> findByEvent_EventId(UUID eventId);
    Optional<QrToken> findByEvent_EventIdAndActiveTrue(UUID eventId);
}
