import { useState } from 'react'
import WorkflowPanel from '../../../components/workflow/WorkflowPanel'
import { X } from 'lucide-react'
import type { PaymentResponse } from '../../../types/paymentApiTypes'
import type { OrderResponse } from '../../../types/orderApiTypes'
import { formatOrderCurrency, formatOrderDate } from '../orders/orderUtils'
import OrderStatusBadge from '../orders/OrderStatusBadge'
import PaymentStatusBadge from './PaymentStatusBadge'
import { PAYMENT_STATUS_CONFIG, formatPaymentProvider } from './paymentUtils'

interface Props {
  payment: PaymentResponse
  order?: OrderResponse
  language: 'vi' | 'en'
  onClose: () => void
}

export default function PaymentDetail({ payment, order, language, onClose }: Props) {
  const [tab, setTab] = useState<'overview' | 'records' | 'history'>('overview')
  const vi = language === 'vi'
  const config = PAYMENT_STATUS_CONFIG[payment.status]
  const fields = [
    [vi ? 'Mã tham chiếu' : 'Payment reference', payment.paymentRef],
    [vi ? 'Nhà cung cấp' : 'Provider', formatPaymentProvider(payment.provider, language)],
    [vi ? 'Số tiền' : 'Amount', formatOrderCurrency(payment.amount, payment.currency, vi ? 'vi-VN' : 'en-US')],
    [vi ? 'Mã giao dịch Gateway' : 'Gateway transaction', payment.gatewayTransactionId],
    [vi ? 'Ngày tạo' : 'Created', formatOrderDate(payment.createdAt, language)],
    [vi ? 'Ngày thanh toán' : 'Paid at', formatOrderDate(payment.paidAt, language)],
    [vi ? 'Thương hiệu' : 'Brand', order?.tenantName ?? order?.tenantCode],
    [vi ? 'Máy nước hoa' : 'Machine', order?.machineCode],
    [vi ? 'Địa điểm' : 'Location', order?.locationName],
    [vi ? 'Nước hoa' : 'Fragrance', order?.productName],
  ]
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <section role="dialog" aria-modal="true" aria-labelledby="payment-detail-title" className="flex max-h-[90vh] w-full max-w-3xl flex-col overflow-hidden rounded-2xl bg-white shadow-xl">
        <header className="flex shrink-0 items-center justify-between border-b border-gray-100 px-6 py-5">
          <h2 id="payment-detail-title" className="text-xl font-bold">{vi ? 'Chi tiết thanh toán' : 'Payment details'} #{payment.id}</h2>
          <button type="button" onClick={onClose} aria-label={vi ? 'Đóng' : 'Close'}><X size={22}/></button>
        </header>
        <div className="flex shrink-0 flex-wrap items-center justify-between gap-3 border-b bg-slate-50 px-6 py-3">
          <div><p className="font-semibold">{order?.productName ?? `${vi ? 'Đơn hàng' : 'Order'} #${payment.orderId}`}</p><p className="text-sm text-slate-500">{[order?.machineCode, order?.locationName].filter(Boolean).join(' · ')}</p></div>
          <div className="text-right"><p className="font-bold">{formatOrderCurrency(payment.amount, payment.currency, vi ? 'vi-VN' : 'en-US')}</p><PaymentStatusBadge status={payment.status} language={language}/></div>
        </div>
        <nav aria-label={vi ? 'Nội dung chi tiết' : 'Detail sections'} className="flex shrink-0 flex-wrap gap-2 border-b border-gray-100 px-5 py-3">
          {([{ id: 'overview', label: vi ? 'Tổng quan' : 'Overview' }, { id: 'records', label: vi ? 'Giao dịch liên quan' : 'Related transactions' }, { id: 'history', label: vi ? 'Lịch sử' : 'History' }] as const).map(item => <button key={item.id} type="button" aria-pressed={tab === item.id} onClick={() => setTab(item.id)} className={`rounded-lg px-3 py-2 text-sm font-medium ${tab === item.id ? 'bg-indigo-600 text-white' : 'bg-slate-50 text-slate-700 hover:bg-indigo-50'}`}>{item.label}</button>)}
        </nav>
        <div key={tab} className="min-h-0 space-y-4 overflow-y-auto p-5">
          {tab === 'overview' && <>
          <div className="rounded-xl bg-indigo-50 p-4">
            <PaymentStatusBadge status={payment.status} language={language}/>
            <p className="mt-2 text-sm">{vi ? config?.descriptionVi : config?.descriptionEn}</p>
          </div>
          {['MOCK', 'DEMO_GATEWAY'].includes(payment.provider.toUpperCase()) && <p className="rounded-xl bg-amber-50 p-3 text-sm text-amber-800">{vi ? 'Giao dịch mô phỏng — không xác nhận tiền thật.' : 'Simulated transaction — no real funds confirmed.'}</p>}
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-gray-200 p-4">
            <strong>{vi ? 'Đơn hàng' : 'Order'} #{payment.orderId}</strong>
            {order ? <OrderStatusBadge status={order.status} language={language}/> : <span>{vi ? 'Chưa có thông tin đơn hàng' : 'Order details unavailable'}</span>}
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            {fields.map(([label, value]) => <div key={label} className="min-w-0 rounded-xl border border-gray-100 p-4"><p className="text-xs text-gray-500">{label}</p><p className="mt-1 break-words [overflow-wrap:anywhere] text-sm font-medium">{value ?? '—'}</p></div>)}
          </div>
          <p className="text-sm text-gray-500">{vi ? 'Thanh toán thành công không đồng nghĩa với xịt nước hoa thành công.' : 'Successful payment does not imply successful dispensing.'}</p>
          </>}
          {tab !== 'overview' && <WorkflowPanel key={payment.orderId} orderId={payment.orderId} source="payments" language={language} view={tab}/>}
        </div>
        <footer className="flex shrink-0 justify-end border-t border-gray-100 p-4"><button type="button" onClick={onClose} className="rounded-xl bg-indigo-600 px-5 py-2 text-white">{vi ? 'Đóng' : 'Close'}</button></footer>
      </section>
    </div>
  )
}
