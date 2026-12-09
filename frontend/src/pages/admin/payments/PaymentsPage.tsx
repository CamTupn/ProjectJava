import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import ScopeFilters from '../../../components/filters/ScopeFilters'
import { emptyScope, matchesScope } from '../../../components/filters/scopeTypes'
import { useEffect, useMemo, useState } from 'react'
import { useLocation, useSearchParams } from 'react-router-dom'
import { Eye, RefreshCw, Search } from 'lucide-react'
import { useAuth } from '../../../auth/useAuth'
import { getApiErrorMessage } from '../../../services/apiClient'
import { paymentService } from '../../../services/paymentService'
import { orderService } from '../../../services/orderService'
import type { PaymentResponse, PaymentStatus } from '../../../types/paymentApiTypes'
import type { OrderResponse } from '../../../types/orderApiTypes'
import { formatOrderCurrency, formatOrderDate } from '../orders/orderUtils'
import OrderStatusBadge from '../orders/OrderStatusBadge'
import PaymentStatusBadge from './PaymentStatusBadge'
import PaymentDetail from './PaymentDetail'
import { PAYMENT_STATUS_CONFIG, PAYMENT_STATUS_GROUPS, formatPaymentProvider } from './paymentUtils'

const PAGE_SIZE = 10
const control = 'min-w-0 rounded-xl border border-gray-200 bg-white px-3 py-3 text-sm'

export default function PaymentsPage() {
  const { user } = useAuth()
  const { search: routeSearch } = useLocation()
  return <PaymentList key={`${routeSearch}-${user?.id ?? ''}-${user?.tenantId ?? ''}`}/>
}

