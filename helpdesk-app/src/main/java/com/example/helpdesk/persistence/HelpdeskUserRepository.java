package com.example.helpdesk.persistence;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface HelpdeskUserRepository
        extends JpaRepository<HelpdeskUserEntity, UUID> {

    Optional<HelpdeskUserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM HelpdeskUserEntity u WHERE u.email = :email")
    Optional<HelpdeskUserEntity> findByEmailForUpdate(
            @Param("email") String email
    );
}
