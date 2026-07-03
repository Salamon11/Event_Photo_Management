package com.eventphoto.repository;

import com.eventphoto.entity.FaceRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface FaceRegistrationRepository extends JpaRepository<FaceRegistration, UUID> {

    Optional<FaceRegistration> findByGuestRegistration_RegistrationId(UUID registrationId);

    Optional<FaceRegistration> findByGuestRegistration_RegistrationIdAndIsActiveTrue(UUID registrationId);

    boolean existsByGuestRegistration_RegistrationIdAndIsActiveTrue(UUID registrationId);

    void deleteByGuestRegistration_RegistrationId(UUID registrationId);
}