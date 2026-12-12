package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReconciliationQueryServiceTest {
    private final OrderService orders = mock(OrderService.class);
    private final DispenseService dispense = mock(DispenseService.class);
    private final DispenseCommandRepository commands = mock(DispenseCommandRepository.class);
    private final DispenseExecutionRepository executions = mock(DispenseExecutionRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final DeviceEventRepository events = mock(DeviceEventRepository.class);
    private final CurrentUserService users = mock(CurrentUserService.class);
    private final ReconciliationQueryService service = new ReconciliationQueryService(orders,dispense,commands,executions,payments,events,users);
    private void role(String role) {
        when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(1L,"tester",7L,"TEST",Set.of(role)));
        when(users.hasRole("TECHNICIAN")).thenReturn("TECHNICIAN".equals(role));
    }
    @Test void inaccessibleOrderDoesNotReadDependentEvidence() {
        role("BRAND_ADMIN");
        when(orders.getOrder(10L)).thenThrow(new ResourceNotFoundException("Order not found"));
        assertThrows(ResourceNotFoundException.class,()->service.order(10L));
        verifyNoInteractions(commands,executions,payments,events,dispense);
    }
    @Test void inaccessibleCommandDoesNotReadEvidence() {
        role("TECHNICIAN");
        when(dispense.getCommand(20L)).thenThrow(new ResourceNotFoundException("Command not found"));
        assertThrows(ResourceNotFoundException.class,()->service.command(20L));
        verifyNoInteractions(commands,executions,payments,events,orders);
    }
    @Test void inventoryCannotReadContext() {
        role("INVENTORY_STAFF");
        assertThrows(AccessDeniedException.class,()->service.order(10L));
        assertThrows(AccessDeniedException.class,()->service.command(20L));
        verifyNoInteractions(orders,dispense,commands,executions,payments,events);
    }
}
