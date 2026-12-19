package com.lords.server.media.service;

import com.lords.server.media.entity.PendingFileDeletion;
import com.lords.server.media.repository.PendingFileDeletionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class MediaFileService {
    private static final Logger log = LoggerFactory.getLogger(MediaFileService.class);

    private final PendingFileDeletionRepository repository;
    private final TransactionTemplate cleanupTransaction;

    public MediaFileService(PendingFileDeletionRepository repository, PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.cleanupTransaction = new TransactionTemplate(transactionManager);
        this.cleanupTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteAfterCommit(List<String> paths) {
        if (paths.isEmpty()) {
            return;
        }

        List<PendingFileDeletion> pending = paths.stream().map(path -> {
            PendingFileDeletion deletion = new PendingFileDeletion();
            deletion.setPath(Path.of(path).toAbsolutePath().normalize().toString());
            return deletion;
        }).toList();

        List<Long> ids = repository.saveAll(pending).stream()
                .map(PendingFileDeletion::getId)
                .toList();

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteFiles(ids);
            }
        });
    }

    @Scheduled(fixedDelay = 60000)
    public void retryFileDeletions() {
        List<Long> ids = repository.findAll().stream()
                .map(PendingFileDeletion::getId)
                .toList();
        deleteFiles(ids);
    }

    private void deleteFiles(List<Long> ids) {
        for (Long id : ids) {
            try {
                cleanupTransaction.executeWithoutResult(status -> {
                    PendingFileDeletion deletion = repository.findByIdForUpdate(id).orElse(null);
                    if (deletion == null) {
                        return;
                    }

                    try {
                        Files.deleteIfExists(Path.of(deletion.getPath()));
                    } catch (IOException e) {
                        throw new UncheckedIOException("Failed to delete media file: " + deletion.getPath(), e);
                    }

                    repository.delete(deletion);
                });
            } catch (RuntimeException e) {
                log.warn("Failed to complete pending file deletion: {}", id, e);
            }
        }
    }
}
