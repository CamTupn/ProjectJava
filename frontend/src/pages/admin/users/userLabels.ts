import type { UserRole } from '../../../auth/authTypes'
import { USER_ROLE_LABELS, type UserStatus } from '../../../types/user'
const roles: Record<UserRole, string> = {
  PLATFORM_SUPER_ADMIN: 'Quản trị hệ thống', BRAND_ADMIN: 'Quản trị thương hiệu',
  OPERATIONS_MANAGER: 'Quản lý vận hành', TECHNICIAN: 'Kỹ thuật viên', INVENTORY_STAFF: 'Nhân viên kho',
}
const statuses = { ACTIVE: ['Đang hoạt động', 'Active'], LOCKED: ['Đã khóa', 'Locked'], INACTIVE: ['Ngừng hoạt động', 'Inactive'] } as const
export const roleLabel = (role: UserRole, lang: 'vi' | 'en') => (lang === 'vi' ? roles[role] : USER_ROLE_LABELS[role]) ?? role
export const statusLabel = (status: UserStatus, lang: 'vi' | 'en') => statuses[status]?.[lang === 'vi' ? 0 : 1] ?? status
