package com.eventphoto.repository;

import com.eventphoto.entity.GuestRegistration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GuestRegistrationRepository extends JpaRepository<GuestRegistration, UUID> {

    boolean existsByEvent_EventIdAndUser_UserId(UUID eventId, UUID userId);

    Optional<GuestRegistration> findByEvent_EventIdAndUser_UserId(UUID eventId, UUID userId);

    @Query("""
            SELECT gr FROM GuestRegistration gr
            JOIN FETCH gr.event e
            WHERE gr.user.userId = :userId
            ORDER BY gr.registeredAt DESC
            """)
    List<GuestRegistration> findByUserIdWithEvent(@Param("userId") UUID userId);

    @Query("""
            SELECT gr FROM GuestRegistration gr
            WHERE gr.event.eventId = :eventId
            AND (:search IS NULL OR :search = '' OR
                 LOWER(gr.guestName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                 LOWER(gr.email) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<GuestRegistration> findByEventIdWithSearch(@Param("eventId") UUID eventId,
                                                    @Param("search") String search,
                                                    Pageable pageable);

    @Query("""
            SELECT gr FROM GuestRegistration gr
            WHERE (:search IS NULL OR :search = '' OR
                   LOWER(gr.guestName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(gr.email) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<GuestRegistration> findAllWithSearch(@Param("search") String search, Pageable pageable);

    long countByEvent_EventId(UUID eventId);
}
