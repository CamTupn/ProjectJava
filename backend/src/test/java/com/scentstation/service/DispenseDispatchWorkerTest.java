package com.scentstation.service;

import com.scentstation.contract.DispensePublisher;
import com.scentstation.entity.DispenseCommand;
import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.repository.DispenseCommandRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DispenseDispatchWorkerTest {

    @Mock
    private DispenseCommandRepository repository;

    @Mock
    private DispenseService service;

    @Mock
    private ObjectProvider<DispensePublisher> provider;

    @Mock
    private DispensePublisher publisher;

    private DispenseDispatchWorker worker;

    @BeforeEach
    void setUp() {
        worker = new DispenseDispatchWorker(
                repository,
                service,
                provider
        );
    }

    private DispenseCommand createCommand(
            DispenseCommandStatus status
    ) {
        DispenseCommand command = new DispenseCommand();

        command.setId(1L);
        command.setCommandToken("command-001");
        command.setStatus(status);

        return command;
    }

    private void preparePendingCommand(
            DispenseCommand command
    ) {
        when(provider.getIfAvailable())
                .thenReturn(publisher);

        when(repository.findByStatusIn(
                List.of(DispenseCommandStatus.PENDING)
        )).thenReturn(List.of(command));
    }

    @Test
    void publishesCommandWhenClaimSucceeds() {

        DispenseCommand pending =
                createCommand(DispenseCommandStatus.PENDING);

        DispenseCommand claimed =
                createCommand(DispenseCommandStatus.SENT);

        preparePendingCommand(pending);

        when(service.claimForDispatch(1L))
                .thenReturn(claimed);

        worker.dispatchPendingCommands();

        verify(service).claimForDispatch(1L);
        verify(publisher).publish(claimed);

        verify(service, never())
                .markUncertain(any());
    }

    @Test
    void doesNotPublishWhenClaimFails() {

        DispenseCommand pending =
                createCommand(DispenseCommandStatus.PENDING);

        preparePendingCommand(pending);

        when(service.claimForDispatch(1L))
                .thenReturn(null);

        worker.dispatchPendingCommands();

        verify(service).claimForDispatch(1L);
        verifyNoInteractions(publisher);
    }

    @Test
    void doesNotPublishSameCommandTwice() {

        DispenseCommand pending =
                createCommand(DispenseCommandStatus.PENDING);

        DispenseCommand claimed =
                createCommand(DispenseCommandStatus.SENT);

        preparePendingCommand(pending);

        when(service.claimForDispatch(1L))
                .thenReturn(claimed)
                .thenReturn(null);

        worker.dispatchPendingCommands();
        worker.dispatchPendingCommands();

        verify(service, times(2))
                .claimForDispatch(1L);

        verify(publisher, times(1))
                .publish(claimed);
    }

    @Test
    void marksCommandUncertainWhenPublishFails() {

        DispenseCommand pending =
                createCommand(DispenseCommandStatus.PENDING);

        DispenseCommand claimed =
                createCommand(DispenseCommandStatus.SENT);

        preparePendingCommand(pending);

        when(service.claimForDispatch(1L))
                .thenReturn(claimed);

        doThrow(new IllegalStateException(
                "MQTT broker unavailable"
        )).when(publisher).publish(claimed);

        worker.dispatchPendingCommands();

        verify(publisher).publish(claimed);
        verify(service).markUncertain(claimed);
    }

    @Test
    void skipsDispatchWhenPublisherIsUnavailable() {

        when(provider.getIfAvailable())
                .thenReturn(null);

        worker.dispatchPendingCommands();

        verifyNoInteractions(
                repository,
                service,
                publisher
        );
    }

    @Test
    void doesNothingWhenNoPendingCommandsExist() {

        when(provider.getIfAvailable())
                .thenReturn(publisher);

        when(repository.findByStatusIn(
                List.of(DispenseCommandStatus.PENDING)
        )).thenReturn(List.of());

        worker.dispatchPendingCommands();

        verifyNoInteractions(service, publisher);
    }
}