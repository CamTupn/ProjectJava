export const DISPENSE_STATUSES = ['PENDING', 'SENT', 'ACKNOWLEDGED', 'SUCCESS', 'FAILED', 'UNCERTAIN', 'CANCELLED'] as const
export type DispenseStatus = typeof DISPENSE_STATUSES[number]
export interface DispenseCommand {
  id: number
  commandToken: string
  orderId: number | null
  machineId: number
  slotId: number
  slotNumber?: number | null
  productName?: string | null
  acknowledgedAt?: string | null
  commandType: 'CUSTOMER_ORDER' | 'DIAGNOSTIC'
  volumeMl: number
  status: DispenseStatus
  createdAt: string
  sentAt: string | null
  completedAt: string | null
}
export interface DispenseExecution {
  id: number
  commandId: number
  executionStatus: 'SUCCESS' | 'FAILED' | 'UNCERTAIN'
  errorCode: string | null
  recordedAt: string
  volumeDispensedMl?: number | null
}
