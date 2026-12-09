package com.scentstation.service;
import com.scentstation.common.security.*;
import com.scentstation.dto.request.*;
import com.scentstation.entity.*;
import com.scentstation.mapper.LocationMapper;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class LocationAuditTest {
    private final LocationRepository repository = mock(LocationRepository.class);
    private final TenantRepository tenants = mock(TenantRepository.class);
    private final CurrentUserService users = mock(CurrentUserService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final LocationService service = new LocationService(repository, tenants, mock(LocationMapper.class), users, audit);
    @BeforeEach void setup() { when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(4L,"admin",2L,"T2",Set.of("BRAND_ADMIN"))); }
    private Location existing(String name, String status) {
        Location e = new Location(); e.setId(9L); e.setTenantId(2L); e.setName(name); e.setStatus(status); e.setAddress("Address");
        when(repository.findByIdAndTenantId(9L,2L)).thenReturn(Optional.of(e));
        return e;
    }
    @Test void createRecordsAudit() {
        Tenant tenant = new Tenant(); tenant.setStatus("ACTIVE"); when(tenants.findById(2L)).thenReturn(Optional.of(tenant));
        when(repository.save(any(Location.class))).thenAnswer(i -> { Location e=i.getArgument(0); e.setId(9L); return e; });
        service.create(new CreateLocationRequest(2L,"Name","Address",null,null));
        verify(audit).record(AuditAction.CREATE_LOCATION,"LOCATION",9L,2L,4L,null,Map.of("status","ACTIVE"));
    }
    @Test void updateRecordsOnlyChangeFlag() {
        var e=existing("Old","ACTIVE"); when(repository.save(e)).thenReturn(e);
        service.update(9L,new UpdateLocationRequest("New","Address",null));
        verify(audit).record(AuditAction.UPDATE_LOCATION,"LOCATION",9L,2L,4L,null,Map.of("configurationChanged",true));
    }
    @Test void unchangedUpdateDoesNotRecord() {
        var e=existing("New","ACTIVE"); when(repository.save(e)).thenReturn(e);
        service.update(9L,new UpdateLocationRequest("New","Address",null)); verifyNoInteractions(audit);
    }
    @Test void deactivateRecordsTransition() {
        existing("Old","ACTIVE"); service.delete(9L);
        verify(audit).record(AuditAction.DEACTIVATE_LOCATION,"LOCATION",9L,2L,4L,Map.of("status","ACTIVE"),Map.of("status","INACTIVE"));
    }
    @Test void repeatedDeactivateDoesNotRecord() { existing("Old","INACTIVE"); service.delete(9L); verifyNoInteractions(audit); }
    @Test void foreignResourceDoesNotRecord() {
        assertThrows(com.scentstation.exception.ResourceNotFoundException.class, () -> service.delete(9L)); verifyNoInteractions(audit);
    }
}
