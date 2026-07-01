package com.eventphoto.repository;

import com.eventphoto.entity.PhotoGuestMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PhotoGuestMappingRepository extends JpaRepository<PhotoGuestMapping, UUID> {

    List<PhotoGuestMapping> findByPhoto_PhotoId(UUID photoId);

    boolean existsByPhoto_PhotoIdAndUser_UserId(UUID photoId, UUID userId);

    void deleteByPhoto_PhotoIdAndUser_UserId(UUID photoId, UUID userId);

    @Query("SELECT COUNT(DISTINCT pgm.photo) FROM PhotoGuestMapping pgm")
    long countDistinctTaggedPhotos();

    @Query("""
            SELECT pgm FROM PhotoGuestMapping pgm
            JOIN FETCH pgm.user u
            WHERE pgm.photo.photoId = :photoId
            """)
    List<PhotoGuestMapping> findByPhotoIdWithUser(@Param("photoId") UUID photoId);
}
