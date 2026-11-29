export type LocationStatus = 'ACTIVE' | 'INACTIVE'
export interface Location {
  id: number
  tenantId: number
  name: string
  address: string
  description: string | null
  status: LocationStatus
  createdAt: string
  updatedAt: string
}
export interface UpdateLocationRequest {
  name: string
  address: string
  description: string
}
export interface CreateLocationRequest extends UpdateLocationRequest {
  tenantId?: number
  status?: LocationStatus
}
export const LOCATION_STATUS_LABELS: Record<LocationStatus, string> = {
  ACTIVE: 'Đang hoạt động / Active',
  INACTIVE: 'Ngừng hoạt động / Inactive',
}
