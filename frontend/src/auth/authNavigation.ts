import type { AuthUser, UserRole } from './authTypes'

export function getRoleHome(role: UserRole): string {
  switch (role) {
    case 'PLATFORM_SUPER_ADMIN':
      return '/admin'

    case 'BRAND_ADMIN':
      return '/tenant-admin/dashboard'

    case 'OPERATIONS_MANAGER':
      return '/operations/dashboard'

    case 'TECHNICIAN':
      return '/technician/dashboard'

    case 'INVENTORY_STAFF':
      return '/inventory/dashboard'
  }
}

export function getAuthHome(user: AuthUser): string {
  if (user.mustChangePassword) {
    return '/change-password'
  }

  return getRoleHome(user.role)
}

