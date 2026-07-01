package com.eventphoto.config;

import com.eventphoto.entity.EventUser;
import com.eventphoto.repository.EventUserRepository;
import com.eventphoto.repository.GuestRegistrationRepository;
import com.eventphoto.service.GuestRegistrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backfills guest_registration records for event_users created in Phase 1.
 */
@Component
public class GuestRegistrationBackfillRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(GuestRegistrationBackfillRunner.class);

    private final EventUserRepository eventUserRepository;
    private final GuestRegistrationRepository guestRegistrationRepository;
    private final GuestRegistrationService guestRegistrationService;

    public GuestRegistrationBackfillRunner(EventUserRepository eventUserRepository,
                                           GuestRegistrationRepository guestRegistrationRepository,
                                           GuestRegistrationService guestRegistrationService) {
        this.eventUserRepository = eventUserRepository;
        this.guestRegistrationRepository = guestRegistrationRepository;
        this.guestRegistrationService = guestRegistrationService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int backfilled = 0;
        for (EventUser eventUser : eventUserRepository.findAll()) {
            boolean exists = guestRegistrationRepository.existsByEvent_EventIdAndUser_UserId(
                    eventUser.getEvent().getEventId(), eventUser.getUser().getUserId());
            if (!exists) {
                guestRegistrationService.registerGuest(eventUser.getEvent(), eventUser.getUser());
                backfilled++;
            }
        }
        if (backfilled > 0) {
            log.info("Backfilled {} guest registration record(s) from existing event_users", backfilled);
        }
    }
}
