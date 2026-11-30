package com.scentstation.service;

import com.scentstation.contract.DispensePublisher;
import com.scentstation.entity.DispenseCommand;
import com.scentstation.entity.DispenseCommandStatus;
import com.scentstation.repository.DispenseCommandRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "dispense.scheduler", name = "enabled",havingValue = "true",matchIfMissing = true)
public class DispenseDispatchWorker {

    private static final Logger log =
            LoggerFactory.getLogger(
                    DispenseDispatchWorker.class
            );

    private final DispenseCommandRepository commandRepository;
    private final DispenseService dispenseService;
    private final ObjectProvider<DispensePublisher> publisherProvider;

    public DispenseDispatchWorker(
            DispenseCommandRepository commandRepository,
            DispenseService dispenseService,
            ObjectProvider<DispensePublisher> publisherProvider
    ) {
        this.commandRepository = commandRepository;
        this.dispenseService = dispenseService;
        this.publisherProvider = publisherProvider;
    }

    @Scheduled(
        fixedDelayString = "${dispense.dispatch-interval-ms:1000}"
    )
    public void dispatchPendingCommands() {

        DispensePublisher publisher =
                publisherProvider.getIfAvailable();

        if (publisher == null) {
            return;
        }

        commandRepository.findByStatusIn(
                List.of(DispenseCommandStatus.PENDING)
        ).forEach(command -> {

            try {
                dispatch(command, publisher);
            } catch (RuntimeException ex) {
                log.error(
                        "Dispatch failed for command {}",
                        command.getId(),
                        ex
                );
            }
        });
    }

    public void dispatch(
            DispenseCommand command,
            DispensePublisher publisher
    ) {
        DispenseCommand claimed =
                dispenseService.claimForDispatch(command.getId());

        if (claimed == null) {
            return;
        }

        try {
            publisher.publish(claimed);

            log.info(
                    "Published dispense command {}",
                    claimed.getCommandToken()
            );

        } catch (RuntimeException ex) {

            log.error(
                    "MQTT publish failed for command {}",
                    claimed.getCommandToken(),
                    ex
            );

            dispenseService.markUncertain(claimed);
        }
    }
}