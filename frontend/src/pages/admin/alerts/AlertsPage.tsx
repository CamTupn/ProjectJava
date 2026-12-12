import { useEffect, useState } from 'react'
import { Eye, RefreshCw } from 'lucide-react'
import { useAuth } from '../../../auth/useAuth'
import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import ScopeFilters from '../../../components/filters/ScopeFilters'
import { emptyScope } from '../../../components/filters/scopeTypes'
import { alertService } from '../../../services/alertService'
import { getApiErrorMessage } from '../../../services/apiClient'
import type { ApiPage } from '../../../types/monitoringApiTypes'
import type { AlertRecord, AlertStatus } from '../../../types/alertApiTypes'
import { formatOrderDate } from '../orders/orderUtils'
import { BrandSelect, Pager, Status } from '../monitoring/MonitoringControls'
import { button, control, label, panel, primary, useMetadata } from '../monitoring/monitoringUtils'
import { alertStatuses, alertTypes, alertSeverities } from './alertUtils'
import AlertDetail from './AlertDetail'
export default function AlertsPage(){const {user}=useAuth();return <AlertList key={`${user?.id}-${user?.role}-${user?.tenantId}`}/>}
function AlertList(){
 const {user}=useAuth(),[language]=useManagementLanguage(),vi=language==='vi',meta=useMetadata(false)
 const roles=user?.roles??(user?.role?[user.role]:[])
 const inventoryOnly=roles.includes('INVENTORY_STAFF')&&!roles.includes('OPERATIONS_MANAGER')&&!roles.includes('BRAND_ADMIN')
 const stockTypes=['EMPTY_SLOT','LOW_STOCK','INVENTORY_MISMATCH']
 const [type,setType]=useState(inventoryOnly?'EMPTY_SLOT':''),[severity,setSeverity]=useState(''),[search,setSearch]=useState(''),[searchDraft,setSearchDraft]=useState('')
 const [scope,setScope]=useState(emptyScope),[status,setStatus]=useState<AlertStatus|''>(''),[page,setPage]=useState(0),[reload,setReload]=useState(0),[selected,setSelected]=useState<AlertRecord|null>(null)
 const tenantId=meta.superAdmin&&scope.tenant?Number(scope.tenant):undefined
 const ready=(!meta.superAdmin||tenantId!==undefined)
 const locationId=scope.location.startsWith('id:')?Number(scope.location.slice(3)):undefined
 const requestKey=JSON.stringify([tenantId,scope.machine,locationId,status,type,severity,search,page,reload])
 const [options,setOptions]=useState<{key:string;rows:Awaited<ReturnType<typeof alertService.machineOptions>>;error:string}|null>(null)
 const optionsKey=JSON.stringify([tenantId??'own',reload])
 useEffect(()=>{if(!ready)return;const c=new AbortController();alertService.machineOptions(tenantId,c.signal).then(rows=>{if(!c.signal.aborted)setOptions({key:optionsKey,rows,error:''})}).catch(e=>{if(!c.signal.aborted)setOptions({key:optionsKey,rows:[],error:getApiErrorMessage(e)})});return()=>c.abort()},[ready,tenantId,optionsKey])
 const [summary,setSummary]=useState<{key:string;counts:number[];error:string}|null>(null)
 const summaryKey=JSON.stringify([tenantId,scope.machine,locationId,type,severity,search,reload])
 useEffect(()=>{if(!ready)return;const c=new AbortController();Promise.all(alertStatuses.map(s=>alertService.list({tenantId,machineId:scope.machine?Number(scope.machine):undefined,locationId,type:type||undefined,severity:severity||undefined,search:search||undefined,status:s,page:0,size:1},c.signal))).then(p=>{if(!c.signal.aborted)setSummary({key:summaryKey,counts:p.map(x=>x.totalElements),error:''})}).catch(e=>{if(!c.signal.aborted)setSummary({key:summaryKey,counts:[],error:getApiErrorMessage(e)})});return()=>c.abort()},[ready,tenantId,scope.machine,locationId,type,severity,search,summaryKey])
 const [result,setResult]=useState<{key:string;data:ApiPage<AlertRecord>|null;error:string}|null>(null)
 useEffect(()=>{if(!ready)return;const c=new AbortController();alertService.list({tenantId,machineId:scope.machine?Number(scope.machine):undefined,locationId,type:type||undefined,severity:severity||undefined,search:search||undefined,status:status||undefined,page,size:20},c.signal).then(data=>{if(!c.signal.aborted)setResult({key:requestKey,data,error:''})}).catch(e=>{if(!c.signal.aborted)setResult({key:requestKey,data:null,error:getApiErrorMessage(e)})});return()=>c.abort()},[ready,tenantId,scope.machine,locationId,type,severity,search,status,page,requestKey])
 const current=ready&&result?.key===requestKey?result:null, data=current?.data??null
 const rows=(options?.key===optionsKey?options.rows:[]).map(r=>({...r,tenantId:tenantId??user?.tenantId??0,tenantName:null,tenantCode:null}))
 function changeScope(v:typeof scope){setScope(v);setPage(0);setSelected(null)}
 return <div className="space-y-6"><header className="flex flex-wrap items-center justify-between gap-3"><div><h1 className="text-2xl font-bold">{vi?'Quản lý cảnh báo':'Alert management'}</h1><p className="text-sm text-slate-500">{vi?'Theo dõi và xử lý sự cố thiết bị':'Monitor and handle device incidents'}</p></div><button className={`${primary} flex items-center gap-2`} onClick={()=>setReload(v=>v+1)}><RefreshCw size={16}/>{vi?'Làm mới':'Refresh'}</button></header>
 {meta.error&&<p role="alert" className="text-red-700">{meta.error}</p>}<section className={`${panel} space-y-3`}>{meta.superAdmin&&<BrandSelect tenants={meta.tenants} value={scope.tenant} vi={vi} onChange={tenant=>changeScope({...emptyScope,tenant})}/>} {ready&&<ScopeFilters rows={rows} value={scope} onChange={changeScope} language={language} showTenant={false}/>}
 {ready&&options?.key===optionsKey&&options.error&&<p role="alert" className="text-red-700">{options.error}</p>}
 <div className="grid gap-3 md:grid-cols-3"><select aria-label={vi?'Loại cảnh báo':'Alert type'} className={control} value={type} onChange={e=>{setType(e.target.value);setPage(0)}}>{!inventoryOnly&&<option value="">{vi?'Tất cả loại cảnh báo':'All alert types'}</option>}{(inventoryOnly?stockTypes:alertTypes).map(x=><option key={x} value={x}>{label(x,vi)}</option>)}</select><select aria-label={vi?'Mức độ':'Severity'} className={control} value={severity} onChange={e=>{setSeverity(e.target.value);setPage(0)}}><option value="">{vi?'Tất cả mức độ':'All severities'}</option>{alertSeverities.map(x=><option key={x} value={x}>{label(x,vi)}</option>)}</select><input className={control} aria-label={vi?'Tìm kiếm':'Search'} placeholder={vi?'Mã cảnh báo, máy, địa điểm...':'Alert ID, machine, location...'} value={searchDraft} onChange={e=>setSearchDraft(e.target.value)} onKeyDown={e=>{if(e.key==='Enter'){setSearch(searchDraft.trim());setPage(0)}}}/><button className={button} onClick={()=>{setSearch(searchDraft.trim());setPage(0)}}>{vi?'Tìm kiếm':'Search'}</button></div>
 <select className={control} value={status} onChange={e=>{setStatus(e.target.value as AlertStatus|'');setPage(0)}}><option value="">{vi?'Tất cả trạng thái':'All statuses'}</option>{alertStatuses.map(s=><option key={s} value={s}>{label(s,vi)}</option>)}</select><button className={button} onClick={()=>{changeScope({...emptyScope,tenant:scope.tenant});setStatus('');setType(inventoryOnly?'EMPTY_SLOT':'');setSeverity('');setSearch('');setSearchDraft('')}}>{vi?'Xóa bộ lọc':'Clear filters'}</button></section>
 {ready&&<section><p className="mb-2 text-sm text-slate-500">{vi?'Thống kê theo bộ lọc, không áp dụng trạng thái':'Counts respect filters except status'}</p>{summary?.key===summaryKey&&summary.error&&<p role="alert">{summary.error}</p>}<div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">{alertStatuses.map((s,i)=><div key={s} className={panel}><p className="text-sm text-slate-500">{label(s,vi)}</p><p className="mt-2 text-2xl font-bold">{summary?.key===summaryKey?summary.counts[i]??'—':'—'}</p></div>)}</div></section>}
 {!ready?<p className={panel}>{meta.superAdmin&&!tenantId?(vi?'Chọn thương hiệu để tải cảnh báo.':'Select a brand to load alerts.'):(vi?'Chưa có phạm vi dữ liệu.':'No data scope.')}</p>:<section className={panel}>{current?.error&&<p role="alert" className="text-red-700">{current.error}</p>}<div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-slate-50"><tr>{(vi?['Cảnh báo','Máy / Địa điểm','Mức độ','Trạng thái','Phát hiện','Thao tác']:['Alert','Machine / Location','Severity','Status','Triggered','Action']).map(x=><th key={x} className="p-3">{x}</th>)}</tr></thead><tbody>{data?.content.map(a=><tr key={a.id} className="border-b border-gray-100"><td className="p-3"><strong>#{a.id} · {label(a.type,vi)}</strong><p className="max-w-xs break-words text-slate-500">{a.type}</p></td><td className="p-3"><strong>{a.machineCode}</strong><p className="text-slate-500">{rows.find(r=>r.machineId===a.machineId)?.locationName??''}</p></td><td className="p-3"><Status value={a.severity} vi={vi}/></td><td className="p-3"><Status value={a.status} vi={vi}/></td><td className="p-3">{formatOrderDate(a.triggeredAt,language)}</td><td className="p-3"><button className={`${button} border-transparent bg-indigo-50 text-indigo-600 hover:bg-indigo-100`} onClick={()=>setSelected(a)} aria-label={vi?'Xem chi tiết':'View details'}><Eye size={17}/></button></td></tr>)}</tbody></table></div>{!current?<p className="p-4">{vi?'Đang tải...':'Loading...'}</p>:data?.content.length===0&&<p className="p-4">{vi?'Không có cảnh báo':'No alerts'}</p>}<Pager data={data} page={page} onChange={setPage} vi={vi}/></section>}
 {selected&&<AlertDetail key={selected.id} alert={selected} vi={vi} roles={roles} onClose={()=>setSelected(null)} onChanged={a=>{setSelected(a);setReload(v=>v+1)}}/>}</div>
}