function PaymentList() {
  const { pathname } = useLocation()
  const showBrand = pathname.startsWith('/admin/')
  const [language] = useManagementLanguage()
  const vi = language === 'vi'
  const [payments, setPayments] = useState<PaymentResponse[]>([])
  const [orders, setOrders] = useState<OrderResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [orderError, setOrderError] = useState('')
  const [reload, setReload] = useState(0)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('ALL')
  const [provider, setProvider] = useState('')
  const [scope, setScope] = useState(emptyScope)
  const [page, setPage] = useState(1)
  const [params, setParams] = useSearchParams()
  const initialId = Number(params.get('detail'))
  const [selected, setSelected] = useState<number | null>(() => Number.isSafeInteger(initialId) && initialId > 0 ? initialId : null)
  function clearDetailParam() {
    if (params.has('detail')) { const next = new URLSearchParams(params); next.delete('detail'); setParams(next, {replace:true}) }
  }
  const [detail, setDetail] = useState<PaymentResponse | null>(null)
  const [detailError, setDetailError] = useState('')

  useEffect(() => {
    const c = new AbortController()
    Promise.allSettled([paymentService.getAll({}, c.signal), orderService.getAll({}, c.signal)]).then(([p, o]) => {
      if (c.signal.aborted) return
      if (p.status === 'fulfilled') setPayments(p.value)
      else setError(getApiErrorMessage(p.reason))
      if (o.status === 'fulfilled') setOrders(o.value)
      else setOrderError(getApiErrorMessage(o.reason))
      setLoading(false)
    })
    return () => c.abort()
  }, [reload])

  useEffect(() => {
    if (selected === null) return
    const c = new AbortController()
    paymentService.getById(selected, c.signal).then(p => {
      if (!c.signal.aborted) setDetail(p)
    }).catch((err: unknown) => {
      if (!c.signal.aborted) setDetailError(getApiErrorMessage(err))
    })
    return () => c.abort()
  }, [selected])

  const orderMap = useMemo(() => new Map(orders.map(o => [o.id, o])), [orders])
  const machines = useMemo(() => {
    const result = new Map<number, OrderResponse>()
    for (const p of payments) {
      const o = orderMap.get(p.orderId)
      if (o) result.set(o.machineId, o)
    }
    return [...result.values()]
  }, [payments, orderMap])
  const providers = [...new Set(payments.map(p => p.provider))].sort()
  const filtered = useMemo(() => {
    const group = PAYMENT_STATUS_GROUPS.find(g => g.id === status)
    const keyword = search.trim().toLowerCase()
    return payments.filter(p => {
      const o = orderMap.get(p.orderId)
      if (status !== 'ALL' && (group ? !(group.statuses as readonly PaymentStatus[]).includes(p.status) : p.status !== status)) return false
      if (provider && p.provider !== provider) return false
      if ((scope.tenant || scope.location || scope.machine) && (!o || !matchesScope(o, scope))) return false
      return [p.id, p.orderId, p.paymentRef, p.gatewayTransactionId, p.provider, o?.tenantName, o?.tenantCode, o?.machineCode, o?.locationName, o?.productName].some(v => String(v ?? '').toLowerCase().includes(keyword))
    }).sort((a,b) => b.id-a.id)
  }, [payments, orderMap, search, status, provider, scope])
  const pages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE))
  const current = Math.min(page, pages)
  const visible = filtered.slice((current-1)*PAGE_SIZE, current*PAGE_SIZE)
  const scopedPayments = payments.filter(p => { const o = orderMap.get(p.orderId); return !(scope.tenant || scope.location || scope.machine) || (o != null && matchesScope(o, scope)) })
  const success = scopedPayments.filter(p => p.status === 'SUCCESS')
  const totals = new Map<string, number>()
  for (const p of success.filter(p => p.provider.toUpperCase() === 'PAYOS')) totals.set(p.currency, (totals.get(p.currency) ?? 0) + p.amount)
  const money = (amount: number, currency: string) => formatOrderCurrency(amount, currency, vi ? 'vi-VN' : 'en-US')
  const cards = [
    [vi ? 'Tổng giao dịch' : 'Total payments', String(scopedPayments.length)],
    [vi ? 'Thành công (gồm Mock)' : 'Successful (includes mock)', String(success.length)],
    [vi ? 'Chờ thanh toán' : 'Pending', String(scopedPayments.filter(p => p.status === 'PENDING').length)],
    [vi ? 'Thanh toán payOS thành công' : 'Successful payOS amount', [...totals].map(([c,a]) => money(a,c)).join(' / ') || '—'],
  ]
  function closeDetail() { clearDetailParam(); setSelected(null); setDetail(null); setDetailError('') }
  function refresh() { closeDetail(); setLoading(true); setError(''); setOrderError(''); setPayments([]); setOrders([]); setScope(emptyScope); setProvider(''); setPage(1); setReload(v => v+1) }
  function openDetail(id: number) { setDetail(null); setDetailError(''); setSelected(id) }
  return (
    <div className="space-y-6 p-4 sm:p-6">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div><h1 className="text-2xl font-bold text-gray-900">{vi ? 'Quản lý thanh toán' : 'Payment management'}</h1><p className="text-sm text-gray-500">{vi ? 'Theo dõi giao dịch và đối soát đơn hàng.' : 'Track payments and reconcile orders.'}</p></div>
        <div className="flex gap-2"><button type="button" onClick={refresh} className="flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2 text-white"><RefreshCw size={16}/>{vi ? 'Làm mới' : 'Refresh'}</button></div>
      </header>
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{cards.map(([label,value]) => <div key={label} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><p className="text-sm text-gray-500">{label}</p><p className="mt-2 break-words text-2xl font-bold">{loading || error ? '—' : value}</p></div>)}</div>
      {error && <p role="alert" className="rounded-xl bg-red-50 p-4 text-red-700">{error}</p>}
      {orderError && <p role="alert" className="rounded-xl bg-amber-50 p-4 text-amber-800">{vi ? 'Không tải được thông tin đơn hàng: ' : 'Order information unavailable: '}{orderError}</p>}
      <section className="space-y-4 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
        <ScopeFilters rows={machines} value={scope} showTenant={showBrand} language={language} onChange={next => {setScope(next); setPage(1); closeDetail()}} disabled={loading || Boolean(orderError)} />
        <div className="mt-3 grid gap-3 md:grid-cols-2 xl:grid-cols-3">
          <div className="relative"><Search size={16} className="absolute left-3 top-4 text-gray-400"/><input aria-label={vi ? 'Tìm kiếm' : 'Search'} className={`${control} w-full pl-9`} placeholder={vi ? 'Mã giao dịch, đơn hàng, máy...' : 'Payment, order, machine...'} value={search} onChange={e => {setSearch(e.target.value); setPage(1)}}/></div>
          <select aria-label={vi ? 'Trạng thái' : 'Status'} className={control} value={status} onChange={e => {setStatus(e.target.value); setPage(1)}}><option value="ALL">{vi ? 'Tất cả trạng thái' : 'All statuses'}</option><optgroup label={vi ? 'Nhóm nghiệp vụ' : 'Groups'}>{PAYMENT_STATUS_GROUPS.map(g => <option key={g.id} value={g.id}>{g[language]}</option>)}</optgroup><optgroup label={vi ? 'Chi tiết' : 'Details'}>{Object.entries(PAYMENT_STATUS_CONFIG).map(([k,v]) => <option key={k} value={k}>{v[language]}</option>)}</optgroup></select>
          <select aria-label={vi ? 'Nhà cung cấp' : 'Provider'} className={control} value={provider} onChange={e => {setProvider(e.target.value); setPage(1)}}><option value="">{vi ? 'Tất cả nhà cung cấp' : 'All providers'}</option>{providers.map(p => <option key={p} value={p}>{formatPaymentProvider(p,language)}</option>)}</select>

        </div>
        {loading ? <p className="p-8 text-center text-gray-500">{vi ? 'Đang tải...' : 'Loading...'}</p> : !error && (visible.length === 0 ? <p className="p-8 text-center text-gray-500">{vi ? 'Không tìm thấy giao dịch phù hợp.' : 'No matching payments.'}</p> : <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-gray-50 text-gray-600"><tr>{[vi?'Giao dịch':'Payment',vi?'Đơn hàng':'Order',...(showBrand?[vi?'Thương hiệu':'Brand']:[]),vi?'Máy / Nước hoa':'Machine / Fragrance',vi?'Số tiền':'Amount',vi?'Thanh toán':'Payment status',vi?'Ngày tạo':'Created',vi?'Thao tác':'Action'].map(h => <th key={h} className="whitespace-nowrap p-3">{h}</th>)}</tr></thead><tbody>{visible.map(p => {const o=orderMap.get(p.orderId);return <tr key={p.id} className="border-b border-gray-100 hover:bg-gray-50"><td className="p-3"><button type="button" className="font-semibold text-indigo-600" onClick={()=>openDetail(p.id)}>#{p.id}</button><p className="text-xs text-gray-500">{formatPaymentProvider(p.provider,language)}</p></td><td className="p-3">#{p.orderId}{o&&<div className="mt-1"><OrderStatusBadge status={o.status} language={language}/></div>}</td>{showBrand&&<td className="p-3">{o?.tenantName??'—'}<p className="text-xs text-gray-500">{o?.tenantCode}</p></td>}<td className="p-3"><strong>{o?.machineCode??'—'}</strong><p className="text-xs text-gray-500">{o?.locationName}</p><p>{o?.productName}</p></td><td className="whitespace-nowrap p-3">{money(p.amount,p.currency)}</td><td className="p-3"><PaymentStatusBadge status={p.status} language={language}/></td><td className="whitespace-nowrap p-3">{formatOrderDate(p.createdAt,language)}</td><td className="p-3"><button type="button" aria-label={`${vi?'Chi tiết':'Details'} ${p.id}`} onClick={()=>openDetail(p.id)} className="rounded-lg bg-indigo-50 p-2 text-indigo-600"><Eye size={18}/></button></td></tr>})}</tbody></table></div>)}
        <footer className="flex flex-wrap items-center justify-between gap-2 text-sm text-gray-500"><span>{filtered.length} {vi?'giao dịch':'payments'}</span><div className="flex items-center gap-2"><button type="button" disabled={current===1} onClick={()=>setPage(current-1)} className="rounded-lg border px-3 py-2 disabled:opacity-40">{vi?'Trước':'Previous'}</button>{current}/{pages}<button type="button" disabled={current===pages} onClick={()=>setPage(current+1)} className="rounded-lg border px-3 py-2 disabled:opacity-40">{vi?'Sau':'Next'}</button></div></footer>
      </section>
      {selected!==null && (detail ? <PaymentDetail payment={detail} order={orderMap.get(detail.orderId)} language={language} onClose={closeDetail}/> : <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"><section role="dialog" aria-modal="true" aria-label={vi?'Chi tiết thanh toán':'Payment details'} className="rounded-xl bg-white p-6"><p role={detailError?'alert':'status'}>{detailError || (vi?'Đang tải chi tiết...':'Loading details...')}</p><button type="button" onClick={closeDetail} className="mt-4 rounded-lg bg-indigo-600 px-4 py-2 text-white">{vi?'Đóng':'Close'}</button></section></div>)}
    </div>
  )
}
