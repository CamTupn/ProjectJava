import WorkflowPanel from '../../../components/workflow/WorkflowPanel'
import {
  X,
  Building2,
  Cpu,
  MapPin,
  Layers,
  Droplets,
  Wallet,
  CalendarDays,
  Clock,
  Info,
} from 'lucide-react'

import type { OrderResponse } from '../../../types/orderApiTypes'

import OrderStatusBadge from './OrderStatusBadge'

import {
  formatOrderCurrency,
  formatOrderDate,
  ORDER_STATUS_DESCRIPTION,
} from './orderUtils'

interface OrderDetailProps {
  order: OrderResponse | null
  onClose: () => void
  language?: 'vi' | 'en'
}

export default function OrderDetail({
  order,
  onClose,
  language = 'vi',
}: OrderDetailProps) {
  if (!order) return null

  const isVi = language === 'vi'
  const locale = isVi ? 'vi-VN' : 'en-US'

  const fields = [
    {
      icon: Building2,
      label: isVi ? 'Thương hiệu' : 'Brand',
      value: order.tenantName ?? `#${order.tenantId}`,
      subValue: order.tenantCode,
    },
    {
      icon: Cpu,
      label: isVi ? 'Máy nước hoa' : 'Machine',
      value: order.machineCode ?? `#${order.machineId}`,
      subValue: `ID: ${order.machineId}`,
    },
    {
      icon: MapPin,
      label: isVi ? 'Địa điểm' : 'Location',
      value:
        order.locationName ??
        (isVi ? 'Chưa cập nhật' : 'Not available'),
    },
    {
      icon: Layers,
      label: isVi ? 'Khe chứa' : 'Slot',
      value:
        order.slotNumber != null
          ? `${isVi ? 'Khe số' : 'Slot'} ${order.slotNumber}`
          : `ID: ${order.slotId}`,
    },
    {
      icon: Droplets,
      label: isVi ? 'Nước hoa' : 'Fragrance',
      value: order.productName,
    },
    {
      icon: Wallet,
      label: isVi ? 'Số tiền đơn hàng' : 'Order amount',
      value: formatOrderCurrency(
        order.unitPrice,
        order.currency,
        locale,
      ),
    },
    {
      icon: CalendarDays,
      label: isVi ? 'Ngày tạo' : 'Created at',
      value: formatOrderDate(order.createdAt, language),
    },
    {
      icon: Clock,
      label: isVi ? 'Hết hạn lúc' : 'Expires at',
      value: formatOrderDate(order.expiresAt, language),
    },
    {
      icon: Clock,
      label: isVi ? 'Cập nhật lần cuối' : 'Updated at',
      value: formatOrderDate(order.updatedAt, language),
    },
  ]

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="order-detail-title"
        className="flex max-h-[90vh] w-full max-w-3xl flex-col overflow-hidden rounded-2xl bg-white shadow-xl"
      >
        <div className="flex items-center justify-between border-b border-gray-100 px-6 py-5">
          <div>
            <h2
              id="order-detail-title"
              className="text-xl font-bold text-gray-900"
            >
              {isVi ? 'Chi tiết đơn hàng' : 'Order details'}
            </h2>

            <p className="mt-1 text-sm text-gray-500">
              #{order.id}
            </p>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label={isVi ? 'Đóng' : 'Close'}
            className="rounded-lg p-2 text-gray-500 hover:bg-gray-100"
          >
            <X size={22} />
          </button>
        </div>

        <div className="space-y-5 overflow-y-auto p-6">
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-indigo-50 p-5">
            <div>
              <p className="text-sm text-gray-500">
                {isVi ? 'Mã đơn hàng' : 'Order ID'}
              </p>

              <p className="mt-1 text-xl font-bold text-indigo-700">
                #{order.id}
              </p>
            </div>

            <OrderStatusBadge
              status={order.status}
              language={language}
            />
          </div>

          <div className="flex items-start gap-3 rounded-xl border border-indigo-100 bg-indigo-50/50 p-4">
            <Info
              size={19}
              className="mt-0.5 shrink-0 text-indigo-600"
            />

            <div>
              <p className="text-sm font-semibold text-indigo-900">
                {isVi
                  ? 'Ý nghĩa trạng thái'
                  : 'Status information'}
              </p>

              <p className="mt-1 text-sm leading-relaxed text-gray-600">
                {ORDER_STATUS_DESCRIPTION[order.status]?.[
                  language
                ] ?? order.status}
              </p>
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            {fields.map((field) => {
              const Icon = field.icon

              return (
                <div
                  key={field.label}
                  className="flex min-w-0 items-start gap-3 rounded-xl border border-gray-100 p-4"
                >
                  <div className="shrink-0 rounded-lg bg-indigo-50 p-2.5 text-indigo-600">
                    <Icon size={18} />
                  </div>

                  <div className="min-w-0">
                    <p className="text-xs text-gray-500">
                      {field.label}
                    </p>

                    <p className="mt-1 break-words text-sm font-semibold text-gray-800">
                      {field.value}
                    </p>

                    {field.subValue && (
                      <p className="mt-1 text-xs text-gray-400">
                        {field.subValue}
                      </p>
                    )}
                  </div>
                </div>
              )
            })}
          </div>
          <WorkflowPanel key={order.id} orderId={order.id} source="orders" language={language}/>
        </div>

        <div className="flex justify-end border-t border-gray-100 p-4">
          <button
            type="button"
            onClick={onClose}
            className="rounded-xl bg-[#5865f2] px-5 py-2.5 text-sm font-medium text-white hover:bg-[#4935df]"
          >
            {isVi ? 'Đóng' : 'Close'}
          </button>
        </div>
      </div>
    </div>
  )
}
