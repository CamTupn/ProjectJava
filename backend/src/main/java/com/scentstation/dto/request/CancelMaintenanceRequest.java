package com.scentstation.dto.request;

import jakarta.validation.constraints.*;

public record CancelMaintenanceRequest(@NotBlank @Size(max=4000) String reason) {}
