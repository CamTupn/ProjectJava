export type MaintenanceStatus = 'OPEN' | 'IN_PROGRESS' | 'ON_HOLD' | 'RESOLVED' | 'CLOSED' | 'CANCELLED'
export type MaintenancePriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export interface MaintenanceMachineSummary { id: number; machineCode: string }
export interface MaintenanceAlertSummary { id: number; title: string; status: string }
export interface MaintenanceUserSummary { id: number; fullName: string }
export interface MaintenanceTicket {
  id: number
  tenantId: number
  machineId: number
  alertId: number | null
  reportedByUserId: number | null
  assignedToUserId: number | null
  title: string
  description: string
  priority: MaintenancePriority
  status: MaintenanceStatus
  openedAt: string
  startedAt: string | null
  resolvedAt: string | null
  createdAt: string
  updatedAt: string
  machine: MaintenanceMachineSummary | null
  alert: MaintenanceAlertSummary | null
  reporter: MaintenanceUserSummary | null
  assignee: MaintenanceUserSummary | null
  resolutionDescription: string | null
  result: string | null
}
export interface MaintenanceLog {
  id: number
  ticketId: number
  performedByUserId: number | null
  performedByName?: string | null
  action: string
  description: string | null
  createdAt: string
}
export interface MaintenanceFilters {
  tenantId?: number
  machineId?: number
  technicianId?: number
  status?: MaintenanceStatus
  priority?: MaintenancePriority
  from?: string
  to?: string
  page?: number
  size?: number
  sort?: string
}
export interface CreateMaintenanceRequest { machineId: number; alertId?: number; title: string; description: string; priority?: MaintenancePriority }
export interface AssignMaintenanceRequest { technicianId: number }
export interface MaintenanceLogRequest { description: string }
export interface ResolveMaintenanceRequest { description: string; result: string }
export interface CloseMaintenanceRequest { note?: string }
export interface CancelMaintenanceRequest { reason: string }
