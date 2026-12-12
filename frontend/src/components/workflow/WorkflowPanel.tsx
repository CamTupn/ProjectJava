import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { orderService } from '../../services/orderService'
import { paymentService } from '../../services/paymentService'
import { dispenseService } from '../../services/dispenseService'
import type { OrderResponse } from '../../types/orderApiTypes'
import type { PaymentResponse } from '../../types/paymentApiTypes'
import type { DispenseCommand, DispenseExecution } from '../../types/dispenseApiTypes'
import { formatOrderDate, formatOrderCurrency } from '../../pages/admin/orders/orderUtils'
import OrderStatusBadge from '../../pages/admin/orders/OrderStatusBadge'
import PaymentStatusBadge from '../../pages/admin/payments/PaymentStatusBadge'
import DispenseStatusBadge from '../../pages/admin/dispense/DispenseStatusBadge'
import { formatPaymentProvider } from '../../pages/admin/payments/paymentUtils'
import { errorDescriptions } from '../../pages/admin/dispense/dispenseLabels'

type Language = 'vi' | 'en'
type CommandRecord = { command: DispenseCommand; execution: DispenseExecution | null; executionError?: boolean }
type Data = { order: OrderResponse | null; payments: PaymentResponse[]; commands: CommandRecord[]; errors: string[] }
type Event = { key: string; label: string; at: string; warning?: boolean }

