package com.eventphoto.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "qr_tokens")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QrToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "qr_id", updatable = false, nullable = false)
    private UUID qrId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    /** Secure, unique, non-guessable token embedded in the QR code URL. */
    @Column(name = "token", nullable = false, unique = true, length = 255)
    private String token;

    /** Relative or absolute path to the generated QR image file. */
    @Column(name = "qr_image_path", length = 500)
    private String qrImagePath;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
