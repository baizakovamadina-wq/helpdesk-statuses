package com.example.helpdesk.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.UUID;
import java.util.Optional;

@Repository
public class TicketJpa {

    @PersistenceContext
    private EntityManager entityManager;

    public void insert(TicketEntity ticket) {
        entityManager.persist(ticket);
    }

    public Optional<TicketEntity> findById(UUID id) {
        return Optional.ofNullable(
                entityManager.find(TicketEntity.class, id)
        );
    }

    public Optional<TicketEntity> findByIdForUpdate(UUID id) {
        return Optional.ofNullable(
                entityManager.find(
                        TicketEntity.class,
                        id,
                        LockModeType.PESSIMISTIC_WRITE
                )
        );
    }

    public int count(String businessKey) {
        Long result = entityManager.createQuery(
                        "SELECT COUNT(t) FROM TicketEntity t " +
                                "WHERE t.businessKey = :key",
                        Long.class
                )
                .setParameter("key", businessKey)
                .getSingleResult();

        return result.intValue();
    }

    public void flush() {
        entityManager.flush();
    }

    public java.util.List<TicketEntity> findAll() {
        return entityManager.createQuery(
                "SELECT t FROM TicketEntity t ORDER BY t.createdAt DESC",
                TicketEntity.class
        ).getResultList();
    }

    public java.util.List<TicketEntity> findByEmployeeEmail(String email) {
        return entityManager.createQuery(
                "SELECT t FROM TicketEntity t WHERE t.employeeEmail = :email ORDER BY t.createdAt DESC",
                TicketEntity.class
        ).setParameter("email", email).getResultList();
    }
}