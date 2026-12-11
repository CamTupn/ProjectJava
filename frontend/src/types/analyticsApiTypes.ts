export type ReportGroupBy = 'DAY' | 'MONTH'
export interface AnalyticsScope { tenantId?: number; locationId?: number; machineId?: number }
export interface DashboardFilters extends AnalyticsScope { from?: string; to?: string }
export interface ReportFilters extends DashboardFilters { groupBy?: ReportGroupBy }
export interface MachineReportFilters extends DashboardFilters { page?: number; size?: number; sortBy?: 'id' | 'machineCode' | 'connectionStatus' | 'operationalStatus'; sortDir?: 'ASC' | 'DESC' }
export interface TenantReportFilters { tenantId?: number; from?: string; to?: string; page?: number; size?: number }

export interface AlertDashboardResponse {
  total: number
  open: number
  acknowledged: number
  resolved: number
  dismissed: number
  bySeverity: Record<string, number>
  byType: Record<string, number>
}

export interface DashboardOverviewResponse {
  from: string
  to: string
  timezone: string
  machines: MachineDashboardResponse | null
  orders: OrderDashboardResponse | null
  revenue: RevenueDashboardResponse | null
  dispense: DispenseDashboardResponse | null
  inventory: InventoryDashboardResponse | null
  alerts: AlertDashboardResponse | null
  maintenance: MaintenanceDashboardResponse | null
}

export interface DispenseDashboardResponse {
  from: string
  to: string
  timezone: string
  filterTimestamp: string
  successRateUnit: string
  total: number
  success: number
  failed: number
  uncertain: number
  processing: number
  cancelled: number
  successRate: number
  byCommandType: Record<string, DispenseTypeSummary>
}

export interface DispenseReportResponse {
  from: string
  to: string
  groupBy: ReportGroupBy
  timezone: string
  filterTimestamp: string
  successRateUnit: string
  total: number
  success: number
  failed: number
  uncertain: number
  processing: number
  cancelled: number
  successRate: number
  items: DispenseBucketItem[]
  byCommandType: Record<string, DispenseTypeSummary>
}

export interface DispenseBucketItem {
  date: string
  total: number
  success: number
  failed: number
  uncertain: number
  processing: number
  cancelled: number
  successRate: number
  byCommandType: Record<string, DispenseTypeSummary>
}

export interface DispenseTypeSummary {
  total: number
  success: number
  failed: number
  uncertain: number
  processing: number
  cancelled: number
  successRate: number
}

export interface InventoryDashboardResponse {
  totalSlots: number
  healthySlots: number
  lowStockSlots: number
  emptySlots: number
  unassignedOrInactiveSlots: number
  refillNeeded: RefillNeededSlot[]
}

export interface RefillNeededSlot {
  machineId: number
  machineCode: string
  slotId: number
  slotNumber: number
  productId: number
  productName: string
  currentVolumeMl: number
  capacityMl: number
  lowStockThresholdMl: number
  stockState: string
}

export interface MachineDashboardResponse {
  total: number
  online: number
  offline: number
  byOperationalStatus: Record<string, number>
}

export interface MachinePerformanceItemResponse {
  machineId: number
  machineCode: string
  tenantId: number
  connectionStatus: string
  operationalStatus: string
  orderCount: number
  successfulPaymentCount: number | null
  successfulPaymentAmount: number | null
  currency: string | null
  dispenseTotal: number
  dispenseSuccess: number
  dispenseFailed: number
  dispenseUncertain: number
  dispenseProcessing: number
  dispenseSuccessRate: number
  alertCount: number
  openAlertCount: number
  byCommandType: Record<string, DispenseTypeSummary>
}

export interface MaintenanceDashboardResponse {
  scope: string
  total: number
  openUnassigned: number
  openAssigned: number
  inProgress: number
  onHold: number
  resolved: number
  closed: number
  cancelled: number
  assignedToCurrentTechnician: number
  byStatus: Record<string, number>
}

export interface OrderDashboardResponse {
  from: string
  to: string
  timezone: string
  filterTimestamp: string
  total: number
  byStatus: Record<string, number>
}

export interface OrderReportResponse {
  from: string
  to: string
  groupBy: ReportGroupBy
  timezone: string
  filterTimestamp: string
  total: number
  byStatus: Record<string, number>
  items: OrderBucketItem[]
}

export interface OrderBucketItem {
  date: string
  total: number
  byStatus: Record<string, number>
}

export interface PageResponse<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface RevenueDashboardResponse {
  from: string
  to: string
  timezone: string
  filterTimestamp: string
  currency: string | null
  successfulPaymentCount: number
  successfulPaymentAmount: number | null
  byCurrency: CurrencyTotal[]
  refundedPaymentCount: number
  refundedPaymentAmount: number | null
  refundedByCurrency: CurrencyTotal[]
  byProvider: ProviderTotal[]
}

export interface ProviderTotal {
  provider: string
  classification: string
  status: string
  currency: string | null
  count: number
  amount: number
}

export interface CurrencyTotal {
  currency: string | null
  count: number
  amount: number
}

export interface RevenueReportResponse {
  from: string
  to: string
  groupBy: ReportGroupBy
  timezone: string
  filterTimestamp: string
  currency: string | null
  successfulPaymentAmount: number | null
  successfulPaymentCount: number
  byCurrency: CurrencyTotal[]
  items: RevenueBucketItem[]
}

export interface RevenueBucketItem {
  date: string
  currency: string | null
  amount: number
  count: number
}

export interface TenantReportItemResponse {
  tenantId: number
  tenantCode: string
  tenantName: string
  tenantStatus: string
  machineTotal: number
  machineOnline: number
  orderCount: number
  successfulPaymentCount: number
  successfulPaymentAmount: number | null
  currency: string | null
}
