package com.scentstation.dto.request;

import jakarta.validation.constraints.*;

public record CreateMaintenanceTicketRequest(@NotNull @Positive Long machineId, @Positive Long alertId, @NotBlank @Size(max=200) String title, @NotBlank @Size(max=4000) String description, @Pattern(regexp="LOW|MEDIUM|HIGH|CRITICAL") String priority) {}
