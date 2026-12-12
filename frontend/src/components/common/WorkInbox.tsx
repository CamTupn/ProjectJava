import { useEffect, useState } from 'react'
import { Bell, RefreshCw, X } from 'lucide-react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/useAuth'
import { useManagementLanguage } from '../../i18n/useManagementLanguage'
import apiClient, { type ApiResponse } from '../../services/apiClient'
import { verificationTitle } from '../../pages/admin/maintenance/verificationTicket'

type Item = { kind: string; referenceId: number; subject: string; machineCode: string }
const labels: Record<string, [string, string]> = {
  WATCH_REFUND_REVIEW: ['Giám sát đơn cần hoàn tiền', 'Monitor refund pending'],
  WATCH_ORDER_REVIEW: ['Giám sát đơn cần đối soát', 'Monitor order needing reconciliation'],
  WATCH_VERIFICATION_READY: ['Giám sát biên bản chờ duyệt', 'Monitor verification awaiting review'],
  ORDER_TRACKING: ['Đơn đang được xác minh', 'Verification in progress'],
  ALERT: ['Cảnh báo cần theo dõi', 'Active alert'],
  REFUND_REVIEW: ['Đơn thất bại cần kiểm tra thanh toán', 'Failed order: review payment'],
  ORDER_REVIEW: ['Đơn cần đối soát', 'Order needs reconciliation'],
  VERIFICATION_READY: ['Có biên bản chờ duyệt', 'Verification awaiting review'],
  TICKET_ASSIGN: ['Phiếu mới cần phân công', 'Ticket awaiting assignment'],
  TICKET_CLOSE: ['Phiếu đã xử lý, cần nghiệm thu', 'Resolved ticket awaiting closure'],
  TICKET_ASSIGNED: ['Bạn có việc mới được giao', 'New assigned work'],
  TICKET_WORK: ['Công việc đang xử lý', 'Work in progress'],
}
export default function WorkInbox() {
  const { user } = useAuth()
  if (!user || !['BRAND_ADMIN', 'OPERATIONS_MANAGER', 'TECHNICIAN', 'INVENTORY_STAFF'].includes(user.role)) return null
  return <Inbox key={`${user.id}:${user.tenantId}:${user.role}`} role={user.role} />
}
function Inbox({ role }: { role: string }) {
  const [language] = useManagementLanguage()
  const vi = language === 'vi'
  const t = (a: string, b: string) => vi ? a : b
  const navigate = useNavigate()
  const location = useLocation()
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<Item[] | null>(null)
  const [failed, setFailed] = useState(false)
  const [refresh, setRefresh] = useState(0)
  useEffect(() => {
    let stopped = false
    let active: AbortController | null = null
    let timer: ReturnType<typeof setTimeout> | undefined
    async function load() {
      if (stopped || active || document.hidden) return
      if (timer !== undefined) clearTimeout(timer)
      const c = new AbortController(); active = c
      try {
        const response = await apiClient.get<ApiResponse<Item[]>>('/work-inbox', { signal: c.signal })
        if (!stopped) { setItems(response.data.data); setFailed(false) }
      } catch {
        if (!stopped) setFailed(true)
      } finally {
        active = null
        if (!stopped) timer = setTimeout(load, 60000)
      }
    }
    void load()
    const onVisible = () => { if (!document.hidden) void load() }
    window.addEventListener('focus', onVisible)
    document.addEventListener('visibilitychange', onVisible)
    return () => { stopped = true; active?.abort(); if (timer !== undefined) clearTimeout(timer); window.removeEventListener('focus', onVisible); document.removeEventListener('visibilitychange', onVisible) }
  }, [refresh, location.key])
  function visit(item: Item) {
    const base = role === 'BRAND_ADMIN' ? '/tenant-admin' : role === 'OPERATIONS_MANAGER' ? '/operations' : role === 'INVENTORY_STAFF' ? '/inventory' : '/technician'
    const section = item.kind === 'ALERT' ? 'alerts' : item.kind.startsWith('TICKET_') ? 'maintenance' : 'orders'
    navigate(`${base}/${section}${section === 'alerts' ? '' : `?detail=${item.referenceId}`}`)
    setOpen(false)
  }
  return <div className="relative">
    <button type="button" aria-label={t('Thông báo công việc', 'Work notifications')} aria-expanded={open} onClick={() => { setOpen(v => !v); if (!open) setRefresh(v => v + 1) }} className="relative flex h-11 w-11 items-center justify-center rounded-xl text-slate-600 hover:bg-indigo-50">
      <Bell size={21}/>{failed ? <span className="absolute right-0 top-0 text-xs text-amber-700">!</span> : !!items?.length && <span className="absolute -right-1 -top-1 rounded-full bg-red-600 px-1.5 py-0.5 text-[10px] font-bold text-white">{items.length > 50 ? '50+' : items.length}</span>}
    </button>
    {open && <section aria-label={t('Việc cần xử lý', 'Pending work')} className="fixed right-3 top-20 z-50 w-[min(360px,calc(100vw-24px))] rounded-2xl border border-slate-200 bg-white p-3 shadow-xl sm:absolute sm:right-0 sm:top-12">
      <div className="flex items-center justify-between gap-2 border-b border-slate-100 pb-2"><strong>{t('Việc cần xử lý', 'Pending work')}</strong><div className="flex gap-2"><button type="button" aria-label={t('Làm mới','Refresh')} onClick={() => setRefresh(v => v + 1)}><RefreshCw size={17}/></button><button type="button" aria-label={t('Đóng','Close')} onClick={() => setOpen(false)}><X size={18}/></button></div></div>
      <p className="py-2 text-xs text-slate-500">{t('Tự cập nhật mỗi phút. Công việc biến mất khi đã xử lý.', 'Updates every minute. Completed work disappears.')}</p>
      {failed && <p role="alert" className="p-2 text-sm text-amber-800">{t('Không thể cập nhật. Dữ liệu có thể đã cũ.', 'Unable to refresh. Data may be outdated.')}</p>}
      {!items && !failed && <p className="p-3 text-sm">{t('Đang tải…','Loading…')}</p>}
      {items?.length === 0 && !failed && <p className="p-3 text-sm text-slate-500">{t('Không có việc cần xử lý.','No pending work.')}</p>}
      <div className="max-h-[55vh] overflow-y-auto">{items?.slice(0, 50).map(item => <button key={`${item.kind}:${item.referenceId}`} type="button" onClick={() => visit(item)} className="block w-full rounded-lg border-b border-slate-100 p-3 text-left hover:bg-indigo-50"><strong className="block text-sm text-indigo-800">{labels[item.kind]?.[vi ? 0 : 1] ?? item.kind}</strong><span className="block break-words text-sm">#{item.referenceId} · {verificationTitle(item.subject, vi)}</span><span className="text-xs text-slate-500">{item.machineCode}</span></button>)}</div>
      {!!items && items.length > 50 && <p className="p-2 text-xs">{t('Còn công việc khác. Xem danh sách quản lý để xử lý tiếp.','More work exists. Open the management list.')}</p>}
    </section>}
  </div>
}
