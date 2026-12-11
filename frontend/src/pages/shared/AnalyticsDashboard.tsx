import { useEffect, useState } from 'react'
import { RefreshCw } from 'lucide-react'
import DashboardVisuals from './DashboardVisuals'
import { useAuth } from '../../auth/useAuth'
import { useManagementLanguage } from '../../i18n/useManagementLanguage'
import { dashboardService } from '../../services/dashboardService'
import { alertService } from '../../services/alertService'
import { tenantService } from '../../services/tenantService'
import { machineService } from '../../services/machineService'
import { getApiErrorMessage } from '../../services/apiClient'
import type { DashboardFilters, DashboardOverviewResponse } from '../../types/analyticsApiTypes'
import type { Tenant } from '../../types/tenant'

const panel = 'rounded-2xl border border-slate-200 bg-white p-4 shadow-sm'
const control = 'w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm'
type Option = { machineId: number; machineCode: string; locationId: number | null; locationName: string | null; tenantId?: number }
type Result = { key: string; data: DashboardOverviewResponse | null; error: string }
function dateRange(days: number) {
  const today = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date())
  const start = new Date(`${today}T00:00:00Z`)
  start.setUTCDate(start.getUTCDate() - days + 1)
  return { from: start.toISOString().slice(0, 10), to: today }
}
export default function AnalyticsDashboard() {
  const { user } = useAuth()
  return <DashboardContent key={`${user?.id}-${user?.role}-${user?.tenantId}`} />
}
function DashboardContent() {
  const { user } = useAuth()
  const [language] = useManagementLanguage()
  const vi = language === 'vi'
  const t = (a: string, b: string) => vi ? a : b
  const superAdmin = user?.role === 'PLATFORM_SUPER_ADMIN'
  const inventoryStaff = user?.role === 'INVENTORY_STAFF'
  const technician = user?.role === 'TECHNICIAN'
  const [tenants, setTenants] = useState<Tenant[]>([])
  const [options, setOptions] = useState<Option[]>([])
  const [metaError, setMetaError] = useState('')
  const [draft, setDraft] = useState(() => ({ tenant:'', location:'', machine:'', ...(technician || inventoryStaff ? {from:'',to:''} : dateRange(7)) }))
  const [filters, setFilters] = useState<DashboardFilters>(() => technician || inventoryStaff ? {} : dateRange(7))
  const [reload, setReload] = useState(0)
  const [validation, setValidation] = useState('')
  const [result, setResult] = useState<Result | null>(null)
  const requestKey = JSON.stringify([filters, reload])
  useEffect(() => {
    let active = true
    const c = new AbortController()
    const load = async () => {
      try {
        const [brands, machines] = await Promise.all([
          superAdmin ? tenantService.getAll() : Promise.resolve([] as Tenant[]),
          inventoryStaff ? alertService.machineOptions(undefined, c.signal) : machineService.getAll().then(items => items.map(m => ({machineId:m.id,machineCode:m.machineCode,locationId:m.locationId,locationName:m.location?.name??null,tenantId:m.tenantId}))),
        ])
        if (active) { setTenants(brands); setOptions(machines); setMetaError('') }
      } catch (e) { if (active) setMetaError(getApiErrorMessage(e)) }
    }
    void load()
    return () => { active = false; c.abort() }
  }, [superAdmin, inventoryStaff, reload])
  useEffect(() => {
    let active = true
    const c = new AbortController()
    dashboardService.getOverview(filters, c.signal).then(data => {
      if (active) setResult({key:requestKey,data,error:''})
    }).catch(e => { if (active) setResult({key:requestKey,data:null,error:getApiErrorMessage(e)}) })
    return () => { active = false; c.abort() }
  }, [filters, requestKey])
  const current = result?.key === requestKey ? result : null
  const data = current?.data
  const scoped = options.filter(m => !draft.tenant || m.tenantId === Number(draft.tenant))
  const locations = [...new Map(scoped.filter(m => m.locationId !== null).map(m => [String(m.locationId),m.locationName ?? `#${m.locationId}`])).entries()]
  const machines = scoped.filter(m => !draft.location || m.locationId === Number(draft.location))
  const apply = () => {
    if (Boolean(draft.from) !== Boolean(draft.to) || (draft.from && (draft.from > draft.to || (Date.parse(draft.to)-Date.parse(draft.from))/86400000 >= 366))) { setValidation(t('Chọn đủ hai ngày, đúng thứ tự và tối đa 366 ngày.','Select both dates in order, at most 366 days.')); return }
    setValidation('')
    setFilters({tenantId:superAdmin && draft.tenant ? Number(draft.tenant):undefined,locationId:draft.location?Number(draft.location):undefined,machineId:draft.machine?Number(draft.machine):undefined,from:draft.from||undefined,to:draft.to||undefined})
    setReload(v=>v+1)
  }
  const preset = (days: number) => {
    const range = dateRange(days)
    setDraft(v => ({ ...v, ...range }))
    setFilters({ tenantId: superAdmin && draft.tenant ? Number(draft.tenant) : undefined, locationId: draft.location ? Number(draft.location) : undefined, machineId: draft.machine ? Number(draft.machine) : undefined, ...range })
    setValidation('')
  }
  const select = (name:string,value:string,items:[string,string][],change:(v:string)=>void) => <label className="space-y-1 text-sm text-slate-600"><span>{name}</span><select className={control} value={value} onChange={e=>change(e.target.value)}><option value="">{t('Tất cả','All')}</option>{items.map(([id,name])=><option key={id} value={id}>{name}</option>)}</select></label>
  return <div className="space-y-4">
    <header className="flex flex-wrap items-center justify-between gap-3"><div><h1 className="text-2xl font-bold text-slate-900">{superAdmin?t('Tổng quan hệ thống','System overview'):technician?t('Tổng quan bảo trì','Maintenance overview'):inventoryStaff?t('Tổng quan tồn kho','Inventory overview'):user?.role==='OPERATIONS_MANAGER'?t('Tổng quan vận hành','Operations overview'):t('Tổng quan thương hiệu','Brand overview')}</h1><p className="text-sm text-slate-500">{t('Số liệu hoạt động thực tế từ hệ thống ScentStation','Live operational data from ScentStation')}</p></div><button className="flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-3 text-sm font-medium text-white" onClick={()=>setReload(v=>v+1)}><RefreshCw size={16}/>{t('Làm mới','Refresh')}</button></header>
    <section className={panel}><div className="mb-3 flex flex-wrap items-center justify-between gap-2"><h2 className="text-sm font-semibold">{t('Bộ lọc thống kê','Analytics filters')}</h2>{!technician&&!inventoryStaff&&<div className="flex flex-wrap gap-1 rounded-lg bg-slate-100 p-1">{[1,7,30].map(days=>{const range=dateRange(days);const selected=draft.from===range.from&&draft.to===range.to;return <button key={days} type="button" aria-pressed={selected} className={`rounded-md px-3 py-1.5 text-xs font-medium ${selected?'bg-white text-indigo-700 shadow-sm':'text-slate-600 hover:bg-white/70'}`} onClick={()=>preset(days)}>{days===1?t('Hôm nay','Today'):`${days} ${t('ngày','days')}`}</button>})}</div>}</div><div className={`grid gap-3 md:grid-cols-2 ${technician || inventoryStaff ? 'xl:grid-cols-2' : superAdmin ? 'xl:grid-cols-5' : 'xl:grid-cols-4'}`}>
      {superAdmin&&select(t('Thương hiệu','Brand'),draft.tenant,tenants.map(x=>[String(x.id),`${x.name} — ${x.code}`]),tenant=>setDraft(v=>({...v,tenant,location:'',machine:''})))}
      {select(t('Địa điểm','Location'),draft.location,locations,location=>setDraft(v=>({...v,location,machine:''})))}
      {select(t('Máy nước hoa','Machine'),draft.machine,machines.map(x=>[String(x.machineId),`${x.machineCode}${x.locationName?' — '+x.locationName:''}`]),machine=>setDraft(v=>({...v,machine})))}
      {!technician&&!inventoryStaff&&<><label className="space-y-1 text-sm text-slate-600">{t('Từ ngày','From')}<input type="date" className={control} value={draft.from} onChange={e=>setDraft(v=>({...v,from:e.target.value}))}/></label><label className="space-y-1 text-sm text-slate-600">{t('Đến ngày','To')}<input type="date" className={control} value={draft.to} onChange={e=>setDraft(v=>({...v,to:e.target.value}))}/></label></>}
    </div><div className="mt-3 flex flex-wrap gap-2"><button className="rounded-xl bg-indigo-600 px-4 py-2 text-sm text-white" onClick={apply}>{t('Áp dụng','Apply')}</button><button className="rounded-xl border border-slate-200 px-4 py-2 text-sm" onClick={()=>{const range=technician||inventoryStaff?{from:'',to:''}:dateRange(7);setDraft({tenant:'',location:'',machine:'',...range});setFilters(technician||inventoryStaff?{}:range);setValidation('')}}>{t('Xóa bộ lọc','Reset')}</button></div>{validation&&<p role="alert" className="mt-2 text-sm text-red-700">{validation}</p>}{metaError&&<p role="alert" className="mt-2 text-sm text-red-700">{t('Không tải được bộ lọc: ','Could not load filter options: ')}{metaError}</p>}</section>
    {!current&&<p role="status" className={panel}>{t('Đang tải số liệu...','Loading analytics...')}</p>}
    {current?.error&&<p role="alert" className={`${panel} text-red-700`}>{current.error}</p>}
    {data&&<><p className="text-sm text-slate-500">{!technician&&!inventoryStaff&&`${t('Khoảng thời gian đơn hàng và lệnh xịt','Order and dispense period')}: ${data.from} — ${data.to}. `}{technician || inventoryStaff ? t('Số liệu phản ánh trạng thái hiện tại.','Figures reflect the current state.') : t('Các nhóm còn lại là trạng thái hiện tại.','Other groups reflect current state.')} ({data.timezone})</p>
    <DashboardVisuals data={data} role={user?.role} vi={vi}/></>}
  </div>
}
