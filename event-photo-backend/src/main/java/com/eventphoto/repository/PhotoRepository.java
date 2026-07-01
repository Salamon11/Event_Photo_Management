package com.eventphoto.repository;

import com.eventphoto.entity.Photo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {

    @Query("""
            SELECT p FROM Photo p
            WHERE p.event.eventId = :eventId
            AND (:search IS NULL OR :search = '' OR
                 LOWER(p.originalFileName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                 LOWER(COALESCE(p.caption, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Photo> findByEventIdWithSearch(@Param("eventId") UUID eventId,
                                        @Param("search") String search,
                                        Pageable pageable);

    List<Photo> findByEvent_EventId(UUID eventId);

    long countByEvent_EventId(UUID eventId);

    @Query("SELECT COUNT(DISTINCT p) FROM Photo p JOIN p.guestMappings gm")
    long countDistinctTaggedPhotos();

    @Query("""
            SELECT DISTINCT p FROM Photo p
            JOIN FETCH p.event e
            JOIN p.guestMappings gm
            WHERE gm.user.userId = :userId
            ORDER BY p.createdAt DESC
            """)
    List<Photo> findTaggedPhotosByUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT DISTINCT p FROM Photo p
            JOIN p.guestMappings gm
            WHERE gm.user.userId = :userId
            AND (:search IS NULL OR :search = '' OR
                 LOWER(p.originalFileName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                 LOWER(COALESCE(p.caption, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Photo> findTaggedPhotosByUserIdWithSearch(@Param("userId") UUID userId,
                                                   @Param("search") String search,
                                                   Pageable pageable);

    @Query("""
            SELECT p FROM Photo p
            WHERE (:search IS NULL OR :search = '' OR
                   LOWER(p.originalFileName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(COALESCE(p.caption, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Photo> findAllWithSearch(@Param("search") String search, Pageable pageable);
}
