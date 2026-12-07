import type {
  PaymentStatus,
} from '../../../types/paymentApiTypes'

export const PAYMENT_STATUS_CONFIG: Record<
  PaymentStatus,
  {
    vi: string
    en: string
    descriptionVi: string
    descriptionEn: string
    className: string
  }
> = {
  PENDING: {
    vi: 'Chờ thanh toán',
    en: 'Pending',
    descriptionVi:
      'Giao dịch đang chờ kết quả thanh toán.',
    descriptionEn:
      'Waiting for the payment result.',
    className: 'bg-amber-50 text-amber-700',
  },

  SUCCESS: {
    vi: 'Thành công',
    en: 'Successful',
    descriptionVi:
      'Hệ thống đã ghi nhận thanh toán thành công.',
    descriptionEn:
      'The payment has been recorded as successful.',
    className: 'bg-green-50 text-green-700',
  },

  FAILED: {
    vi: 'Thất bại',
    en: 'Failed',
    descriptionVi:
      'Giao dịch thanh toán không thành công.',
    descriptionEn:
      'The payment transaction failed.',
    className: 'bg-red-50 text-red-700',
  },

  CANCELLED: {
    vi: 'Đã hủy',
    en: 'Cancelled',
    descriptionVi:
      'Giao dịch được ghi nhận đã hủy.',
    descriptionEn:
      'The payment has been recorded as cancelled.',
    className: 'bg-gray-100 text-gray-600',
  },

  EXPIRED: {
    vi: 'Hết hạn',
    en: 'Expired',
    descriptionVi:
      'Giao dịch đã hết thời hạn thanh toán.',
    descriptionEn:
      'The payment window has expired.',
    className: 'bg-gray-100 text-gray-600',
  },

  REFUNDED: {
    vi: 'Đã hoàn tiền',
    en: 'Refunded',
    descriptionVi:
      'Giao dịch được ghi nhận đã hoàn tiền.',
    descriptionEn:
      'The payment has been recorded as refunded.',
    className: 'bg-purple-50 text-purple-700',
  },
}

export function formatPaymentProvider(
  provider: string,
  language: 'vi' | 'en' = 'vi',
): string {
  if (provider.toUpperCase() === 'DEMO_GATEWAY') return language === 'vi' ? 'Cổng demo' : 'Demo gateway'
  if (provider.toUpperCase() === 'MOCK') {
    return language === 'vi'
      ? 'Thanh toán mô phỏng'
      : 'Mock Payment'
  }

  return provider
}

export const PAYMENT_STATUS_GROUPS = [
  {
    id: 'WAITING',
    vi: 'Chờ thanh toán',
    en: 'Awaiting payment',
    statuses: ['PENDING'],
  },
  {
    id: 'COMPLETED',
    vi: 'Thành công',
    en: 'Successful',
    statuses: ['SUCCESS'],
  },
  {
    id: 'ATTENTION',
    vi: 'Thất bại',
    en: 'Failed',
    statuses: ['FAILED'],
  },
  {
    id: 'CLOSED',
    vi: 'Đã kết thúc khác',
    en: 'Other closed payments',
    statuses: [
      'CANCELLED',
      'EXPIRED',
      'REFUNDED',
    ],
  },
] as const

export type PaymentStatusGroup =
  (typeof PAYMENT_STATUS_GROUPS)[number]['id']
