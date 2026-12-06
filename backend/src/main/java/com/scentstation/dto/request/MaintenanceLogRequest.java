package com.scentstation.dto.request;

import jakarta.validation.constraints.*;

public record MaintenanceLogRequest(@NotBlank @Size(max=4000) String description) {}
