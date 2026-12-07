package com.scentstation.entity;

public enum AuditAction {
    CREATE_USER,
    CHANGE_USER_STATUS,
    REFILL_SLOT;

    public static final String ENTITY_USER = "USER";
    public static final String ENTITY_MACHINE_SLOT = "MACHINE_SLOT";
}
