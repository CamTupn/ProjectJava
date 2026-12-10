package com.scentstation.service;

import com.scentstation.entity.AlertType;
import java.util.Set;

public final class AlertAccessPolicy {
    private AlertAccessPolicy() {}

    public static boolean canResolve(Set<String> roles, AlertType type) {
        if (roles.contains("OPERATIONS_MANAGER")) return true;
        if (type == null) return false;
        return switch (type) {
            case MACHINE_OFFLINE, DEVICE_ERROR -> roles.contains("TECHNICIAN");
            case LOW_STOCK, EMPTY_SLOT -> roles.contains("INVENTORY_STAFF");
            case INVENTORY_MISMATCH -> roles.contains("TECHNICIAN") || roles.contains("INVENTORY_STAFF");
        };
    }

    public static boolean canDismiss(Set<String> roles) {
        return roles.contains("OPERATIONS_MANAGER");
    }
}
