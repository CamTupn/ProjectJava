package com.scentstation.service;

import static com.scentstation.service.InventoryTestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.request.CreateRefillRequest;
import com.scentstation.dto.request.VerifiedRefillRequest;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.MachineSlotStatus;
import com.scentstation.entity.SensorReading;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class VerifiedRefillServiceTest {
    @Mock InventoryLockRepository slots;
    @Mock SensorReadingRepository sensors;
    @Mock OrderRepository orders;
    @Mock CurrentUserService users;
    @Mock UserRepository userRepository;
    @Mock RefillService refills;
    @Mock AuditLogService audit;
    VerifiedRefillService service;
    MachineSlot slot;
    @BeforeEach void setup() {
        service = new VerifiedRefillService(slots,sensors,orders,users,userRepository,refills,audit);
        slot = slot("100.00","0.00","15.00",MachineSlotStatus.EMPTY);
        slot.getMachine().setConnectionStatus("ONLINE");
    }
    void authenticated(long tenant) {
        when(users.getCurrentUser()).thenReturn(user(tenant,"INVENTORY_STAFF"));
        when(slots.lockById(SLOT_ID)).thenReturn(Optional.of(slot));
    }
    VerifiedRefillRequest request() {
        return new VerifiedRefillRequest(SLOT_ID,PRODUCT_ID,new BigDecimal("0"),new BigDecimal("100"),"demo",true);
    }
    void measured(String value, long ageSeconds) {
        SensorReading reading = SensorReading.builder().id(501L).sensorValue(new BigDecimal(value))
                .recordedAt(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(ageSeconds)).build();
        when(sensors.findLatestVolume(eq(MACHINE_ID),eq(SLOT_ID),any(Pageable.class))).thenReturn(List.of(reading));
    }
    @Test void freshMatchingReadingRecordsRefillWithEvidence() {
        authenticated(TENANT_ID);measured("100.0000",1);
        service.record(request());
        var capture=ArgumentCaptor.forClass(CreateRefillRequest.class);
        verify(refills).createRefill(capture.capture());
        assertEquals(new BigDecimal("100"),capture.getValue().getVolumeMl());
        assertTrue(capture.getValue().getNotes().contains("reading=501"));
    }
    @Test void differentVolumeRejected() {
        authenticated(TENANT_ID);measured("0",1);
        assertThrows(ResourceConflictException.class,()->service.record(request()));verifyNoInteractions(refills);
    }
    @Test void staleReadingRejected() {
        authenticated(TENANT_ID);measured("100",120);
        assertThrows(ResourceConflictException.class,()->service.record(request()));verifyNoInteractions(refills);
    }
    @Test void repeatAfterCommittedStockChangeRejected() {
        authenticated(TENANT_ID);slot.setCurrentVolumeMl(new BigDecimal("100"));
        assertThrows(ResourceConflictException.class,()->service.record(request()));verifyNoInteractions(refills,sensors);
    }
    @Test void pendingDispenseRejected() {
        authenticated(TENANT_ID);when(slots.countUnreconciledCommands(SLOT_ID)).thenReturn(1L);
        assertThrows(ResourceConflictException.class,()->service.record(request()));verifyNoInteractions(refills,sensors);
    }
    @Test void crossTenantRejected() {
        authenticated(TENANT_ID+1);
        assertThrows(ResourceNotFoundException.class,()->service.record(request()));verifyNoInteractions(refills,sensors);
    }
    @Test void nonemptyActiveSlotRequiresRefillLock() {
        authenticated(TENANT_ID);slot.setCurrentVolumeMl(new BigDecimal("10"));
        assertThrows(ResourceConflictException.class,()->service.record(request()));verifyNoInteractions(refills,sensors);
    }
    @Test void lockNonemptySlot() {
        authenticated(TENANT_ID);
        slot.setStatus(MachineSlotStatus.AVAILABLE);
        slot.setCurrentVolumeMl(new BigDecimal("10"));
        service.lockForRefill(SLOT_ID);
        assertEquals(MachineSlotStatus.DISABLED, slot.getStatus());
        verifyNoInteractions(refills);
    }
    @Test void genericDisabledSlotCannotBeOpened() {
        authenticated(TENANT_ID);
        slot.setStatus(MachineSlotStatus.DISABLED);
        assertThrows(ResourceConflictException.class, () -> service.cancelRefill(SLOT_ID));
        verifyNoInteractions(refills,sensors);
    }
    @Test void verifiedRefillReleasesMarkedLock() {
        authenticated(TENANT_ID);
        slot.setStatus(MachineSlotStatus.DISABLED);
        slot.setCurrentVolumeMl(new BigDecimal("10"));
        when(audit.hasRefillLock(anyLong(),eq(SLOT_ID))).thenReturn(true);
        measured("100",1);
        service.record(new VerifiedRefillRequest(SLOT_ID,PRODUCT_ID,new BigDecimal("10"),new BigDecimal("90"),"demo",true));
        assertNotEquals(MachineSlotStatus.DISABLED, slot.getStatus());
        verify(refills).createRefill(any(CreateRefillRequest.class));
    }
    @Test void activeOrderRejected() {
        authenticated(TENANT_ID);when(orders.countActiveOrdersBySlotId(eq(SLOT_ID),any(LocalDateTime.class))).thenReturn(1L);
        assertThrows(ResourceConflictException.class,()->service.record(request()));verifyNoInteractions(refills,sensors);
    }
    @Test void offlineRejected() {
        authenticated(TENANT_ID);slot.getMachine().setConnectionStatus("OFFLINE");
        assertThrows(ResourceConflictException.class,()->service.record(request()));verifyNoInteractions(refills,sensors);
    }
}
