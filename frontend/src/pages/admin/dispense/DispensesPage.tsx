import { useEffect, useState } from 'react'
import { useLocation, useSearchParams } from 'react-router-dom'
import { Eye, RefreshCw } from 'lucide-react'
import { useAuth } from '../../../auth/useAuth'
import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import ScopeFilters from '../../../components/filters/ScopeFilters'
import { emptyScope, matchesScope, type ScopeRow } from '../../../components/filters/scopeTypes'
import { dispenseService } from '../../../services/dispenseService'
import { machineService } from '../../../services/machineService'
import { tenantService } from '../../../services/tenantService'
import { getApiErrorMessage } from '../../../services/apiClient'
import { DISPENSE_STATUSES, type DispenseCommand } from '../../../types/dispenseApiTypes'
import { formatOrderDate } from '../orders/orderUtils'
import { dispenseLabels, statusGroups } from './dispenseLabels'
import DispenseStatusBadge from './DispenseStatusBadge'
import DispenseDetail from './DispenseDetail'
const PAGE_SIZE = 10
const control = 'w-full rounded-xl border border-gray-200 bg-white px-3 py-3 text-sm'
export default function DispensesPage() {
  const { user } = useAuth()
  const { search: routeSearch } = useLocation()
  return <DispenseList key={`${routeSearch}-${user?.id}-${user?.tenantId}-${user?.role}`} />
}
function DispenseList() {
  const { user } = useAuth()
  const { pathname, search: routeQuery } = useLocation()
  const showTenant = pathname.startsWith('/admin/')
  const [language] = useManagementLanguage()
  const vi = language === 'vi'
  const [commands, setCommands] = useState<DispenseCommand[]>([])
  const [rows, setRows] = useState<ScopeRow[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [metadataError, setMetadataError] = useState(false)
  const [reload, setReload] = useState(0)
  const [scope, setScope] = useState(emptyScope)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState(() => new URLSearchParams(routeQuery).get('status') === 'UNCERTAIN' ? 'UNCERTAIN' : '')
  const [kind, setKind] = useState('')
  const [page, setPage] = useState(1)
  const [params, setParams] = useSearchParams()
  const initialId = Number(params.get('detail'))
  const [selected, setSelected] = useState<number | null>(() => Number.isSafeInteger(initialId) && initialId > 0 ? initialId : null)
  function clearDetailParam() {
    if (params.has('detail')) { const next = new URLSearchParams(params); next.delete('detail'); setParams(next, {replace:true}) }
  }
  const tenantName = user?.tenantName ?? null
  const tenantCode = user?.tenantCode ?? null
  useEffect(() => {
    const c = new AbortController()
    Promise.allSettled([dispenseService.getAll({}, c.signal), machineService.getAll(), showTenant ? tenantService.getAll() : Promise.resolve([])]).then(([d, m, t]) => {
      if (c.signal.aborted) return
      if (d.status === 'fulfilled') setCommands(d.value)
      else setError(getApiErrorMessage(d.reason))
      const tenants = t.status === 'fulfilled' ? t.value : []
      const machines = m.status === 'fulfilled' ? m.value : []
      setRows(machines.map(machine => {
        const tenant = tenants.find(item => item.id === machine.tenantId)
        return { tenantId: machine.tenantId, tenantName: tenant?.name ?? (!showTenant ? tenantName : null), tenantCode: tenant?.code ?? (!showTenant ? tenantCode : null), machineId: machine.id, machineCode: machine.machineCode, locationId: machine.locationId, locationName: machine.location?.name ?? null }
      }))
      setMetadataError(m.status === 'rejected' || t.status === 'rejected')
      setLoading(false)
    })
    return () => c.abort()
  }, [reload, showTenant, tenantName, tenantCode])
  const byMachine = new Map(rows.map(row => [row.machineId, row]))
  const scoped = commands.filter(command => {
    const row = byMachine.get(command.machineId)
    return row ? matchesScope(row, scope) : !scope.tenant && !scope.location && (!scope.machine || String(command.machineId) === scope.machine)
  })
  const filtered = scoped.filter(command => {
    const row = byMachine.get(command.machineId)
    return (!status || command.status === status || statusGroups.some(g => g.id === status && g.statuses.includes(command.status))) && (!kind || command.commandType === kind) && [command.id, command.commandToken, command.orderId, command.machineId, row?.machineCode, row?.tenantName, row?.tenantCode, row?.locationName].join(' ').toLowerCase().includes(search.trim().toLowerCase())
  }).sort((a, b) => b.id - a.id)
  const totalPages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE))
  const currentPage = Math.min(page, totalPages)
  const stats = [
    [vi ? 'Tổng lệnh' : 'Total commands', scoped.length],
    [vi ? 'Đang xử lý' : 'Processing', scoped.filter(c => ['PENDING', 'SENT', 'ACKNOWLEDGED'].includes(c.status)).length],
    [vi ? 'Thành công' : 'Successful', scoped.filter(c => c.status === 'SUCCESS').length],
    [vi ? 'Thất bại' : 'Failed', scoped.filter(c => c.status === 'FAILED').length],
    [vi ? 'Cần đối soát' : 'Requires review', scoped.filter(c => c.status === 'UNCERTAIN').length],
    [vi ? 'Đã hủy' : 'Cancelled', scoped.filter(c => c.status === 'CANCELLED').length],
  ] as const
  const refresh = () => { setLoading(true); setError(''); setMetadataError(false); setCommands([]); setRows([]); setScope(emptyScope); setPage(1); setReload(n => n + 1) }
  const detailCommand = commands.find(c => c.id === selected)
  return <div className="space-y-6 p-1 text-slate-800">
    <header className="flex flex-wrap items-center justify-between gap-3"><div><h1 className="text-2xl font-bold">{vi ? 'Quản lý lệnh xịt' : 'Dispense management'}</h1><p className="text-sm text-slate-500">{vi ? 'Theo dõi lệnh và kết quả thực thi của thiết bị.' : 'Track device commands and execution results.'}</p></div><button type="button" disabled={loading} onClick={refresh} className="flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-3 text-sm text-white disabled:opacity-50"><RefreshCw size={16}/>{vi ? 'Làm mới' : 'Refresh'}</button></header>
    <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-6">{stats.map(([label, count]) => <div key={label} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><div className="text-sm text-slate-500">{label}</div><div className="mt-2 text-2xl font-bold">{loading || error ? '—' : count}</div></div>)}</div>
    <section className="space-y-4 rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
      <ScopeFilters rows={rows} value={scope} onChange={next => { setScope(next); setPage(1) }} language={language} showTenant={showTenant} disabled={loading}/>
      <div className="grid gap-3 md:grid-cols-3"><input aria-label={vi ? 'Tìm kiếm' : 'Search'} className={control} placeholder={vi ? 'Mã lệnh, đơn hàng, máy...' : 'Command, order, machine...'} value={search} onChange={e => { setSearch(e.target.value); setPage(1) }}/><select aria-label={vi ? 'Trạng thái' : 'Status'} className={control} value={status} onChange={e => { setStatus(e.target.value); setPage(1) }}><option value="">{vi ? 'Tất cả trạng thái' : 'All statuses'}</option><optgroup label={vi ? "Nhóm nghiệp vụ" : "Workflow groups"}>{statusGroups.map(g => <option key={g.id} value={g.id}>{g[language]}</option>)}</optgroup><optgroup label={vi ? "Trạng thái chi tiết" : "Detailed statuses"}>{DISPENSE_STATUSES.map(s => <option key={s} value={s}>{dispenseLabels[s][language]}</option>)}</optgroup></select><select aria-label={vi ? 'Loại lệnh' : 'Command type'} className={control} value={kind} onChange={e => { setKind(e.target.value); setPage(1) }}><option value="">{vi ? 'Tất cả loại lệnh' : 'All command types'}</option><option value="CUSTOMER_ORDER">{vi ? 'Xịt theo đơn hàng' : 'Customer dispense'}</option><option value="DIAGNOSTIC">{vi ? 'Xịt kiểm tra kỹ thuật' : 'Technical test'}</option></select></div>
      {metadataError && <p role="alert" className="rounded-xl bg-amber-50 p-3 text-sm text-amber-800">{vi ? 'Không tải được đầy đủ thông tin máy hoặc thương hiệu. Bộ lọc phạm vi có thể thiếu dữ liệu.' : 'Machine or brand metadata could not be fully loaded. Scope filters may be incomplete.'}</p>}
      {loading ? <p className="p-8 text-center">{vi ? 'Đang tải...' : 'Loading...'}</p> : error ? <p role="alert" className="p-4 text-red-700">{error}</p> : filtered.length === 0 ? <p className="p-8 text-center text-slate-500">{vi ? 'Không tìm thấy lệnh xịt phù hợp.' : 'No matching dispense commands.'}</p> : <div className="overflow-x-auto"><table className="w-full min-w-[850px] text-left text-sm"><thead className="bg-slate-50 text-slate-600"><tr>{[vi ? 'Mã lệnh' : 'Command', vi ? 'Đơn hàng' : 'Order', ...(showTenant ? [vi ? 'Thương hiệu' : 'Brand'] : []), vi ? 'Máy nước hoa' : 'Machine', vi ? 'Khe chứa' : 'Slot', vi ? 'Lượng yêu cầu' : 'Requested volume', vi ? 'Trạng thái' : 'Status', vi ? 'Ngày tạo' : 'Created', vi ? 'Thao tác' : 'Action'].map(label => <th key={label} className="px-3 py-3 font-semibold">{label}</th>)}</tr></thead><tbody>{filtered.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE).map(command => { const row = byMachine.get(command.machineId); return <tr key={command.id} className="border-b border-gray-100 hover:bg-slate-50"><td className="px-3 py-4 font-semibold text-indigo-600">#{command.id}<div className="text-xs font-normal text-slate-500">{command.commandType === 'CUSTOMER_ORDER' ? (vi ? 'Xịt theo đơn hàng' : 'Customer dispense') : (vi ? 'Xịt kiểm tra kỹ thuật' : 'Technical test')}</div></td><td className="px-3 py-4">{command.orderId == null ? '—' : `#${command.orderId}`}</td>{showTenant && <td className="px-3 py-4">{row?.tenantName ?? row?.tenantCode ?? '—'}<div className="text-xs text-slate-500">{row?.tenantCode}</div></td>}<td className="px-3 py-4 font-medium">{row?.machineCode ?? `#${command.machineId}`}<div className="text-xs font-normal text-slate-500">{row?.locationName}</div></td><td className="px-3 py-4">{command.slotNumber != null ? `${vi ? "Khe" : "Slot"} ${command.slotNumber}` : `ID ${command.slotId}`}{command.productName && <div className="text-xs text-slate-500">{command.productName}</div>}</td><td className="px-3 py-4">{command.volumeMl} ml</td><td className="px-3 py-4"><DispenseStatusBadge status={command.status} language={language}/></td><td className="px-3 py-4 whitespace-nowrap">{formatOrderDate(command.createdAt, language)}</td><td className="px-3 py-4"><button type="button" aria-label={`${vi ? 'Xem lệnh' : 'View command'} ${command.id}`} onClick={() => setSelected(command.id)} className="rounded-lg bg-indigo-50 p-2 text-indigo-600"><Eye size={18}/></button></td></tr> })}</tbody></table></div>}
      {!loading && !error && <footer className="flex flex-wrap items-center justify-between gap-2 text-sm text-slate-500"><span>{filtered.length} {vi ? 'lệnh xịt' : 'commands'}</span><div className="flex items-center gap-3"><button type="button" className="rounded-lg border px-3 py-2 disabled:opacity-40" disabled={currentPage <= 1} onClick={() => setPage(currentPage - 1)}>{vi ? 'Trước' : 'Previous'}</button><span>{currentPage}/{totalPages}</span><button type="button" className="rounded-lg border px-3 py-2 disabled:opacity-40" disabled={currentPage >= totalPages} onClick={() => setPage(currentPage + 1)}>{vi ? 'Sau' : 'Next'}</button></div></footer>}
    </section>
    {selected !== null && <DispenseDetail onChanged={() => setReload(n => n + 1)} key={selected} id={selected} scopeRow={detailCommand ? byMachine.get(detailCommand.machineId) : undefined} language={language} onClose={() => { clearDetailParam(); setSelected(null) }}/>}
  </div>
}
