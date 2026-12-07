import { useEffect, useMemo, useState } from 'react'
import { useLocation } from 'react-router-dom'
import {
  Search,
  RefreshCw,
  Eye,
  ShoppingCart,
  CheckCircle2,
  Clock,
  AlertTriangle,
} from 'lucide-react'

import type {
  OrderResponse,
  OrderStatus,
} from '../../../types/orderApiTypes'

import { useAuth } from '../../../auth/useAuth'
import { orderService } from '../../../services/orderService'
import { getApiErrorMessage } from '../../../services/apiClient'

import OrderStatusBadge from './OrderStatusBadge'
import OrderDetail from './OrderDetail'

import {
  ORDER_STATUS_CONFIG,
  ORDER_STATUS_GROUPS,
  type OrderStatusGroup,
  formatOrderCurrency,
  formatOrderDate,
} from './orderUtils'

const PAGE_SIZE = 10

export default function OrdersPage() {
  const { user } = useAuth()

  return (
    <OrderList
      key={`${user?.id ?? ''}-${user?.tenantId ?? ''}`}
    />
  )
}

function OrderList() {
  const location = useLocation()
  const showTenantColumn = location.pathname.startsWith('/admin/')

  const [language, setLanguage] = useState<'vi' | 'en'>('vi')
  const isVi = language === 'vi'

  const [orders, setOrders] = useState<OrderResponse[]>([])
  const [selectedOrder, setSelectedOrder] =
    useState<OrderResponse | null>(null)

  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<OrderStatus | OrderStatusGroup | 'ALL'>('ALL')
  const [machineId, setMachineId] = useState('')
  const [page, setPage] = useState(1)
  const [reload, setReload] = useState(0)

  const [loading, setLoading] = useState(true)
  const [detailLoading, setDetailLoading] = useState(false)
  const [error, setError] = useState('')
  const [detailError, setDetailError] = useState('')

  useEffect(() => {
    const controller = new AbortController()

    orderService
      .getAll({}, controller.signal)
      .then((data) => {
        if (controller.signal.aborted) return

        setOrders(data)
        setMachineId((previous) =>
          previous && !data.some((order) => String(order.machineId) === previous)
            ? ''
            : previous,
        )
        setError('')
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return

        setOrders([])
        setError(getApiErrorMessage(err))
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false)
        }
      })

    return () => controller.abort()
  }, [reload])

  useEffect(() => {
    if (selectedId === null) return

    const controller = new AbortController()

    orderService
      .getById(selectedId, controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) {
          setSelectedOrder(data)
        }
      })
      .catch((err: unknown) => {
        if (!controller.signal.aborted) {
          setDetailError(getApiErrorMessage(err))
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setDetailLoading(false)
        }
      })

    return () => controller.abort()
  }, [selectedId])

  const machineOptions = useMemo(() => {
    const machines = new Map<
      number,
      {
        id: number
        code: string
        location: string | null
      }
    >()

    orders.forEach((order) => {
      if (!machines.has(order.machineId)) {
        machines.set(order.machineId, {
          id: order.machineId,
          code:
            order.machineCode ?? `#${order.machineId}`,
          location: order.locationName,
        })
      }
    })

    return Array.from(machines.values()).sort((a, b) =>
      a.code.localeCompare(b.code),
    )
  }, [orders])


  const filteredOrders = useMemo(() => {
    const keyword = search.trim().toLowerCase()

    const selectedGroup = ORDER_STATUS_GROUPS.find(
      (group) => group.id === status,
    )

    return orders
      .filter((order) => {
        if (
          machineId &&
          order.machineId !== Number(machineId)
        ) {
          return false
        }

        if (status !== 'ALL') {
          if (selectedGroup) {
            const statuses: readonly OrderStatus[] =
              selectedGroup.statuses

            if (!statuses.includes(order.status)) {
              return false
            }
          } else if (order.status !== status) {
            return false
          }
        }

        if (!keyword) return true

        return [
          String(order.id),
          order.productName,
          order.tenantName ?? '',
          order.tenantCode ?? '',
          order.machineCode ?? '',
          order.locationName ?? '',
          String(order.machineId),
          String(order.slotId),
          String(order.slotNumber ?? ''),
        ].some((value) =>
          value.toLowerCase().includes(keyword),
        )
      })
      .sort((a, b) => b.id - a.id)
  }, [orders, search, status, machineId])

  const totalPages = Math.max(
    1,
    Math.ceil(filteredOrders.length / PAGE_SIZE),
  )

  const currentPage = Math.min(page, totalPages)

  const visibleOrders = filteredOrders.slice(
    (currentPage - 1) * PAGE_SIZE,
    currentPage * PAGE_SIZE,
  )

  function prepareReload() {
    setLoading(true)
    setOrders([])
    setError('')
    setPage(1)
    closeDetail()
  }

  function refreshOrders() {
    prepareReload()
    setReload((value) => value + 1)
  }

  function openDetail(id: number) {
    setSelectedOrder(null)
    setDetailError('')
    setDetailLoading(true)
    setSelectedId(id)
  }

  function closeDetail() {
    setSelectedId(null)
    setSelectedOrder(null)
    setDetailLoading(false)
    setDetailError('')
  }

  const cards = [
    {
      label: isVi ? 'Tổng đơn trong danh sách' : 'Orders in list',
      value: orders.length,
      icon: ShoppingCart,
      color: 'text-[#5865f2]',
      background: 'bg-indigo-50',
    },
    {
      label: isVi ? 'Chờ thanh toán' : 'Pending payment',
      value: orders.filter(
        (order) => order.status === 'PENDING_PAYMENT',
      ).length,
      icon: Clock,
      color: 'text-amber-600',
      background: 'bg-amber-50',
    },
    {
      label: isVi ? 'Hoàn thành' : 'Dispensed',
      value: orders.filter(
        (order) => order.status === 'DISPENSED',
      ).length,
      icon: CheckCircle2,
      color: 'text-green-600',
      background: 'bg-green-50',
    },
    {
      label: isVi ? 'Cần đối soát' : 'Requires review',
      value: orders.filter(
        (order) => order.status === 'REVIEW',
      ).length,
      icon: AlertTriangle,
      color: 'text-orange-600',
      background: 'bg-orange-50',
    },
  ]

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">
            {isVi ? 'Quản lý đơn hàng' : 'Order management'}
          </h1>
          <p className="mt-1 text-sm text-gray-500">
            {isVi
              ? 'Theo dõi đơn hàng và trạng thái xử lý thực tế.'
              : 'Track orders and actual processing status.'}
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() =>
              setLanguage(isVi ? 'en' : 'vi')
            }
            className="rounded-xl border border-gray-200 bg-white px-4 py-2 text-sm"
          >
            {isVi ? 'EN' : 'VI'}
          </button>

          <button
            type="button"
            onClick={refreshOrders}
            disabled={loading}
            className="flex items-center gap-2 rounded-xl bg-[#5865f2] px-4 py-2.5 text-sm font-medium text-white disabled:opacity-50"
          >
            <RefreshCw size={16} />
            {isVi ? 'Làm mới' : 'Refresh'}
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {cards.map((card) => {
          const Icon = card.icon

          return (
            <div
              key={card.label}
              className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"
            >
              <div className="flex items-center justify-between gap-3">
                <div>
                  <p className="text-sm text-gray-500">
                    {card.label}
                  </p>
                  <p className="mt-2 text-2xl font-bold text-gray-900">
                    {loading || error ? '—' : card.value}
                  </p>
                </div>

                <div
                  className={`rounded-xl p-3 ${card.background} ${card.color}`}
                >
                  <Icon size={22} />
                </div>
              </div>
            </div>
          )
        })}
      </div>

      <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="grid gap-3 md:grid-cols-3">
          <div className="relative">
            <Search
              size={18}
              className="absolute left-3 top-3.5 text-gray-400"
            />

            <input
              value={search}
              aria-label={isVi ? 'Tìm kiếm đơn hàng' : 'Search orders'}
              onChange={(event) => {
                setSearch(event.target.value)
                setPage(1)
              }}
              placeholder={
                isVi
                  ? 'Tìm mã đơn, nước hoa, mã máy...'
                  : 'Search order, fragrance, machine...'
              }
              className="w-full rounded-xl border border-gray-200 py-3 pl-10 pr-3 text-sm outline-none focus:border-indigo-500"
            />
          </div>

          <select
            value={status}
            aria-label={isVi ? 'Lọc trạng thái' : 'Filter status'}
            onChange={(event) => {
              setStatus(
                event.target.value as
                | OrderStatus
                | OrderStatusGroup
                | 'ALL',
              )
              setPage(1)
              closeDetail()
            }}
            className="rounded-xl border border-gray-200 bg-white px-3 py-3 text-sm"
          >
            <option value="ALL">
              {isVi ? 'Tất cả trạng thái' : 'All statuses'}
            </option>

            <optgroup
              label={isVi ? 'Nhóm nghiệp vụ' : 'Status groups'}
            >
              {ORDER_STATUS_GROUPS.map((group) => (
                <option key={group.id} value={group.id}>
                  {group[language]}
                </option>
              ))}
            </optgroup>

            <optgroup
              label={isVi ? 'Trạng thái chi tiết' : 'Detailed statuses'}
            >
              {Object.entries(ORDER_STATUS_CONFIG).map(
                ([key, config]) => (
                  <option key={key} value={key}>
                    {config[language]}
                  </option>
                ),
              )}
            </optgroup>
          </select>

          <select
            value={machineId}
            onChange={(event) => {
              setMachineId(event.target.value)
              setPage(1)
              closeDetail()
            }}
            aria-label={isVi ? 'Chọn máy' : 'Select machine'}
            className="min-w-0 rounded-xl border border-gray-200 bg-white px-3 py-3 text-sm"
          >
            <option value="">
              {isVi ? 'Tất cả máy nước hoa' : 'All machines'}
            </option>
            {machineOptions.map((machine) => (
              <option key={machine.id} value={String(machine.id)}>
                {machine.code}
                {machine.location ? ` — ${machine.location}` : ''}
              </option>
            ))}
          </select>
        </div>

        {loading ? (
          <div className="py-16 text-center text-sm text-gray-500">
            {isVi ? 'Đang tải đơn hàng...' : 'Loading orders...'}
          </div>
        ) : error ? (
          <div className="mt-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">
            {error}

            <button
              type="button"
              onClick={refreshOrders}
              className="ml-3 font-semibold underline"
            >
              {isVi ? 'Thử lại' : 'Retry'}
            </button>
          </div>
        ) : filteredOrders.length === 0 ? (
          <div className="py-16 text-center text-sm text-gray-500">
            {isVi
              ? 'Không tìm thấy đơn hàng phù hợp.'
              : 'No matching orders found.'}
          </div>
        ) : (
          <>
            <div className="mt-5 overflow-x-auto">
              <table className="w-full min-w-[850px] text-left text-sm">
                <thead className="bg-gray-50 text-gray-600">
                  <tr>
                    {[
                      isVi ? 'Mã đơn' : 'Order ID',
                      isVi ? 'Nước hoa' : 'Fragrance',
                      ...(showTenantColumn
                        ? [isVi ? 'Thương hiệu' : 'Brand']
                        : []),
                      isVi ? 'Máy nước hoa' : 'Machine',
                      isVi ? 'Khe chứa' : 'Slot',
                      isVi ? 'Đơn giá' : 'Unit price',
                      isVi ? 'Trạng thái' : 'Status',
                      isVi ? 'Ngày tạo' : 'Created at',
                      isVi ? 'Thao tác' : 'Action',
                    ].map((label) => (
                      <th key={label} className="p-3 font-medium">
                        {label}
                      </th>
                    ))}
                  </tr>
                </thead>

                <tbody>
                  {visibleOrders.map((order) => (
                    <tr
                      key={order.id}
                      className="border-b border-gray-100 hover:bg-gray-50"
                    >
                      <td className="p-3 font-semibold text-[#5865f2]">
                        #{order.id}
                      </td>

                      <td className="p-3">{order.productName}</td>

                      {showTenantColumn && (
                        <td className="p-3">
                          <p className="font-medium text-gray-800">
                            {order.tenantName ?? `#${order.tenantId}`}
                          </p>

                          {order.tenantCode && (
                            <p className="mt-1 text-xs text-gray-400">
                              {order.tenantCode}
                            </p>
                          )}
                        </td>
                      )}

                      <td className="p-3">
                        <p className="font-medium text-gray-800">
                          {order.machineCode ?? `#${order.machineId}`}
                        </p>

                        {order.locationName && (
                          <p className="mt-1 text-xs text-gray-500">
                            {order.locationName}
                          </p>
                        )}
                      </td>

                      <td className="p-3">
                        {order.slotNumber != null
                          ? `${isVi ? 'Khe' : 'Slot'} ${order.slotNumber}`
                          : `ID: ${order.slotId}`}
                      </td>

                      <td className="whitespace-nowrap p-3">
                        {formatOrderCurrency(
                          order.unitPrice,
                          order.currency,
                          isVi ? 'vi-VN' : 'en-US',
                        )}
                      </td>

                      <td className="p-3">
                        <OrderStatusBadge
                          status={order.status}
                          language={language}
                        />
                      </td>

                      <td className="whitespace-nowrap p-3 text-gray-500">
                        {formatOrderDate(order.createdAt, language)}
                      </td>

                      <td className="p-3">
                        <button
                          type="button"
                          onClick={() => openDetail(order.id)}
                          aria-label={
                            isVi ? 'Xem chi tiết' : 'View details'
                          }
                          className="rounded-lg bg-indigo-50 p-2 text-[#5865f2] hover:bg-indigo-100"
                        >
                          <Eye size={18} />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="mt-5 flex flex-wrap items-center justify-between gap-3 text-sm">
              <p className="text-gray-500">
                {filteredOrders.length}{' '}
                {isVi ? 'đơn hàng' : 'orders'}
              </p>

              <div className="flex items-center gap-3">
                <button
                  type="button"
                  disabled={currentPage <= 1}
                  onClick={() => setPage(currentPage - 1)}
                  className="rounded-lg border px-3 py-2 disabled:opacity-40"
                >
                  {isVi ? 'Trước' : 'Previous'}
                </button>

                <span>
                  {currentPage}/{totalPages}
                </span>

                <button
                  type="button"
                  disabled={currentPage >= totalPages}
                  onClick={() => setPage(currentPage + 1)}
                  className="rounded-lg border px-3 py-2 disabled:opacity-40"
                >
                  {isVi ? 'Sau' : 'Next'}
                </button>
              </div>
            </div>
          </>
        )}
      </div>

      {(detailLoading || detailError) && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <p role={detailError ? 'alert' : 'status'}>
              {detailError ||
                (isVi
                  ? 'Đang tải chi tiết đơn hàng...'
                  : 'Loading order details...')}
            </p>

            <button
              type="button"
              onClick={closeDetail}
              className="mt-4 rounded-lg border px-4 py-2"
            >
              {isVi ? 'Đóng' : 'Close'}
            </button>
          </div>
        </div>
      )}

      <OrderDetail
        order={selectedOrder}
        onClose={closeDetail}
        language={language}
      />
    </div>
  )
}
