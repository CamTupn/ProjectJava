package com.scentstation.dto.request;

import jakarta.validation.constraints.*;

public record ResolveMaintenanceRequest(@NotBlank @Size(max=4000) String description, @NotBlank @Size(max=4000) String result) {}
