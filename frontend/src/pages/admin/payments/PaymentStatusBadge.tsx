import type {
  PaymentStatus,
} from '../../../types/paymentApiTypes'

import {
  PAYMENT_STATUS_CONFIG,
} from './paymentUtils'

interface PaymentStatusBadgeProps {
  status: PaymentStatus
  language?: 'vi' | 'en'
}

export default function PaymentStatusBadge({
  status,
  language = 'vi',
}: PaymentStatusBadgeProps) {
  const config = PAYMENT_STATUS_CONFIG[status]

  const description =
    language === 'vi'
      ? config?.descriptionVi
      : config?.descriptionEn

  return (
    <span
      title={description ?? status}
      className={`inline-flex items-center whitespace-nowrap rounded-full px-3 py-1 text-xs font-medium ${
        config?.className ??
        'bg-gray-100 text-gray-600'
      }`}
    >
      {config?.[language] ?? status}
    </span>
  )
}
