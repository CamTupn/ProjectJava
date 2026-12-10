import type { AlertAction, AlertStatus } from '../../../types/alertApiTypes'
export const alertStatuses: AlertStatus[] = ['OPEN','ACKNOWLEDGED','RESOLVED','DISMISSED']
export function allowedActions(status: AlertStatus): AlertAction[] { return status==='OPEN'?['acknowledge','resolve','dismiss']:status==='ACKNOWLEDGED'?['resolve','dismiss']:[] }
export function actionLabel(action: AlertAction, vi: boolean) { return vi?{acknowledge:'Tiếp nhận',resolve:'Đã xử lý',dismiss:'Bỏ qua'}[action]:{acknowledge:'Acknowledge',resolve:'Resolve',dismiss:'Dismiss'}[action] }

export const alertTypes = ['LOW_STOCK','EMPTY_SLOT','MACHINE_OFFLINE','DEVICE_ERROR','INVENTORY_MISMATCH']
export const alertSeverities = ['INFO','WARNING','ERROR','CRITICAL']
export function roleActions(status: AlertStatus, type: string, roles: string[]): AlertAction[] {
  if (!roles.some(role=>['OPERATIONS_MANAGER','TECHNICIAN','INVENTORY_STAFF'].includes(role))) return []
  const resolve = roles.includes('OPERATIONS_MANAGER') || (roles.includes('TECHNICIAN') && ['MACHINE_OFFLINE','DEVICE_ERROR','INVENTORY_MISMATCH'].includes(type)) || (roles.includes('INVENTORY_STAFF') && ['LOW_STOCK','EMPTY_SLOT','INVENTORY_MISMATCH'].includes(type))
  return allowedActions(status).filter(a=>a==='acknowledge'||(a==='resolve'&&resolve)||(a==='dismiss'&&roles.includes('OPERATIONS_MANAGER')))
}
