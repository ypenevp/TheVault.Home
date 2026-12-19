package com.lords.server.media.repository;

import com.lords.server.media.entity.PendingFileDeletion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PendingFileDeletionRepository extends JpaRepository<PendingFileDeletion, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM PendingFileDeletion d WHERE d.id = :id")
    Optional<PendingFileDeletion> findByIdForUpdate(@Param("id") Long id);
}
