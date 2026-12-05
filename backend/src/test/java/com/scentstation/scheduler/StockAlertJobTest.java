package com.scentstation.scheduler;

import com.scentstation.repository.MachineSlotRepository;
import com.scentstation.service.StockAlertService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockAlertJobTest {

    @Mock
    private MachineSlotRepository machineSlotRepository;

    @Mock
    private StockAlertService stockAlertService;

    @InjectMocks
    private StockAlertJob stockAlertJob;

    @Test
    void noSlots_shouldNotReconcileAnything() {

        when(machineSlotRepository.findStockAlertCandidates())
                .thenReturn(Collections.emptyList());

        stockAlertJob.checkSlotStockLevels();

        verify(machineSlotRepository)
                .findStockAlertCandidates();

        verifyNoInteractions(stockAlertService);
    }

    @Test
    void singleSlot_shouldReconcileSlot() {

        when(machineSlotRepository.findStockAlertCandidates())
                .thenReturn(
                        Collections.singletonList(
                                new Object[]{1L, 10L}
                        )
                );

        stockAlertJob.checkSlotStockLevels();

        verify(stockAlertService)
                .reconcileSlot(1L, 10L);

        verifyNoMoreInteractions(stockAlertService);
    }

    @Test
    void multipleSlots_shouldReconcileAllSlots() {

        when(machineSlotRepository.findStockAlertCandidates())
                .thenReturn(List.of(
                        new Object[]{1L, 10L},
                        new Object[]{1L, 11L},
                        new Object[]{2L, 20L}
                ));

        stockAlertJob.checkSlotStockLevels();

        verify(stockAlertService)
                .reconcileSlot(1L, 10L);

        verify(stockAlertService)
                .reconcileSlot(1L, 11L);

        verify(stockAlertService)
                .reconcileSlot(2L, 20L);

        verifyNoMoreInteractions(stockAlertService);
    }

    @Test
    void oneSlotFails_shouldContinueWithRemainingSlots() {

        when(machineSlotRepository.findStockAlertCandidates())
                .thenReturn(List.of(
                        new Object[]{1L, 10L},
                        new Object[]{1L, 11L},
                        new Object[]{2L, 20L}
                ));

        doThrow(new IllegalStateException("Database lock failed"))
                .when(stockAlertService)
                .reconcileSlot(1L, 10L);

        stockAlertJob.checkSlotStockLevels();

        verify(stockAlertService)
                .reconcileSlot(1L, 10L);

        verify(stockAlertService)
                .reconcileSlot(1L, 11L);

        verify(stockAlertService)
                .reconcileSlot(2L, 20L);
    }

    @Test
    void shouldProcessCandidatesInRepositoryOrder() {

        when(machineSlotRepository.findStockAlertCandidates())
                .thenReturn(List.of(
                        new Object[]{1L, 10L},
                        new Object[]{1L, 11L},
                        new Object[]{2L, 20L}
                ));

        stockAlertJob.checkSlotStockLevels();

        var ordered = inOrder(
                machineSlotRepository,
                stockAlertService
        );

        ordered.verify(machineSlotRepository)
                .findStockAlertCandidates();

        ordered.verify(stockAlertService)
                .reconcileSlot(1L, 10L);

        ordered.verify(stockAlertService)
                .reconcileSlot(1L, 11L);

        ordered.verify(stockAlertService)
                .reconcileSlot(2L, 20L);
    }
}
