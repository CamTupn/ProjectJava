import type { OrderStatus } from '../../../types/orderApiTypes'

import {
  ORDER_STATUS_CONFIG,
  ORDER_STATUS_DESCRIPTION,
} from './orderUtils'

interface OrderStatusBadgeProps {
  status: OrderStatus
  language?: 'vi' | 'en'
}

export default function OrderStatusBadge({
  status,
  language = 'vi',
}: OrderStatusBadgeProps) {
  const config = ORDER_STATUS_CONFIG[status]
  const description = ORDER_STATUS_DESCRIPTION[status]

  return (
    <span
      title={description?.[language] ?? status}
      className={`inline-flex items-center whitespace-nowrap rounded-full px-3 py-1 text-xs font-medium ${
        config?.className ?? 'bg-gray-100 text-gray-600'
      }`}
    >
      {config?.[language] ?? status}
    </span>
  )
}
