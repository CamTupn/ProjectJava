export const ORDER_STATUSES = [
  'PENDING_PAYMENT',
  'PAID',
  'DISPENSING',
  'DISPENSED',
  'FAILED',
  'EXPIRED',
  'REFUNDED',
  'REVIEW',
] as const

export type OrderStatus = (typeof ORDER_STATUSES)[number]

export interface OrderResponse {
  id: number
  tenantId: number
  machineId: number
  slotId: number
  productId: number
  productName: string
  unitPrice: number
  currency: string
  status: OrderStatus
  expiresAt: string | null
  createdAt: string
  updatedAt: string | null

  tenantName: string | null
  tenantCode: string | null
  machineCode: string | null
  locationName: string | null
  slotNumber: number | null
}

export interface OrderFilters {
  machineId?: number
  status?: OrderStatus
}
