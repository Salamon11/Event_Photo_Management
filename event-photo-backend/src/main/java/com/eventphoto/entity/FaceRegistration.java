package com.eventphoto.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "face_registration")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaceRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "face_registration_id", updatable = false, nullable = false)
    private UUID faceRegistrationId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registration_id", nullable = false, unique = true)
    private GuestRegistration guestRegistration;

    @Column(name = "reference_photo_url", nullable = false, length = 1000)
    private String referencePhotoUrl;

    @Column(name = "face_embedding", columnDefinition = "LONGBLOB")
    private byte[] faceEmbedding;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_status", nullable = false, length = 30)
    private RegistrationStatus registrationStatus;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum RegistrationStatus {
        PENDING,
        COMPLETED,
        FAILED,
        REJECTED
    }
}