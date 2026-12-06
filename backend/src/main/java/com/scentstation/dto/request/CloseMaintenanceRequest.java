package com.scentstation.dto.request;

import jakarta.validation.constraints.*;

public record CloseMaintenanceRequest(@Size(max=4000) String note) {}
