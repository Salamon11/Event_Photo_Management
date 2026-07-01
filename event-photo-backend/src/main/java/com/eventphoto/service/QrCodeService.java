package com.eventphoto.service;

import com.eventphoto.dto.QrTokenDTO;
import com.eventphoto.entity.Event;

import java.util.UUID;

public interface QrCodeService {

    /** Generates and persists a new QR token + image for the given event. */
    QrTokenDTO generateQrForEvent(Event event);

    /** Returns the active QR (regenerating if none exists) for an event. */
    QrTokenDTO getQrForEvent(UUID eventId);

    /** Regenerates (invalidates old + creates new) QR token for an event. */
    QrTokenDTO regenerateQrForEvent(UUID eventId);

    /** Validates a scanned token and returns the associated event id. */
    UUID validateAndResolveEventId(String token);
}
