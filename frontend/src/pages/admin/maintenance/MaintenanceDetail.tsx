import TicketVerification from './TicketVerification'
import { verificationCommandId, verificationTitle } from './verificationTicket'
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
function label(value: string, vi: boolean, verification = false) {
  if (verification) {
    const localized: Record<string, [string, string]> = {
      IN_PROGRESS: ['Đang xác minh', 'Verifying'], RESOLVED: ['Đã xác minh', 'Verified'],
      START: ['Bắt đầu xác minh', 'Start verification'], RESOLVE: ['Hoàn thành xác minh', 'Complete verification'],
    }
    if (localized[value]) return localized[value][vi ? 0 : 1]
  }
  return vi ? labels[value] ?? value : value.replaceAll('_', ' ')
}
function verificationResult(value: string | null, vi: boolean, verification: boolean) {
  if (!value) return '—'
  if (!verification) return value
  if (value === 'FAILED') return vi ? 'Xác nhận xịt thất bại' : 'Confirmed dispense failure'
  if (value === 'SUCCESS') return vi ? 'Xác nhận xịt thành công' : 'Confirmed dispense success'
  const match = /^\[DISPENSE #(\d+)\] Verification completed after reconciliation$/.exec(value)
  if (match) return vi ? `Lệnh xịt #${match[1]}: Đã hoàn thành xác minh sau đối soát` : `Dispense #${match[1]}: Verification completed after reconciliation`
  return value
}
function LogDescription({ value, vi, names, verification }: { value: string | null; vi: boolean; names: Map<number, string>; verification: boolean }) {
  if (!value) return <span>—</span>
  let parsed: unknown
  try { parsed = JSON.parse(value) } catch { return <p className="whitespace-pre-wrap break-words">{value}</p> }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return <p className="whitespace-pre-wrap break-words">{value}</p>
  return <dl className="space-y-1">{Object.entries(parsed).filter(([k]) => !(k === 'fromStatus' && 'toStatus' in parsed && 'fromStatus' in parsed && parsed.fromStatus === parsed.toStatus)).map(([k,v]) => <div key={k} className="break-words whitespace-pre-wrap"><dt className="inline font-medium">{label(k,vi)}: </dt><dd className="inline">{v == null ? '—' : ['technicianId','previousTechnicianId'].includes(k) ? (names.get(Number(v)) ?? `${vi ? 'Người dùng' : 'User'} #${v}`) : typeof v === 'string' ? (['status','fromStatus','toStatus'].includes(k) ? label(v,vi,verification) : (['description','result'].includes(k) ? verificationResult(v,vi,verification) : v)) : typeof v === 'object' ? JSON.stringify(v) : String(v)}</dd></div>)}</dl>
}
export default function MaintenanceDetail({ id, vi, onClose, canAssign, onChanged, tenantName, locationName }: { id: number; vi: boolean; onClose: () => void; canAssign: boolean; onChanged: () => void; tenantName?: string | null; locationName?: string | null }) {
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
  const commandId = ticket ? verificationCommandId(ticket.title) : null
  const logs = history?.key === historyKey ? history : null
  const date = (v: string | null) => formatOrderDate(v,vi?'vi':'en')
  const person = (name: string | undefined, userId: number | null) => name ?? (userId == null ? '—' : `#${userId}`)
  const names = new Map<number, string>()
  for (const person of [ticket?.reporter, ticket?.assignee]) if (person?.fullName) names.set(person.id, person.fullName)
  for (const log of logs?.data?.content ?? []) if (log.performedByUserId != null && log.performedByName) names.set(log.performedByUserId, log.performedByName)
  return <Dialog title={`${commandId !== null ? (vi?'Chi tiết phiếu xác minh':'Verification ticket details') : (vi?'Chi tiết phiếu bảo trì':'Maintenance ticket details')} #${id}`} onClose={onClose} vi={vi}>
    <div className="space-y-4">
      <button className={button} onClick={() => {setPage(0);setReload(v=>v+1)}}>{vi?'Làm mới':'Refresh'}</button>
      {!current && <p>{vi?'Đang tải...':'Loading...'}</p>}
      {current?.error && <p role="alert" className="text-red-700">{current.error}</p>}
      {ticket && <>
        <section className={panel}>
          <div className="flex flex-wrap gap-2"><span className="rounded-full bg-indigo-50 px-3 py-1 text-xs text-indigo-700">{label(ticket.status,vi,commandId !== null)}</span><span className="rounded-full bg-amber-50 px-3 py-1 text-xs text-amber-800">{label(ticket.priority,vi)}</span></div>
          <h3 className="mt-3 font-semibold break-words">{verificationTitle(ticket.title,vi)}</h3><p className="mt-2 whitespace-pre-wrap break-words text-slate-600">{commandId !== null ? (vi?'Kiểm tra bằng chứng của lệnh xịt. Không phát lại lệnh.':'Investigate evidence for the command. Do not repeat dispensing.') : ticket.description ?? '—'}</p>
        </section>
        <section className={`${panel} grid gap-3 md:grid-cols-2 text-sm`}>
          <div>{vi?'Máy':'Machine'}: {ticket.machine?.machineCode ?? `#${ticket.machineId}`}{locationName && <p className="text-slate-500">{locationName}</p>}</div>
          <div>{vi?'Thương hiệu':'Brand'}: {tenantName ?? (vi?'Không có tên thương hiệu':'Brand name unavailable')}</div>
          <div>{vi?'Người báo cáo':'Reporter'}: {person(ticket.reporter?.fullName,ticket.reportedByUserId)}</div>
          <div>{vi?'Kỹ thuật viên':'Technician'}: {ticket.assignedToUserId == null ? (vi?'Chưa phân công':'Unassigned') : person(ticket.assignee?.fullName,ticket.assignedToUserId)}</div>
          <div>{vi?'Ngày mở':'Opened'}: {date(ticket.openedAt)}</div><div>{vi?'Bắt đầu':'Started'}: {date(ticket.startedAt)}</div>
          <div>{commandId !== null ? (vi?'Hoàn thành xác minh':'Verification completed') : (vi?'Hoàn thành sửa chữa':'Resolved')}: {date(ticket.resolvedAt)}</div><div>{vi?'Cập nhật cuối':'Last updated'}: {date(ticket.updatedAt)}</div>
          <div className="md:col-span-2 break-words">{vi?'Cảnh báo liên quan':'Related alert'}: {ticket.alertId == null ? '—' : `#${ticket.alertId} ${ticket.alert?.title ?? ''} ${ticket.alert?.status ? `(${(vi ? ({ OPEN: 'Mới', ACKNOWLEDGED: 'Đã tiếp nhận', RESOLVED: 'Đã xử lý', DISMISSED: 'Đã bỏ qua' } as Record<string,string>)[ticket.alert.status] ?? ticket.alert.status : ticket.alert.status.replaceAll('_',' '))})` : ''}`}</div>
        </section>
        {canAssign && ticket.status === 'OPEN' && <AssignTechnician ticket={ticket} vi={vi} onAssigned={() => {setPage(0);setReload(v=>v+1);onChanged()}}/>}
        <MaintenanceWorkflow verification={commandId !== null} key={`workflow:${ticket.id}:${reload}`} ticket={ticket} vi={vi} technician={user?.role === 'TECHNICIAN' && Number(user.id) === ticket.assignedToUserId} operations={canAssign} onChanged={() => {setPage(0);setReload(v=>v+1);onChanged()}}/>
        {commandId !== null && <TicketVerification key={`verification:${ticket.id}:${reload}`} ticket={ticket} commandId={commandId} vi={vi} technician={user?.role === 'TECHNICIAN' && Number(user.id) === ticket.assignedToUserId} onChanged={() => {setPage(0);setReload(v=>v+1);onChanged()}}/>}
        {(ticket.resolutionDescription || ticket.result) && <section className={panel}><h3 className="font-semibold">{commandId !== null ? (vi?'Kết quả xác minh':'Verification results') : (vi?'Kết quả sửa chữa':'Repair results')}</h3><p className="mt-2 whitespace-pre-wrap break-words">{verificationResult(ticket.resolutionDescription,vi,commandId !== null)}</p><p className="mt-2 whitespace-pre-wrap break-words">{verificationResult(ticket.result,vi,commandId !== null)}</p></section>}
        <details className={panel}><summary className="mb-4 cursor-pointer font-semibold">{commandId !== null ? (vi?'Lịch sử xử lý':'Processing history') : (vi?'Lịch sử bảo trì':'Maintenance history')}</summary>
          {!logs && <p>{vi?'Đang tải nhật ký...':'Loading history...'}</p>}{logs?.error && <p role="alert" className="text-red-700">{logs.error}</p>}
          {logs?.data?.content.length === 0 && <p className="text-slate-500">{vi?'Chưa có nhật ký':'No history yet'}</p>}
          <div className="space-y-3">{logs?.data?.content.map(log => <article key={log.id} className="rounded-xl border border-slate-200 p-3 text-sm"><div className="flex flex-wrap justify-between gap-2"><strong>{label(log.action,vi,commandId !== null)}</strong><span className="text-slate-500">{date(log.createdAt)}</span></div><p className="my-2 text-xs text-slate-500">{vi?'Người thực hiện':'Actor'}: {log.performedByName ?? (log.performedByUserId == null ? '—' : `${vi?'Người dùng':'User'} #${log.performedByUserId}`)}</p><LogDescription value={log.description} vi={vi} names={names} verification={commandId !== null}/></article>)}</div>
          {(logs?.data?.totalPages ?? 0) > 1 && <Pager data={logs?.data ?? null} page={page} onChange={setPage} vi={vi}/>}
        </details>
      </>}
    </div>
  </Dialog>
}
