package com.scentstation.service;
import com.scentstation.common.security.*;
import com.scentstation.dto.request.*;
import com.scentstation.entity.*;
import com.scentstation.mapper.ProductMapper;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class ProductAuditTest {
    private final ProductRepository repository = mock(ProductRepository.class);
    private final TenantRepository tenants = mock(TenantRepository.class);
    private final CurrentUserService users = mock(CurrentUserService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final ProductService service = new ProductService(repository, tenants, mock(ProductMapper.class), users, audit);
    @BeforeEach void setup() { when(users.getCurrentUser()).thenReturn(new CurrentUserPrincipal(4L,"admin",2L,"T2",Set.of("BRAND_ADMIN"))); }
    private Product existing(String name, String status) {
        Product e = new Product(); org.springframework.test.util.ReflectionTestUtils.setField(e, "id", 9L); e.setTenantId(2L); e.setName(name); e.setStatus(status); e.setPrice(new BigDecimal("5000")); e.setVolumePerSprayMl(new BigDecimal("0.12"));
        when(repository.findByIdAndTenantId(9L,2L)).thenReturn(Optional.of(e));
        return e;
    }
    @Test void createRecordsAudit() {
        Tenant tenant = new Tenant(); tenant.setStatus("ACTIVE"); when(tenants.findById(2L)).thenReturn(Optional.of(tenant));
        when(repository.save(any(Product.class))).thenAnswer(i -> { Product e=i.getArgument(0); org.springframework.test.util.ReflectionTestUtils.setField(e, "id", 9L); return e; });
        service.create(new CreateProductRequest(2L,"SKU","Name",null,null,null,new BigDecimal("5000"),new BigDecimal("0.12"),null));
        verify(audit).record(AuditAction.CREATE_PRODUCT,"PRODUCT",9L,2L,4L,null,Map.of("status","ACTIVE"));
    }
    @Test void updateRecordsOnlyChangeFlag() {
        var e=existing("Old","ACTIVE"); when(repository.save(e)).thenReturn(e);
        service.update(9L,new UpdateProductRequest("New",null,null,null,new BigDecimal("5000"),new BigDecimal("0.12")));
        verify(audit).record(AuditAction.UPDATE_PRODUCT,"PRODUCT",9L,2L,4L,null,Map.of("configurationChanged",true));
    }
    @Test void unchangedUpdateDoesNotRecord() {
        var e=existing("New","ACTIVE"); when(repository.save(e)).thenReturn(e);
        service.update(9L,new UpdateProductRequest("New",null,null,null,new BigDecimal("5000"),new BigDecimal("0.12"))); verifyNoInteractions(audit);
    }
    @Test void deactivateRecordsTransition() {
        existing("Old","ACTIVE"); service.delete(9L);
        verify(audit).record(AuditAction.DEACTIVATE_PRODUCT,"PRODUCT",9L,2L,4L,Map.of("status","ACTIVE"),Map.of("status","INACTIVE"));
    }
    @Test void repeatedDeactivateDoesNotRecord() { existing("Old","INACTIVE"); service.delete(9L); verifyNoInteractions(audit); }
    @Test void foreignResourceDoesNotRecord() {
        assertThrows(com.scentstation.exception.ResourceNotFoundException.class, () -> service.delete(9L)); verifyNoInteractions(audit);
    }
}
