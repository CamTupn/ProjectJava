import { useEffect, useState } from 'react'
import { RefreshCw, Eye } from 'lucide-react'
import { useAuth } from '../../../auth/useAuth'
import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import ScopeFilters from '../../../components/filters/ScopeFilters'
import { emptyScope, matchesScope } from '../../../components/filters/scopeTypes'
import { monitoringService } from '../../../services/monitoringService'
import { machineService } from '../../../services/machineService'
import { getApiErrorMessage } from '../../../services/apiClient'
import type { Machine } from '../../../types/machineApi'
import type { MonitoringOverview } from '../../../types/monitoringApiTypes'
import { formatOrderDate } from '../orders/orderUtils'
import { BrandSelect, Status } from './MonitoringControls'
import { button, control, panel, primary, useMetadata } from './monitoringUtils'
import MachineMonitoringDetail from './MachineMonitoringDetail'
export default function MonitoringPage(){const {user}=useAuth();return <MonitoringContent key={`${user?.id}-${user?.role}-${user?.tenantId}`}/>}
function MonitoringContent(){
 const [language]=useManagementLanguage(), vi=language==='vi'
 const meta=useMetadata()
 const [scope,setScope]=useState(emptyScope),[search,setSearch]=useState(''),[connection,setConnection]=useState(''),[selected,setSelected]=useState<number|null>(null)
 const [reload,setReload]=useState(0),[auto,setAuto]=useState(true)
 const tenantId=meta.superAdmin&&scope.tenant?Number(scope.tenant):undefined
 const ready=!meta.superAdmin||tenantId!==undefined
 const [snapshot,setSnapshot]=useState<{key:string;machines:Machine[];overview:MonitoringOverview|null;error:string;at:number}|null>(null)
 const scopeKey=meta.superAdmin?scope.tenant:'own'
 useEffect(()=>{if(!ready)return;let active=true,busy=false;const c=new AbortController(); const load=async()=>{if(busy)return;busy=true;try{const [machines,overview]=await Promise.all([machineService.getAll(),monitoringService.overview(tenantId,c.signal)]);if(active)setSnapshot({key:scopeKey,machines:machines.filter(m=>tenantId===undefined||m.tenantId===tenantId),overview,error:'',at:Date.now()})}catch(e){if(active)setSnapshot(old=>({key:scopeKey,machines:old?.key===scopeKey?old.machines:[],overview:old?.key===scopeKey?old.overview:null,error:getApiErrorMessage(e),at:old?.key===scopeKey?old.at:0}))}finally{busy=false}};void load();const timer=auto?window.setInterval(()=>void load(),15000):undefined;return()=>{active=false;c.abort();window.clearInterval(timer)}},[ready,tenantId,scopeKey,reload,auto])
 const current=ready&&snapshot?.key===scopeKey?snapshot:null
 const machines=current?.machines??[]
 const rows=machines.map(m=>({tenantId:m.tenantId,tenantName:meta.tenants.find(t=>t.id===m.tenantId)?.name??null,tenantCode:meta.tenants.find(t=>t.id===m.tenantId)?.code??null,locationId:m.locationId,locationName:m.location?.name??null,machineId:m.id,machineCode:m.machineCode}))
 const filtered=machines.filter((m,i)=>matchesScope(rows[i],scope)&&(!connection||m.connectionStatus===connection)&&`${m.machineCode} ${m.location?.name??''} ${m.deviceIdentity}`.toLowerCase().includes(search.toLowerCase()))
 const ov=current?.overview
 return <div className="space-y-6"><header className="flex flex-wrap items-center justify-between gap-3"><div><h1 className="text-2xl font-bold text-slate-900">{vi?'Theo dõi thiết bị':'Machine monitoring'}</h1><p className="text-sm text-slate-500">{vi?'Giám sát kết nối và hoạt động IoT':'Monitor IoT connectivity and activity'}</p></div><div className="flex flex-wrap items-center gap-3"><label className="text-sm"><input type="checkbox" checked={auto} onChange={e=>setAuto(e.target.checked)}/> {vi?'Tự cập nhật 15 giây':'Auto refresh 15s'}</label><button className={`${primary} flex items-center gap-2`} onClick={()=>setReload(v=>v+1)}><RefreshCw size={16}/>{vi?'Làm mới':'Refresh'}</button></div></header>
 {meta.error&&<p role="alert" className="text-red-700">{meta.error}</p>}{current?.error&&<p role="alert" className="text-red-700">{current.error} — {vi?'Dữ liệu có thể đã cũ.':'Data may be stale.'}</p>}
 {meta.superAdmin&&<section className={panel}><BrandSelect tenants={meta.tenants} value={scope.tenant} vi={vi} onChange={tenant=>{setScope({...emptyScope,tenant});setSelected(null)}}/></section>}
 {!ready?<p className={panel}>{vi?'Chọn thương hiệu để tải dữ liệu.':'Select a brand to load data.'}</p>:<><div className="space-y-1"><h2 className="text-lg font-semibold text-slate-900">{vi?'Tổng quan thương hiệu':'Brand overview'}</h2><p className="text-xs text-slate-500">{vi?'Tổng quan toàn thương hiệu, không áp dụng bộ lọc địa điểm/máy.':'Brand-wide overview, not filtered by location/machine.'} {current?.at?new Date(current.at).toLocaleTimeString(language):''}</p></div><div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">{[[vi?'Tổng thiết bị':'Total devices',ov?.totalMachines],[vi?'Trực tuyến':'Online',ov?.onlineMachines],[vi?'Mất kết nối':'Offline',ov?.offlineMachines],[vi?'Cảnh báo hoạt động':'Active alerts',ov?.activeAlerts]].map(([name,value])=><div className={panel} key={name}><p className="text-sm text-slate-500">{name}</p><p className="mt-2 text-2xl font-bold">{value??'—'}</p></div>)}</div>
 <section className={panel}><h2 className="mb-4 text-lg font-semibold text-slate-900">{vi?'Danh sách thiết bị':'Device list'}</h2><div className="mb-4"><ScopeFilters rows={rows} value={scope} onChange={v=>{setScope(v);setSelected(null)}} language={language} showTenant={false}/></div><div className="mb-4 grid gap-3 md:grid-cols-2"><input className={control} placeholder={vi?'Tìm máy, địa điểm...':'Search machines, locations...'} value={search} onChange={e=>setSearch(e.target.value)}/><select className={control} value={connection} onChange={e=>setConnection(e.target.value)}><option value="">{vi?'Tất cả kết nối':'All connections'}</option><option value="ONLINE">{vi?'Trực tuyến':'Online'}</option><option value="OFFLINE">{vi?'Mất kết nối':'Offline'}</option></select></div><div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-slate-50"><tr>{(vi?['Máy / Địa điểm','Kết nối','Vận hành','Heartbeat gần nhất','Thao tác']:['Machine / Location','Connection','Operation','Last heartbeat','Action']).map(x=><th key={x} className="p-3">{x}</th>)}</tr></thead><tbody>{filtered.map(m=><tr key={m.id} className="border-b border-gray-100"><td className="p-3"><strong>{m.machineCode}</strong><p className="text-slate-500">{m.location?.name??'—'}</p></td><td className="p-3"><Status value={m.connectionStatus} vi={vi}/></td><td className="p-3"><Status value={m.operationalStatus} vi={vi}/></td><td className="p-3">{formatOrderDate(m.lastPingAt,language)}</td><td className="p-3"><button className={`${button} border-transparent bg-indigo-50 text-indigo-600 hover:bg-indigo-100`} onClick={()=>setSelected(m.id)} aria-label={vi?'Xem chi tiết':'View details'}><Eye size={17}/></button></td></tr>)}</tbody></table></div>{!current?<p className="p-4">{vi?'Đang tải...':'Loading...'}</p>:!filtered.length&&<p className="p-4">{vi?'Không có máy phù hợp':'No matching machines'}</p>}</section></>}
 {selected!==null&&ready&&<MachineMonitoringDetail key={`${scopeKey}-${selected}`} id={selected} tenantId={tenantId} vi={vi} onClose={()=>setSelected(null)}/>}</div>
}
