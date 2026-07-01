package com.eventphoto.service;

import com.eventphoto.dto.QrTokenDTO;
import com.eventphoto.entity.Event;
import com.eventphoto.entity.QrToken;
import com.eventphoto.exception.InvalidTokenException;
import com.eventphoto.exception.QrCodeGenerationException;
import com.eventphoto.exception.ResourceNotFoundException;
import com.eventphoto.repository.EventRepository;
import com.eventphoto.repository.QrTokenRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.UUID;

@Service
public class QrCodeServiceImpl implements QrCodeService {

    private static final int QR_SIZE = 350;

    private final QrTokenRepository qrTokenRepository;
    private final EventRepository eventRepository;
    private final String checkInBaseUrl;

    public QrCodeServiceImpl(QrTokenRepository qrTokenRepository,
                              EventRepository eventRepository,
                              @Value("${app.qr.base-check-in-url}") String checkInBaseUrl) {
        this.qrTokenRepository = qrTokenRepository;
        this.eventRepository = eventRepository;
        this.checkInBaseUrl = checkInBaseUrl;
    }

    @Override
    @Transactional
    public QrTokenDTO generateQrForEvent(Event event) {
        String secureToken = UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");

        QrToken qrToken = QrToken.builder()
                .event(event)
                .token(secureToken)
                .active(true)
                .build();
        qrToken = qrTokenRepository.save(qrToken);

        return toDto(qrToken);
    }

    @Override
    public QrTokenDTO getQrForEvent(UUID eventId) {
        QrToken qrToken = qrTokenRepository.findByEvent_EventIdAndActiveTrue(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("No active QR code found for event: " + eventId));
        return toDto(qrToken);
    }

    @Override
    @Transactional
    public QrTokenDTO regenerateQrForEvent(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + eventId));

        qrTokenRepository.findByEvent_EventIdAndActiveTrue(eventId)
                .ifPresent(existing -> {
                    existing.setActive(false);
                    qrTokenRepository.save(existing);
                });

        return generateQrForEvent(event);
    }

    @Override
    public UUID validateAndResolveEventId(String token) {
        QrToken qrToken = qrTokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidTokenException("Invalid or unknown QR token"));

        if (!qrToken.isActive()) {
            throw new InvalidTokenException("This QR code is no longer active");
        }

        return qrToken.getEvent().getEventId();
    }

    private QrTokenDTO toDto(QrToken qrToken) {
        String checkInUrl = checkInBaseUrl + "?token=" + qrToken.getToken();
        String base64Image = generateBase64QrImage(checkInUrl);

        return QrTokenDTO.builder()
                .qrId(qrToken.getQrId())
                .eventId(qrToken.getEvent().getEventId())
                .token(qrToken.getToken())
                .qrImageBase64(base64Image)
                .checkInUrl(checkInUrl)
                .active(qrToken.isActive())
                .createdAt(qrToken.getCreatedAt())
                .expiresAt(qrToken.getExpiresAt())
                .build();
    }

    private String generateBase64QrImage(String content) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);

            return "data:image/png;base64," + Base64.getEncoder().encodeToString(outputStream.toByteArray());
        } catch (WriterException | IOException e) {
            throw new QrCodeGenerationException("Failed to generate QR code image", e);
        }
    }
}
