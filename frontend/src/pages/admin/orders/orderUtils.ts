import type { OrderStatus } from '../../../types/orderApiTypes'

export const ORDER_STATUS_CONFIG: Record<
  OrderStatus,
  {
    vi: string
    en: string
    className: string
  }
> = {
  PENDING_PAYMENT: {
    vi: 'Chờ thanh toán',
    en: 'Pending Payment',
    className: 'bg-amber-50 text-amber-700',
  },
  PAID: {
    vi: 'Đã thanh toán',
    en: 'Paid',
    className: 'bg-blue-50 text-blue-700',
  },
  DISPENSING: {
    vi: 'Đang xịt nước hoa',
    en: 'Dispensing',
    className: 'bg-indigo-50 text-indigo-700',
  },
  DISPENSED: {
    vi: 'Hoàn thành',
    en: 'Dispensed',
    className: 'bg-green-50 text-green-700',
  },
  FAILED: {
    vi: 'Thất bại',
    en: 'Failed',
    className: 'bg-red-50 text-red-700',
  },
  EXPIRED: {
    vi: 'Hết hạn',
    en: 'Expired',
    className: 'bg-gray-100 text-gray-600',
  },
  REFUNDED: {
    vi: 'Đã hoàn tiền',
    en: 'Refunded',
    className: 'bg-purple-50 text-purple-700',
  },
  REVIEW: {
    vi: 'Cần đối soát',
    en: 'Requires Review',
    className: 'bg-orange-50 text-orange-700',
  },
}

export function formatOrderCurrency(
  amount: number,
  currency = 'VND',
  locale = 'vi-VN',
): string {
  return new Intl.NumberFormat(locale, {
    style: 'currency',
    currency,
  }).format(amount)
}

export function formatOrderDate(
  value: string | null | undefined,
  language: 'vi' | 'en' = 'vi',
): string {
  if (!value) return '—'

  const hasTimezone = /(?:Z|[+-]\d{2}:\d{2})$/i.test(value)

  const date = new Date(
    hasTimezone ? value : `${value}Z`,
  )

  if (Number.isNaN(date.getTime())) return value

  return new Intl.DateTimeFormat(
    language === 'vi' ? 'vi-VN' : 'en-GB',
    {
      timeZone: 'Asia/Ho_Chi_Minh',
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    },
  ).format(date)
}

export const ORDER_STATUS_DESCRIPTION: Record<
  OrderStatus,
  { vi: string; en: string }
> = {
  PENDING_PAYMENT: {
    vi: 'Đơn hàng đang chờ khách hàng thanh toán.',
    en: 'Waiting for customer payment.',
  },
  PAID: {
    vi: 'Thanh toán thành công, đang chờ thực hiện lệnh xịt.',
    en: 'Payment successful. Waiting for dispensing.',
  },
  DISPENSING: {
    vi: 'Thiết bị đang thực hiện lệnh xịt nước hoa.',
    en: 'The device is processing the dispense command.',
  },
  DISPENSED: {
    vi: 'Thiết bị đã xác nhận xịt nước hoa thành công.',
    en: 'The device confirmed successful dispensing.',
  },
  FAILED: {
    vi: 'Đơn hàng xử lý thất bại. Cần kiểm tra nguyên nhân và tình trạng thanh toán.',
    en: 'Order processing failed. Check the cause and payment status.',
  },
  EXPIRED: {
    vi: 'Đơn hàng đã hết thời gian thanh toán.',
    en: 'The payment window has expired.',
  },
  REFUNDED: {
    vi: 'Đơn hàng được ghi nhận đã hoàn tiền.',
    en: 'The order has been recorded as refunded.',
  },
  REVIEW: {
    vi: 'Đơn hàng có bất thường cần đối soát. Không tự động gửi lại lệnh xịt.',
    en: 'The order requires reconciliation. Do not automatically repeat dispensing.',
  },
}

export const ORDER_STATUS_GROUPS = [
  {
    id: 'WAITING',
    vi: 'Chờ thanh toán',
    en: 'Awaiting payment',
    statuses: ['PENDING_PAYMENT'],
  },
  {
    id: 'PROCESSING',
    vi: 'Đang xử lý',
    en: 'Processing',
    statuses: ['PAID', 'DISPENSING'],
  },
  {
    id: 'COMPLETED',
    vi: 'Hoàn thành',
    en: 'Completed',
    statuses: ['DISPENSED'],
  },
  {
    id: 'ATTENTION',
    vi: 'Cần xử lý',
    en: 'Requires attention',
    statuses: ['FAILED', 'REVIEW'],
  },
  {
    id: 'CLOSED',
    vi: 'Đã kết thúc khác',
    en: 'Other closed orders',
    statuses: ['EXPIRED', 'REFUNDED'],
  },
] as const

export type OrderStatusGroup =
  (typeof ORDER_STATUS_GROUPS)[number]['id']
