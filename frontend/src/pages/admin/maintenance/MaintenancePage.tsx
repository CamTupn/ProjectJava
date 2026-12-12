import { useLocation } from 'react-router-dom'
import { verificationTitle } from './verificationTicket'
import { useEffect, useState } from 'react'
import MaintenanceDetail from './MaintenanceDetail'
import { CreateTicket } from './MaintenanceActions'
import { Eye, RefreshCw } from 'lucide-react'
import { useAuth } from '../../../auth/useAuth'
import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import { maintenanceService } from '../../../services/maintenanceService'
import { getApiErrorMessage } from '../../../services/apiClient'
import type { MaintenanceStatus, MaintenancePriority, MaintenanceTicket, MaintenanceUserSummary } from '../../../types/maintenanceApiTypes'
import type { ApiPage } from '../../../types/monitoringApiTypes'
import { formatOrderDate } from '../orders/orderUtils'
import { Pager } from '../monitoring/MonitoringControls'
import { button, control, panel, primary, useMetadata } from '../monitoring/monitoringUtils'

const statuses: MaintenanceStatus[] = ['OPEN', 'IN_PROGRESS', 'ON_HOLD', 'RESOLVED', 'CLOSED', 'CANCELLED']
const priorities: MaintenancePriority[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL']
const translations: Record<string, string> = { OPEN: 'Chờ xử lý', IN_PROGRESS: 'Đang bảo trì', ON_HOLD: 'Tạm dừng', RESOLVED: 'Đã sửa chữa', CLOSED: 'Đã nghiệm thu', CANCELLED: 'Đã hủy', LOW: 'Thấp', MEDIUM: 'Trung bình', HIGH: 'Cao', CRITICAL: 'Nghiêm trọng' }
function text(value: string, vi: boolean) { return vi ? translations[value] ?? value : value.replaceAll('_', ' ') }
function Pill({ value, vi }: { value: string; vi: boolean }) {
  const color = ['CLOSED', 'RESOLVED', 'LOW'].includes(value) ? 'bg-green-50 text-green-700' : ['CRITICAL', 'CANCELLED'].includes(value) ? 'bg-red-50 text-red-700' : ['OPEN', 'HIGH', 'ON_HOLD'].includes(value) ? 'bg-amber-50 text-amber-800' : 'bg-indigo-50 text-indigo-700'
  return <span className={`inline-block rounded-full px-2.5 py-1 text-xs font-medium ${color}`}>{text(value, vi)}</span>
}
export default function MaintenancePage() {
  const { user } = useAuth()
  const location = useLocation()
  return <MaintenanceList key={`${user?.id}-${user?.role}-${user?.tenantId}-${location.key}`} />
}
function MaintenanceList() {
  const { user } = useAuth()
  const [language] = useManagementLanguage()
  const vi = language === 'vi'
  const meta = useMetadata()
  const operations = user?.role === 'OPERATIONS_MANAGER'
  const [creating, setCreating] = useState(false)
  const [selectedId, setSelectedId] = useState<number | null>(() => { const id = Number(new URLSearchParams(window.location.search).get('detail')); return Number.isSafeInteger(id) && id > 0 ? id : null })
  const [tenant, setTenant] = useState('')
  const [machine, setMachine] = useState('')
  const [technician, setTechnician] = useState('')
  const [status, setStatus] = useState<MaintenanceStatus | ''>('')
  const [priority, setPriority] = useState<MaintenancePriority | ''>('')
  const [page, setPage] = useState(0)
  const [reload, setReload] = useState(0)
  const [technicians, setTechnicians] = useState<{ rows: MaintenanceUserSummary[]; error: string } | null>(null)
  const tenantId = meta.superAdmin && tenant ? Number(tenant) : undefined
  const machineId = machine ? Number(machine) : undefined
  const technicianId = operations && technician ? Number(technician) : undefined
  const summaryKey = JSON.stringify([tenantId, machineId, technicianId, priority, reload])
  const listKey = JSON.stringify([summaryKey, status, page])
  const [summary, setSummary] = useState<{ key: string; counts: number[]; error: string } | null>(null)
  const [result, setResult] = useState<{ key: string; data: ApiPage<MaintenanceTicket> | null; error: string } | null>(null)
  useEffect(() => {
    if (!operations) return
    const c = new AbortController()
    maintenanceService.getTechnicians(c.signal).then(rows => { if (!c.signal.aborted) setTechnicians({ rows, error: '' }) }).catch(e => { if (!c.signal.aborted) setTechnicians({ rows: [], error: getApiErrorMessage(e) }) })
    return () => c.abort()
  }, [operations, reload])
  useEffect(() => {
    const c = new AbortController()
    Promise.all(statuses.map(s => maintenanceService.list({ tenantId, machineId, technicianId, priority: priority || undefined, status: s, page: 0, size: 1 }, c.signal))).then(p => { if (!c.signal.aborted) setSummary({ key: summaryKey, counts: p.map(x => x.totalElements), error: '' }) }).catch(e => { if (!c.signal.aborted) setSummary({ key: summaryKey, counts: [], error: getApiErrorMessage(e) }) })
    return () => c.abort()
  }, [tenantId, machineId, technicianId, priority, summaryKey])
  useEffect(() => {
    const c = new AbortController()
    maintenanceService.list({ tenantId, machineId, technicianId, priority: priority || undefined, status: status || undefined, page, size: 20 }, c.signal).then(data => { if (!c.signal.aborted) setResult({ key: listKey, data, error: '' }) }).catch(e => { if (!c.signal.aborted) setResult({ key: listKey, data: null, error: getApiErrorMessage(e) }) })
    return () => c.abort()
  }, [tenantId, machineId, technicianId, priority, status, page, listKey])
  const current = result?.key === listKey ? result : null
  const data = current?.data ?? null
  const counts = summary?.key === summaryKey ? summary : null
  const machines = meta.rows.filter(r => !tenantId || r.tenantId === tenantId)
  function clear() { setTenant(''); setMachine(''); setTechnician(''); setPriority(''); setStatus(''); setPage(0) }
  return <div className="space-y-6">
    <header className="flex flex-wrap items-center justify-between gap-3"><div><h1 className="text-2xl font-bold">{vi ? 'Quản lý bảo trì' : 'Maintenance management'}</h1><p className="text-sm text-slate-500">{vi ? 'Theo dõi phiếu bảo trì và tiến độ sửa chữa' : 'Track maintenance tickets and repair progress'}</p></div><div className="flex flex-wrap gap-2">{operations && <button className={primary} disabled={meta.loading || !!meta.error} onClick={() => setCreating(true)}>{vi ? 'Tạo phiếu bảo trì' : 'Create ticket'}</button>}<button className={`${primary} flex items-center gap-2`} onClick={() => { setPage(0); setReload(v => v + 1) }}><RefreshCw size={16}/>{vi ? 'Làm mới' : 'Refresh'}</button></div></header>
    {meta.error && <p role="alert" className="text-red-700">{meta.error}</p>}
    <section className={`${panel} space-y-3`}><h2 className="font-semibold">{vi ? 'Bộ lọc phiếu bảo trì' : 'Ticket filters'}</h2><div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
      {meta.superAdmin && <label className="space-y-1 text-sm">{vi ? 'Thương hiệu' : 'Brand'}<select className={control} value={tenant} onChange={e => { setTenant(e.target.value); setMachine(''); setPage(0) }}><option value="">{vi ? 'Tất cả thương hiệu' : 'All brands'}</option>{meta.tenants.map(t => <option key={t.id} value={t.id}>{t.name} — {t.code}</option>)}</select></label>}
      <label className="space-y-1 text-sm">{vi ? 'Máy nước hoa' : 'Machine'}<select className={control} value={machine} onChange={e => { setMachine(e.target.value); setPage(0) }}><option value="">{vi ? 'Tất cả máy' : 'All machines'}</option>{machines.map(m => <option key={m.machineId} value={m.machineId}>{m.machineCode ?? `#${m.machineId}`} — {m.locationName ?? '—'}</option>)}</select></label>
      <label className="space-y-1 text-sm">{vi ? 'Trạng thái' : 'Status'}<select className={control} value={status} onChange={e => { setStatus(e.target.value as MaintenanceStatus | ''); setPage(0) }}><option value="">{vi ? 'Tất cả trạng thái' : 'All statuses'}</option>{statuses.map(s => <option key={s} value={s}>{text(s, vi)}</option>)}</select></label>
      <label className="space-y-1 text-sm">{vi ? 'Mức ưu tiên' : 'Priority'}<select className={control} value={priority} onChange={e => { setPriority(e.target.value as MaintenancePriority | ''); setPage(0) }}><option value="">{vi ? 'Tất cả mức ưu tiên' : 'All priorities'}</option>{priorities.map(p => <option key={p} value={p}>{text(p, vi)}</option>)}</select></label>
      {operations && <label className="space-y-1 text-sm">{vi ? 'Kỹ thuật viên' : 'Technician'}<select className={control} value={technician} onChange={e => { setTechnician(e.target.value); setPage(0) }}><option value="">{vi ? 'Tất cả kỹ thuật viên' : 'All technicians'}</option>{technicians?.rows.map(t => <option key={t.id} value={t.id}>{t.fullName}</option>)}</select></label>}
    </div>{operations && technicians?.error && <p role="alert" className="text-red-700">{technicians.error}</p>}<button className={button} onClick={clear}>{vi ? 'Xóa bộ lọc' : 'Clear filters'}</button></section>
    <section><p className="mb-2 text-sm text-slate-500">{vi ? 'Thống kê theo bộ lọc, không áp dụng trạng thái' : 'Counts respect filters except status'}</p>{counts?.error && <p role="alert" className="text-red-700">{counts.error}</p>}<div className="grid gap-3 grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">{statuses.map((s,i) => <div key={s} className={panel}><p className="text-sm text-slate-500">{text(s,vi)}</p><p className="mt-2 text-2xl font-bold">{counts?.counts[i] ?? '—'}</p></div>)}</div></section>
    <section className={panel}><h2 className="mb-4 font-semibold">{vi ? 'Danh sách phiếu bảo trì' : 'Maintenance tickets'}</h2>{current?.error && <p role="alert" className="text-red-700">{current.error}</p>}<div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-slate-50"><tr>{(vi ? ['Phiếu bảo trì','Máy / Địa điểm','Kỹ thuật viên','Ưu tiên','Trạng thái','Ngày mở','Thao tác'] : ['Ticket','Machine / Location','Technician','Priority','Status','Opened','Action']).map(h => <th key={h} className="p-3">{h}</th>)}</tr></thead><tbody>{data?.content.map(t => { const m = meta.rows.find(r => r.machineId === t.machineId && r.tenantId === t.tenantId); return <tr key={t.id} className="border-b border-gray-100"><td className="p-3"><strong>#{t.id} · {verificationTitle(t.title,vi)}</strong>{meta.superAdmin && <p className="text-slate-500">{meta.tenants.find(b => b.id === t.tenantId)?.name ?? `#${t.tenantId}`}</p>}</td><td className="p-3"><strong>{m?.machineCode ?? t.machine?.machineCode ?? `#${t.machineId}`}</strong><p className="text-slate-500">{m?.locationName ?? ''}</p></td><td className="p-3">{t.assignedToUserId == null ? (vi ? 'Chưa phân công' : 'Unassigned') : t.assignee?.fullName ?? technicians?.rows.find(u => u.id === t.assignedToUserId)?.fullName ?? (user?.role === 'TECHNICIAN' && Number(user.id) === t.assignedToUserId ? user.name : `#${t.assignedToUserId}`)}</td><td className="p-3"><Pill value={t.priority} vi={vi}/></td><td className="p-3"><Pill value={t.status} vi={vi}/></td><td className="p-3">{formatOrderDate(t.openedAt,language)}</td><td className="p-3"><button className={`${button} text-indigo-700`} aria-label={`${vi ? 'Xem phiếu' : 'View ticket'} #${t.id}`} onClick={() => setSelectedId(t.id)}><Eye size={17}/></button></td></tr> })}</tbody></table></div>{!current ? <p className="p-4">{vi ? 'Đang tải...' : 'Loading...'}</p> : data?.content.length === 0 && <p className="p-4">{vi ? 'Không có phiếu bảo trì' : 'No maintenance tickets'}</p>}<Pager data={data} page={page} onChange={setPage} vi={vi}/></section>
    {creating && operations && <CreateTicket vi={vi} machines={meta.rows} onClose={() => setCreating(false)} onCreated={id => { setCreating(false); clear(); setReload(v => v + 1); setSelectedId(id) }}/>}
    {selectedId !== null && <MaintenanceDetail key={selectedId} id={selectedId} tenantName={meta.rows.find(r=>r.machineId===data?.content.find(t=>t.id===selectedId)?.machineId)?.tenantName} locationName={meta.rows.find(r=>r.machineId===data?.content.find(t=>t.id===selectedId)?.machineId)?.locationName} vi={vi} canAssign={operations} onChanged={() => { setPage(0); setReload(v => v + 1) }} onClose={() => setSelectedId(null)}/>}
  </div>
}
