package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.config.TimeConfig;
import com.scentstation.entity.Machine;
import com.scentstation.entity.Location;
import com.scentstation.repository.LocationRepository;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.MachineRepository;
import com.scentstation.repository.TenantRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

@Service
public class AnalyticsScopeService {

    public static final int MAX_RANGE_DAYS = 366;
    public static final String TIMEZONE_ID = TimeConfig.BUSINESS_ZONE.getId();

    private final CurrentUserService currentUserService;
    private final TenantRepository tenantRepository;
    private final MachineRepository machineRepository;
    private final Clock clock;
    private final LocationRepository locationRepository;

    public AnalyticsScopeService(
            CurrentUserService currentUserService,
            TenantRepository tenantRepository,
            MachineRepository machineRepository,
            Clock clock, LocationRepository locationRepository) {
        this.currentUserService = currentUserService;
        this.tenantRepository = tenantRepository;
        this.machineRepository = machineRepository;
        this.clock = clock;
        this.locationRepository = locationRepository;
    }

    public record ResolvedScope(
            Long tenantId,
            Long machineId,
            Long currentUserId,
            boolean platformSuperAdmin,
            boolean canViewMachines,
            boolean canViewOrders,
            boolean canViewFinancial,
            boolean canViewDispense,
            boolean canViewInventory,
            boolean canViewAlerts,
            boolean canViewMaintenance,
            boolean maintenanceOwnOnly,
            Long locationId
    ) {
        // maintenanceOwnOnly identifies a technician without a broader management role.
        // These dashboard permissions must not be used by ReportService.
        public boolean canViewMachineDashboard() {
            return canViewMachines || maintenanceOwnOnly;
        }

        public boolean canViewDispenseDashboard() {
            return canViewDispense || maintenanceOwnOnly;
        }
    }

    public record DateRange(
            LocalDate from,
            LocalDate to,
            LocalDateTime startUtc,
            LocalDateTime endUtc
    ) {
    }