function timestamp(value: string) {
  return Date.parse(/(?:Z|[+-]\d{2}:\d{2})$/i.test(value) ? value : `${value}Z`)
}
function eventsForCommand({ command: c, execution: e }: CommandRecord, vi: boolean): Event[] {
  const events: Event[] = []
  const add = (key: string, label: string, at: string | null | undefined, warning = false) => {
    if (at) events.push({ key: `${c.id}-${key}`, label: `#${c.id} · ${label}`, at, warning })
  }
  add('created', vi ? 'Tạo lệnh xịt' : 'Command created', c.createdAt)
  add('sent', vi ? 'Ghi nhận gửi lệnh' : 'Dispatch recorded', c.sentAt)
  add('ack', vi ? 'Thiết bị xác nhận (ACK)' : 'Device acknowledgement (ACK)', c.acknowledgedAt)
  if (e) add('result', e.executionStatus === 'SUCCESS' ? (vi ? 'Ghi nhận xịt thành công' : 'Successful result recorded') : (vi ? 'Ghi nhận kết quả không thành công / chưa chắc chắn' : 'Failed or uncertain result recorded'), e.recordedAt, e.executionStatus !== 'SUCCESS')
  add('closed', c.status === 'UNCERTAIN' ? (vi ? 'Kết thúc chờ — cần đối soát' : 'Waiting ended — review required') : (vi ? 'Ghi nhận thời điểm kết thúc lệnh' : 'Command completion time recorded'), c.completedAt, c.status !== 'SUCCESS')
  return events
}
function Timeline({ events, language }: { events: Event[]; language: Language }) {
  const vi = language === 'vi'
  return <section className="rounded-xl border border-gray-200 p-4 space-y-3"><h3 className="font-semibold">{vi ? 'Lịch sử xử lý' : 'Workflow timeline'}</h3>
    <ol className="space-y-3 border-l-2 border-indigo-100 pl-4">{[...events].sort((a,b) => timestamp(a.at)-timestamp(b.at)).map(e => <li key={e.key} className="relative"><span aria-hidden className={`absolute -left-[23px] top-1.5 h-3 w-3 rounded-full ${e.warning ? 'bg-amber-500' : 'bg-indigo-500'}`}/><p className="text-sm font-medium">{e.label}</p><p className="text-xs text-gray-500">{formatOrderDate(e.at, language)}</p></li>)}</ol>
    <p className="text-xs text-gray-500">{vi ? 'Chỉ hiển thị các mốc có thời gian ghi nhận; không phải nhật ký đầy đủ mọi lần đổi trạng thái.' : 'Only recorded timestamps are shown; this is not a complete status-change audit trail.'}</p></section>
}
export function DispenseTimeline({ command, execution, language }: { command: DispenseCommand; execution: DispenseExecution | null; language: Language }) {
  return <Timeline events={eventsForCommand({command, execution}, language === 'vi')} language={language}/>
}
export default function WorkflowPanel({ orderId, source, language, view = 'all' }: { orderId: number; source: 'orders' | 'payments' | 'dispenses'; language: Language; view?: 'all' | 'records' | 'history' }) {
  const { user } = useAuth()
  const { pathname } = useLocation()
  const vi = language === 'vi'
  const allowed = !!user && ['PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER'].includes(user.role)
  const prefix = pathname.startsWith('/admin/') ? '/admin' : pathname.startsWith('/tenant-admin/') ? '/tenant-admin' : '/operations'
  const [data, setData] = useState<Data | null>(null)
  const [retry, setRetry] = useState(0)
  useEffect(() => {
    if (!allowed) return
    const controller = new AbortController()
    const signal = controller.signal
    async function load() {
      const next: Data = { order: null, payments: [], commands: [], errors: [] }
      const o = await orderService.getById(orderId, signal).catch(() => null)
      if (signal.aborted) return
      if (!o) { next.errors.push('order'); setData(next); return }
      next.order = o
      const [p, d] = await Promise.allSettled([paymentService.getByOrderId(orderId, signal), dispenseService.getAll({machineId:o.machineId}, signal)])
      if (signal.aborted) return
      if (p.status === 'fulfilled') next.payments = p.value.filter(x => x.orderId === orderId)
      else next.errors.push('payment')
      if (d.status === 'fulfilled') next.commands = await Promise.all(d.value.filter(x => x.orderId === orderId && x.machineId === o.machineId).map(async command => {
        try { return {command, execution: await dispenseService.getExecution(command.id, signal)} }
        catch { return {command, execution:null, executionError:true} }
      }))
      else next.errors.push('dispense')
      if (!signal.aborted) setData(next)
    }
    void load()
    return () => controller.abort()
  }, [allowed, orderId, retry, user?.id, user?.tenantId])
  if (!allowed) return null
  const link = (kind: typeof source, id: number) => source !== kind && <Link className="text-sm font-medium text-indigo-600 hover:underline" to={`${prefix}/${kind}?detail=${id}`}>{vi ? 'Xem chi tiết' : 'View details'}</Link>
  const events: Event[] = []
  if (data?.order) events.push({key:'order-created',label:vi?'Tạo đơn hàng':'Order created',at:data.order.createdAt})
  for (const p of data?.payments ?? []) {
    if (p.createdAt) events.push({key:`payment-${p.id}-created`,label:`#${p.id} · ${vi?'Tạo giao dịch':'Payment created'}`,at:p.createdAt})
    if (p.paidAt) events.push({key:`payment-${p.id}-paid`,label:`#${p.id} · ${vi?'Ghi nhận thời điểm thanh toán':'Payment time recorded'}`,at:p.paidAt})
  }
  for (const c of data?.commands ?? []) events.push(...eventsForCommand(c,vi))
  if (data?.order?.updatedAt) events.push({key:'order-updated',label:vi?'Cập nhật đơn hàng lần cuối':'Order last updated',at:data.order.updatedAt})
  return <section className="space-y-4 rounded-xl border border-indigo-100 p-4">
    <div className="flex justify-between gap-2"><h3 className="font-semibold">{view === 'history' ? (vi ? 'Mốc thời gian' : 'Timeline') : (vi ? 'Giao dịch liên quan' : 'Related transactions')}</h3><button type="button" className="text-sm text-indigo-600" onClick={()=>{setData(null);setRetry(v=>v+1)}}>{vi?'Làm mới':'Refresh'}</button></div>
    {!data ? <p role="status" className="text-sm text-gray-500">{vi?'Đang tải dữ liệu liên quan...':'Loading related records...'}</p> : <>
      {!!data.errors.length && <p role="alert" className="text-sm text-amber-800">{vi?'Không tải được một phần dữ liệu. Hãy thử làm mới.':'Some records could not be loaded. Please refresh.'} ({data.errors.join(', ')})</p>}
      {view !== 'history' && source !== 'orders' && data.order && <div className="rounded-lg bg-gray-50 p-3 space-y-2"><div className="flex flex-wrap items-center justify-between gap-2"><strong>{vi?'Đơn hàng':'Order'} #{data.order.id}</strong><OrderStatusBadge status={data.order.status} language={language}/>{link('orders',data.order.id)}</div><p className="text-sm">{data.order.productName} · {formatOrderCurrency(data.order.unitPrice,data.order.currency,vi?'vi-VN':'en-US')}</p></div>}
      {view !== 'history' && data.order && !data.errors.includes('payment') && <div className="space-y-2"><h4 className="text-sm font-semibold">{vi?'Thanh toán':'Payments'}</h4>{!data.payments.length && <p className="text-sm text-gray-500">{vi?'Chưa có giao dịch':'No payment records'}</p>}{data.payments.map(p=><div key={p.id} className="rounded-lg border border-gray-100 p-3 space-y-1"><div className="flex flex-wrap items-center justify-between gap-2"><strong>#{p.id}</strong><PaymentStatusBadge status={p.status} language={language}/>{link('payments',p.id)}</div><p className="text-sm">{formatPaymentProvider(p.provider,language)} · {formatOrderCurrency(p.amount,p.currency,vi?'vi-VN':'en-US')}</p>{['MOCK','DEMO_GATEWAY'].includes(p.provider.toUpperCase()) && <p className="text-xs text-amber-800">{vi?'Giao dịch mô phỏng, không xác nhận tiền thật.':'Simulated payment, not real funds.'}</p>}</div>)}</div>}
      {view !== 'history' && data.order && !data.errors.includes('dispense') && <div className="space-y-2"><h4 className="text-sm font-semibold">{vi?'Lệnh xịt':'Dispense commands'}</h4>{!data.commands.length && <p className="text-sm text-gray-500">{vi?'Chưa có lệnh xịt':'No dispense commands'}</p>}{data.commands.map(({command:c,execution:e,executionError})=><div key={c.id} className="rounded-lg border border-gray-100 p-3 space-y-1"><div className="flex flex-wrap items-center justify-between gap-2"><strong>#{c.id}</strong><DispenseStatusBadge status={c.status} language={language}/>{link('dispenses',c.id)}</div><p className="text-sm">{vi?'Yêu cầu':'Requested'}: {c.volumeMl} ml · {vi?'Thực tế':'Actual'}: {e?.volumeDispensedMl != null ? `${e.volumeDispensedMl} ml` : '—'}</p>{executionError && <p role="alert" className="text-sm text-amber-800">{vi?'Không tải được kết quả thực thi.':'Execution could not be loaded.'}</p>}{e?.errorCode && <p className="text-sm text-amber-800">{e.errorCode} · {errorDescriptions[e.errorCode]?.[language]}</p>}{c.status==='UNCERTAIN' && <p className="text-sm text-amber-800">{vi?'Chưa xác định kết quả. Không tự gửi lại lệnh.':'Outcome uncertain. Do not resend automatically.'}</p>}</div>)}</div>}
      {view !== 'records' && !!events.length && <Timeline events={events} language={language}/>}
      <p className="text-xs text-gray-500">{vi?'Thanh toán thành công không đồng nghĩa xịt thành công. Dấu — là chưa có dữ liệu, không phải 0 ml.':'Successful payment does not imply successful dispensing. A dash indicates missing data, not 0 ml.'}</p>
    </>}
  </section>
}
