package com.scentstation.service;

import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.repository.DispenseCommandRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "dispense.scheduler",name = "enabled",havingValue = "true",matchIfMissing = true)
public class DispenseTimeoutJob {

    private static final Logger log =
            LoggerFactory.getLogger(DispenseTimeoutJob.class);

    private final DispenseCommandRepository commandRepository;
    private final DispenseService dispenseService;
    private final Duration timeout;

    public DispenseTimeoutJob(
            DispenseCommandRepository commandRepository,
            DispenseService dispenseService,
            Environment environment
    ) {
        this.commandRepository = commandRepository;
        this.dispenseService = dispenseService;

        long timeoutMs = environment.getProperty(
                "dispense.timeout-ms",
                Long.class,
                30_000L
        );

        this.timeout = Duration.ofMillis(timeoutMs);
    }

    @Scheduled(
        fixedDelayString = "${dispense.timeout-scan-interval-ms:5000}"
    )
    public void markTimedOutCommands() {

        LocalDateTime cutoff =
                LocalDateTime.now(ZoneOffset.UTC)
                        .minus(timeout);

        commandRepository.findByStatusIn(
                List.of(
                        DispenseCommandStatus.SENT,
                        DispenseCommandStatus.ACKNOWLEDGED
                )
        ).stream()
         .filter(command ->
                 command.getSentAt() != null
                 && !command.getSentAt().isAfter(cutoff)
         )
         .forEach(command -> {
             try {
                 dispenseService.markTimedOut(
                         command.getId(),
                         cutoff
                 );
             } catch (RuntimeException ex) {
                 log.error(
                         "Timeout processing failed for command {}",
                         command.getId(),
                         ex
                 );
             }
         });
    }

    @Scheduled(fixedDelayString = "${dispense.pending-scan-interval-ms:5000}")
    public void cancelExpiredPendingCommands() {
            LocalDateTime cutoff = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(5);

            commandRepository.findByStatusIn(
                List.of(DispenseCommandStatus.PENDING)).stream()
                            .filter(command -> command.getCreatedAt() != null && !command.getCreatedAt().isAfter(cutoff))
                            .forEach(command -> {
                                    try {
                                        dispenseService.cancelExpiredPending(command.getId(), cutoff);
                                    } catch (RuntimeException ex) {
                                        log.error("Pending cancellation failed for command {}",command.getId(), ex);
                                    }
                            });
    }
}