    public ResolvedScope resolveScope(Long requestedTenantId, Long requestedMachineId, Long requestedLocationId) {
        CurrentUserPrincipal user = currentUserService.getCurrentUser();

        boolean isSuperAdmin = user.hasRole("PLATFORM_SUPER_ADMIN");
        boolean isBrandAdmin = user.hasRole("BRAND_ADMIN");
        boolean isOpsManager = user.hasRole("OPERATIONS_MANAGER");
        boolean isTechnician = user.hasRole("TECHNICIAN");
        boolean isInventoryStaff = user.hasRole("INVENTORY_STAFF");

        if (!isSuperAdmin && !isBrandAdmin && !isOpsManager && !isTechnician && !isInventoryStaff) {
            throw new AccessDeniedException("You do not have permission to access analytics");
        }

        if (requestedTenantId != null && requestedTenantId <= 0) {
            throw new IllegalArgumentException("tenantId must be a positive number");
        }
        if (requestedMachineId != null && requestedMachineId <= 0) {
            throw new IllegalArgumentException("machineId must be a positive number");
        }

        if (requestedLocationId != null && requestedLocationId <= 0) {
            throw new IllegalArgumentException("locationId must be a positive number");
        }

        Long effectiveTenantId;
        if (isSuperAdmin) {
            if (requestedTenantId != null && !tenantRepository.existsById(requestedTenantId)) {
                throw new ResourceNotFoundException("Tenant not found: " + requestedTenantId);
            }
            effectiveTenantId = requestedTenantId;
        } else {
            Long userTenantId = user.tenantId();
            if (userTenantId == null) {
                throw new AccessDeniedException("A tenant-scoped account is required");
            }
            if (requestedTenantId != null && !requestedTenantId.equals(userTenantId)) {
                throw new AccessDeniedException("Cross-tenant access is not allowed");
            }
            effectiveTenantId = userTenantId;
        }

        if (requestedLocationId != null) {
            Location location = locationRepository.findById(requestedLocationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Location not found: " + requestedLocationId));
            if (effectiveTenantId != null && !effectiveTenantId.equals(location.getTenantId())) {
                if (isSuperAdmin) {
                    throw new ResourceNotFoundException("Location not found in selected tenant");
                }
                throw new AccessDeniedException("Location belongs to a different tenant");
            }
            effectiveTenantId = location.getTenantId();
        }

        if (requestedMachineId != null) {
            Machine machine = machineRepository.findById(requestedMachineId)
                    .orElseThrow(() -> new ResourceNotFoundException("Machine not found: " + requestedMachineId));
            if (effectiveTenantId != null && !effectiveTenantId.equals(machine.getTenantId())) {
                if (isSuperAdmin) {
                    throw new ResourceNotFoundException(
                            "Machine " + requestedMachineId + " not found in tenant " + effectiveTenantId);
                }
                throw new AccessDeniedException("Machine belongs to a different tenant");
            }
            if (requestedLocationId != null && (machine.getLocation() == null
                    || !requestedLocationId.equals(machine.getLocation().getId()))) {
                throw new ResourceNotFoundException("Machine not found in selected location");
            }
        }

        boolean canViewMachines = isSuperAdmin || isBrandAdmin || isOpsManager;
        boolean canViewOrders = isSuperAdmin || isBrandAdmin || isOpsManager;
        boolean canViewFinancial = isSuperAdmin || isBrandAdmin;
        boolean canViewDispense = isSuperAdmin || isBrandAdmin || isOpsManager;
        boolean canViewInventory = isSuperAdmin || isBrandAdmin || isOpsManager || isInventoryStaff;
        boolean canViewAlerts = isSuperAdmin || isBrandAdmin || isOpsManager;
        boolean canViewMaintenance = isSuperAdmin || isBrandAdmin || isOpsManager || isTechnician;
        boolean maintenanceOwnOnly = isTechnician && !isSuperAdmin && !isBrandAdmin && !isOpsManager;

        return new ResolvedScope(
                effectiveTenantId,
                requestedMachineId,
                user.userId(),
                isSuperAdmin,
                canViewMachines,
                canViewOrders,
                canViewFinancial,
                canViewDispense,
                canViewInventory,
                canViewAlerts,
                canViewMaintenance,
                maintenanceOwnOnly,
                requestedLocationId
        );
    }

    public DateRange resolveDateRange(LocalDate from, LocalDate to, int defaultDaysBackIfBothNull) {
        if ((from == null) != (to == null)) {
            throw new IllegalArgumentException("Both 'from' and 'to' parameters must be provided together");
        }

        LocalDate effectiveFrom;
        LocalDate effectiveTo;
        if (from == null) {
            LocalDate today = LocalDate.now(clock);
            effectiveTo = today;
            effectiveFrom = defaultDaysBackIfBothNull <= 0 ? today : today.minusDays(defaultDaysBackIfBothNull);
        } else {
            effectiveFrom = from;
            effectiveTo = to;
        }

        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new IllegalArgumentException("'from' date must be on or before 'to' date");
        }

        long daysInclusive = ChronoUnit.DAYS.between(effectiveFrom, effectiveTo) + 1;
        if (daysInclusive > MAX_RANGE_DAYS) {
            throw new IllegalArgumentException(
                    "Date range cannot exceed " + MAX_RANGE_DAYS + " days");
        }

        ZonedDateTime startZoned = effectiveFrom.atStartOfDay(TimeConfig.BUSINESS_ZONE);
        ZonedDateTime endZoned = effectiveTo.plusDays(1).atStartOfDay(TimeConfig.BUSINESS_ZONE);

        LocalDateTime startUtc = startZoned.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        LocalDateTime endUtc = endZoned.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();

        return new DateRange(effectiveFrom, effectiveTo, startUtc, endUtc);
    }

    public void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("size must be between 1 and 100");
        }
    }
}
