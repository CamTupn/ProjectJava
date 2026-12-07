export interface ScopeRow { tenantId: number; tenantName: string | null; tenantCode: string | null; locationName: string | null; machineId: number; machineCode: string | null; locationId?: number | null }
export interface ScopeValue { tenant: string; location: string; machine: string }
export const emptyScope: ScopeValue = { tenant: '', location: '', machine: '' }
export function locationKey(row: ScopeRow) { return row.locationId != null ? `id:${row.locationId}` : row.locationName ? `name:${row.tenantId}:${row.locationName}` : '' }
export function matchesScope(row: ScopeRow, value: ScopeValue) { return (!value.tenant || String(row.tenantId) === value.tenant) && (!value.location || locationKey(row) === value.location) && (!value.machine || String(row.machineId) === value.machine) }
