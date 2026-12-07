export const PAYMENT_STATUSES = [
  'PENDING',
  'SUCCESS',
  'FAILED',
  'CANCELLED',
  'EXPIRED',
  'REFUNDED',
] as const

export type PaymentStatus =
  (typeof PAYMENT_STATUSES)[number]

export interface PaymentResponse {
  id: number
  orderId: number
  paymentRef: string
  provider: string
  amount: number
  currency: string
  status: PaymentStatus
  gatewayTransactionId: string | null
  paidAt: string | null
  createdAt: string | null
}

export interface PaymentFilters {
  orderId?: number
  status?: PaymentStatus
}
