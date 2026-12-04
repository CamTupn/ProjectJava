package com.scentstation.scheduler;

import com.scentstation.contract.InventoryChanged;
import com.scentstation.service.StockAlertService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryAlertEventHandlerTest {

    @Mock
    private StockAlertService stockAlertService;

    @InjectMocks
    private InventoryAlertEventHandler eventHandler;

    @Test
    void inventoryChanged_shouldReconcileCorrectSlot() {

        InventoryChanged event = mock(InventoryChanged.class);

        when(event.machineId()).thenReturn(1L);
        when(event.slotId()).thenReturn(10L);

        eventHandler.onInventoryChanged(event);

        verify(stockAlertService)
                .reconcileSlot(1L, 10L);

        verifyNoMoreInteractions(stockAlertService);
    }

    @Test
    void multipleEvents_shouldReconcileCorrespondingSlots() {

        InventoryChanged first = mock(InventoryChanged.class);
        InventoryChanged second = mock(InventoryChanged.class);

        when(first.machineId()).thenReturn(1L);
        when(first.slotId()).thenReturn(10L);

        when(second.machineId()).thenReturn(2L);
        when(second.slotId()).thenReturn(20L);

        eventHandler.onInventoryChanged(first);
        eventHandler.onInventoryChanged(second);

        verify(stockAlertService)
                .reconcileSlot(1L, 10L);

        verify(stockAlertService)
                .reconcileSlot(2L, 20L);
    }

    @Test
    void reconciliationFails_shouldNotPropagateException() {

        InventoryChanged event = mock(InventoryChanged.class);

        when(event.machineId()).thenReturn(1L);
        when(event.slotId()).thenReturn(10L);

        doThrow(new IllegalStateException("Reconciliation failed"))
                .when(stockAlertService)
                .reconcileSlot(1L, 10L);

        assertDoesNotThrow(
                () -> eventHandler.onInventoryChanged(event)
        );

        verify(stockAlertService)
                .reconcileSlot(1L, 10L);
    }

    @Test
    void listenerShouldUseAfterCommitPhase()
            throws NoSuchMethodException {

        var method = InventoryAlertEventHandler.class
                .getMethod(
                        "onInventoryChanged",
                        InventoryChanged.class
                );

        TransactionalEventListener annotation =
                method.getAnnotation(
                        TransactionalEventListener.class
                );

        assertNotNull(annotation);

        assertEquals(
                TransactionPhase.AFTER_COMMIT,
                annotation.phase()
        );

        assertFalse(annotation.fallbackExecution());
    }
}
