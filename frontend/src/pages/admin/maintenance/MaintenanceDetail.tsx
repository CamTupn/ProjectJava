import { useEffect, useState } from 'react'
import MaintenanceWorkflow from './MaintenanceWorkflow'
import { useAuth } from '../../../auth/useAuth'
import { AssignTechnician } from './MaintenanceActions'
import { maintenanceService } from '../../../services/maintenanceService'
import { getApiErrorMessage } from '../../../services/apiClient'
import type { MaintenanceTicket, MaintenanceLog } from '../../../types/maintenanceApiTypes'
import type { ApiPage } from '../../../types/monitoringApiTypes'
import { Dialog, Pager } from '../monitoring/MonitoringControls'
import { button, panel } from '../monitoring/monitoringUtils'
import { formatOrderDate } from '../orders/orderUtils'

const labels: Record<string, string> = {
  OPEN: 'Chờ xử lý', IN_PROGRESS: 'Đang bảo trì', ON_HOLD: 'Tạm dừng', RESOLVED: 'Đã sửa chữa', CLOSED: 'Đã nghiệm thu', CANCELLED: 'Đã hủy',
  LOW: 'Thấp', MEDIUM: 'Trung bình', HIGH: 'Cao', CRITICAL: 'Nghiêm trọng',
  CREATE: 'Tạo phiếu', ASSIGN: 'Phân công', START: 'Bắt đầu bảo trì', WORK_LOG: 'Nhật ký công việc', RESOLVE: 'Hoàn thành sửa chữa', CLOSE: 'Nghiệm thu', CANCEL: 'Hủy phiếu',
  fromStatus: 'Trạng thái trước', toStatus: 'Trạng thái sau', status: 'Trạng thái', technicianId: 'Kỹ thuật viên', previousTechnicianId: 'Kỹ thuật viên trước', description: 'Mô tả', result: 'Kết quả', note: 'Ghi chú', reason: 'Lý do',
}
function label(value: string, vi: boolean) { return vi ? labels[value] ?? value : value.replaceAll('_', ' ') }
function LogDescription({ value, vi }: { value: string | null; vi: boolean }) {
  if (!value) return <span>—</span>
  let parsed: unknown
  try { parsed = JSON.parse(value) } catch { return <p className="whitespace-pre-wrap break-words">{value}</p> }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return <p className="whitespace-pre-wrap break-words">{value}</p>
  return <dl className="space-y-1">{Object.entries(parsed).map(([k,v]) => <div key={k} className="break-words whitespace-pre-wrap"><dt className="inline font-medium">{label(k,vi)}: </dt><dd className="inline">{v == null ? '—' : typeof v === 'string' ? (['status','fromStatus','toStatus'].includes(k) ? label(v,vi) : v) : typeof v === 'object' ? JSON.stringify(v) : String(v)}</dd></div>)}</dl>
}
export default function MaintenanceDetail({ id, vi, onClose, canAssign, onChanged }: { id: number; vi: boolean; onClose: () => void; canAssign: boolean; onChanged: () => void }) {
  const { user } = useAuth()
  const [reload, setReload] = useState(0)
  const [page, setPage] = useState(0)
  const [detail, setDetail] = useState<{ key: number; data: MaintenanceTicket | null; error: string } | null>(null)
  const [history, setHistory] = useState<{ key: string; data: ApiPage<MaintenanceLog> | null; error: string } | null>(null)
  const historyKey = `${reload}:${page}`
  useEffect(() => {
    const c = new AbortController()
    maintenanceService.getById(id,c.signal).then(data => { if (!c.signal.aborted) setDetail({key:reload,data,error:''}) }).catch(e => { if (!c.signal.aborted) setDetail({key:reload,data:null,error:getApiErrorMessage(e)}) })
    return () => c.abort()
  }, [id,reload])
  useEffect(() => {
    const c = new AbortController()
    maintenanceService.getLogs(id,page,20,c.signal).then(data => { if (!c.signal.aborted) setHistory({key:historyKey,data,error:''}) }).catch(e => { if (!c.signal.aborted) setHistory({key:historyKey,data:null,error:getApiErrorMessage(e)}) })
    return () => c.abort()
  }, [id,page,historyKey])
  const current = detail?.key === reload ? detail : null
  const ticket = current?.data
  const logs = history?.key === historyKey ? history : null
  const date = (v: string | null) => formatOrderDate(v,vi?'vi':'en')
  const person = (name: string | undefined, userId: number | null) => name ?? (userId == null ? '—' : `#${userId}`)
  return <Dialog title={`${vi?'Chi tiết phiếu bảo trì':'Maintenance ticket details'} #${id}`} onClose={onClose} vi={vi}>
    <div className="space-y-4">
      <button className={button} onClick={() => {setPage(0);setReload(v=>v+1)}}>{vi?'Làm mới':'Refresh'}</button>
      {!current && <p>{vi?'Đang tải...':'Loading...'}</p>}
      {current?.error && <p role="alert" className="text-red-700">{current.error}</p>}
      {ticket && <>
        <section className={panel}>
          <div className="flex flex-wrap gap-2"><span className="rounded-full bg-indigo-50 px-3 py-1 text-xs text-indigo-700">{label(ticket.status,vi)}</span><span className="rounded-full bg-amber-50 px-3 py-1 text-xs text-amber-800">{label(ticket.priority,vi)}</span></div>
          <h3 className="mt-3 font-semibold break-words">{ticket.title}</h3><p className="mt-2 whitespace-pre-wrap break-words text-slate-600">{ticket.description ?? '—'}</p>
        </section>
        <section className={`${panel} grid gap-3 md:grid-cols-2 text-sm`}>
          <div>{vi?'Máy':'Machine'}: {ticket.machine?.machineCode ?? `#${ticket.machineId}`}</div>
          <div>{vi?'Thương hiệu (ID)':'Brand (ID)'}: {ticket.tenantId}</div>
          <div>{vi?'Người báo cáo':'Reporter'}: {person(ticket.reporter?.fullName,ticket.reportedByUserId)}</div>
          <div>{vi?'Kỹ thuật viên':'Technician'}: {ticket.assignedToUserId == null ? (vi?'Chưa phân công':'Unassigned') : person(ticket.assignee?.fullName,ticket.assignedToUserId)}</div>
          <div>{vi?'Ngày mở':'Opened'}: {date(ticket.openedAt)}</div><div>{vi?'Bắt đầu':'Started'}: {date(ticket.startedAt)}</div>
          <div>{vi?'Hoàn thành sửa chữa':'Resolved'}: {date(ticket.resolvedAt)}</div><div>{vi?'Cập nhật cuối':'Last updated'}: {date(ticket.updatedAt)}</div>
          <div className="md:col-span-2 break-words">{vi?'Cảnh báo liên quan':'Related alert'}: {ticket.alertId == null ? '—' : `#${ticket.alertId} ${ticket.alert?.title ?? ''} ${ticket.alert?.status ? `(${(vi ? ({ OPEN: 'Mới', ACKNOWLEDGED: 'Đã tiếp nhận', RESOLVED: 'Đã xử lý', DISMISSED: 'Đã bỏ qua' } as Record<string,string>)[ticket.alert.status] ?? ticket.alert.status : ticket.alert.status.replaceAll('_',' '))})` : ''}`}</div>
        </section>
        {canAssign && ticket.status === 'OPEN' && <AssignTechnician ticket={ticket} vi={vi} onAssigned={() => {setPage(0);setReload(v=>v+1);onChanged()}}/>}
        <MaintenanceWorkflow key={`${ticket.id}:${reload}`} ticket={ticket} vi={vi} technician={user?.role === 'TECHNICIAN' && Number(user.id) === ticket.assignedToUserId} operations={canAssign} onChanged={() => {setPage(0);setReload(v=>v+1);onChanged()}}/>
        {(ticket.resolutionDescription || ticket.result) && <section className={panel}><h3 className="font-semibold">{vi?'Kết quả sửa chữa':'Repair results'}</h3><p className="mt-2 whitespace-pre-wrap break-words">{ticket.resolutionDescription ?? '—'}</p><p className="mt-2 whitespace-pre-wrap break-words">{ticket.result ?? '—'}</p></section>}
        <section className={panel}><h3 className="mb-4 font-semibold">{vi?'Lịch sử bảo trì':'Maintenance history'}</h3>
          {!logs && <p>{vi?'Đang tải nhật ký...':'Loading history...'}</p>}{logs?.error && <p role="alert" className="text-red-700">{logs.error}</p>}
          {logs?.data?.content.length === 0 && <p className="text-slate-500">{vi?'Chưa có nhật ký':'No history yet'}</p>}
          <div className="space-y-3">{logs?.data?.content.map(log => <article key={log.id} className="rounded-xl border border-slate-200 p-3 text-sm"><div className="flex flex-wrap justify-between gap-2"><strong>{label(log.action,vi)}</strong><span className="text-slate-500">{date(log.createdAt)}</span></div><p className="my-2 text-xs text-slate-500">{vi?'Người thực hiện':'Actor'}: {log.performedByUserId == null ? '—' : `#${log.performedByUserId}`}</p><LogDescription value={log.description} vi={vi}/></article>)}</div>
          <Pager data={logs?.data ?? null} page={page} onChange={setPage} vi={vi}/>
        </section>
      </>}
    </div>
  </Dialog>
}
