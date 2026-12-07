export type UserRole =
  | 'PLATFORM_SUPER_ADMIN'
  | 'BRAND_ADMIN'
  | 'OPERATIONS_MANAGER'
  | 'TECHNICIAN'
  | 'INVENTORY_STAFF'

export interface AuthUser {
  id: string
  name: string
  username: string
  email: string
  role: UserRole
  roles: UserRole[]
  tenantId: number | null
  tenantCode: string | null
  tenantName: string | null
  mustChangePassword: boolean
}

