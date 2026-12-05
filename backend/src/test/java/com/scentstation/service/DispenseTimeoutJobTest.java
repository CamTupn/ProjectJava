package com.scentstation.service;

import com.scentstation.entity.DispenseCommand;
import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.repository.DispenseCommandRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DispenseTimeoutJobTest {

    @Mock
    private DispenseCommandRepository repository;

    @Mock
    private DispenseService service;

    private DispenseTimeoutJob job;

    @BeforeEach
    void setUp() {
        MockEnvironment environment =
                new MockEnvironment()
                        .withProperty(
                                "dispense.timeout-ms",
                                "30000"
                        );

        job = new DispenseTimeoutJob(
                repository,
                service,
                environment
        );
    }

    private DispenseCommand createCommand(
            Long id,
            DispenseCommandStatus status,
            LocalDateTime sentAt
    ) {
        DispenseCommand command = new DispenseCommand();

        command.setId(id);
        command.setStatus(status);
        command.setSentAt(sentAt);

        return command;
    }

    private void prepareCommands(
            DispenseCommand... commands
    ) {
        when(repository.findByStatusIn(
                List.of(
                        DispenseCommandStatus.SENT,
                        DispenseCommandStatus.ACKNOWLEDGED
                )
        )).thenReturn(List.of(commands));
    }

    @Test
    void marksSentCommandUncertainAfterTimeout() {

        DispenseCommand command = createCommand(
                1L,
                DispenseCommandStatus.SENT,
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusSeconds(60)
        );

        prepareCommands(command);

        job.markTimedOutCommands();

        verify(service).markTimedOut(
                eq(1L),
                any(LocalDateTime.class)
        );
    }

    @Test
    void marksAcknowledgedCommandAfterTimeout() {

        DispenseCommand command = createCommand(
                2L,
                DispenseCommandStatus.ACKNOWLEDGED,
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusSeconds(60)
        );

        prepareCommands(command);

        job.markTimedOutCommands();

        verify(service).markTimedOut(
                eq(2L),
                any(LocalDateTime.class)
        );
    }

    @Test
    void leavesRecentCommandUntouched() {

        DispenseCommand command = createCommand(
                3L,
                DispenseCommandStatus.SENT,
                LocalDateTime.now(ZoneOffset.UTC)
        );

        prepareCommands(command);

        job.markTimedOutCommands();

        verifyNoInteractions(service);
    }

    @Test
    void skipsCommandWithoutSentTimestamp() {

        DispenseCommand command = createCommand(
                4L,
                DispenseCommandStatus.SENT,
                null
        );

        prepareCommands(command);

        job.markTimedOutCommands();

        verifyNoInteractions(service);
    }

    @Test
    void doesNothingWhenNoCommandsExist() {

        prepareCommands();

        job.markTimedOutCommands();

        verifyNoInteractions(service);
    }

    @Test
    void continuesProcessingWhenOneCommandFails() {

        LocalDateTime sentAt =
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusSeconds(60);

        DispenseCommand first = createCommand(
                5L,
                DispenseCommandStatus.SENT,
                sentAt
        );

        DispenseCommand second = createCommand(
                6L,
                DispenseCommandStatus.ACKNOWLEDGED,
                sentAt
        );

        prepareCommands(first, second);

        doThrow(new IllegalStateException(
                "Database operation failed"
        )).when(service).markTimedOut(
                eq(5L),
                any(LocalDateTime.class)
        );

        job.markTimedOutCommands();

        verify(service).markTimedOut(
                eq(5L),
                any(LocalDateTime.class)
        );

        verify(service).markTimedOut(
                eq(6L),
                any(LocalDateTime.class)
        );
    }

    @Test
    void cancelsPendingCommandOlderThanFiveMinutes() {

            DispenseCommand command = createCommand(
                            7L,
                            DispenseCommandStatus.PENDING,
                            null);

            command.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(10));
            when(repository.findByStatusIn(
                            List.of(DispenseCommandStatus.PENDING))).thenReturn(List.of(command));
            job.cancelExpiredPendingCommands();
            verify(service).cancelExpiredPending( eq(7L),any(LocalDateTime.class));
    }

    @Test
    void leavesRecentPendingCommandUntouched() {

            DispenseCommand command = createCommand(8L, DispenseCommandStatus.PENDING,null);

            command.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1));

            when(repository.findByStatusIn(
                            List.of(DispenseCommandStatus.PENDING))).thenReturn(List.of(command));
            job.cancelExpiredPendingCommands();
            verifyNoInteractions(service);
    }
}