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
        <header className="flex items-center justify-between border-b p-5">
          <h2 id="payment-detail-title" className="text-xl font-bold">{vi ? 'Chi tiết thanh toán' : 'Payment details'} #{payment.id}</h2>
          <button type="button" onClick={onClose} aria-label={vi ? 'Đóng' : 'Close'}><X size={22}/></button>
        </header>
        <div className="space-y-4 overflow-y-auto p-6">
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
            {fields.map(([label, value]) => <div key={label} className="min-w-0 rounded-xl border border-gray-100 p-4"><p className="text-xs text-gray-500">{label}</p><p className="mt-1 break-all text-sm font-medium">{value ?? '—'}</p></div>)}
          </div>
          <WorkflowPanel key={payment.orderId} orderId={payment.orderId} source="payments" language={language}/>
          <p className="text-sm text-gray-500">{vi ? 'Thanh toán thành công không đồng nghĩa với xịt nước hoa thành công.' : 'Successful payment does not imply successful dispensing.'}</p>
        </div>
        <footer className="flex justify-end border-t p-4"><button type="button" onClick={onClose} className="rounded-xl bg-indigo-600 px-5 py-2 text-white">{vi ? 'Đóng' : 'Close'}</button></footer>
      </section>
    </div>
  )
}
