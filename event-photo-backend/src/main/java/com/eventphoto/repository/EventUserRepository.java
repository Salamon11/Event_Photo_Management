package com.eventphoto.repository;

import com.eventphoto.entity.EventUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EventUserRepository extends JpaRepository<EventUser, UUID> {
    Optional<EventUser> findByEvent_EventIdAndUser_UserId(UUID eventId, UUID userId);
    List<EventUser> findByEvent_EventId(UUID eventId);
    boolean existsByEvent_EventIdAndUser_UserId(UUID eventId, UUID userId);
}
