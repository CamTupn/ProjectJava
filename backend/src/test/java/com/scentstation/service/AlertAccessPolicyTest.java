package com.scentstation.service;

import com.scentstation.entity.AlertType;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class AlertAccessPolicyTest {
    @Test void roleMatrix() {
        for (AlertType type : AlertType.values()) {
            assertTrue(AlertAccessPolicy.canResolve(Set.of("OPERATIONS_MANAGER"), type));
            assertFalse(AlertAccessPolicy.canResolve(Set.of("BRAND_ADMIN"), type));
            assertFalse(AlertAccessPolicy.canResolve(Set.of("PLATFORM_SUPER_ADMIN"), type));
            assertEquals(Set.of(AlertType.MACHINE_OFFLINE, AlertType.DEVICE_ERROR, AlertType.INVENTORY_MISMATCH).contains(type),
                    AlertAccessPolicy.canResolve(Set.of("TECHNICIAN"), type));
            assertEquals(Set.of(AlertType.LOW_STOCK, AlertType.EMPTY_SLOT, AlertType.INVENTORY_MISMATCH).contains(type),
                    AlertAccessPolicy.canResolve(Set.of("INVENTORY_STAFF"), type));
        }
        assertTrue(AlertAccessPolicy.canDismiss(Set.of("OPERATIONS_MANAGER")));
        assertFalse(AlertAccessPolicy.canDismiss(Set.of("TECHNICIAN", "INVENTORY_STAFF")));
    }
}
