package com.scentstation.dto.request;

import jakarta.validation.constraints.*;

public record AssignMaintenanceRequest(@NotNull @Positive Long technicianId) {}
