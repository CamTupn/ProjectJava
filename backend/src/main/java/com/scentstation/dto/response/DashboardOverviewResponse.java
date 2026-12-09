package com.scentstation.dto.response;

import java.time.LocalDate;

public record DashboardOverviewResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        MachineDashboardResponse machines,
        OrderDashboardResponse orders,
        RevenueDashboardResponse revenue,
        DispenseDashboardResponse dispense,
        InventoryDashboardResponse inventory,
        AlertDashboardResponse alerts,
        MaintenanceDashboardResponse maintenance
) {
}
