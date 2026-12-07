import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import { useEffect, useState } from 'react'
import { Plus, Search, Eye, Pencil, Ban, MapPin, RefreshCw, CheckCircle2 } from 'lucide-react'
import { useAuth } from '../../../auth/useAuth'
import { locationService } from '../../../services/locationService'
import { tenantService } from '../../../services/tenantService'
import { getApiErrorMessage } from '../../../services/apiClient'
import { type Location, type CreateLocationRequest } from '../../../types/location'
import type { Tenant } from '../../../types/tenant'
import LocationForm from './LocationForm'
import LocationDetail from './LocationDetail'
export default function LocationsPage() {
  const [language] = useManagementLanguage()
  const vi = language === 'vi'

  const { user } = useAuth()
  const isSuperAdmin = user?.role === 'PLATFORM_SUPER_ADMIN'
  const canManage = isSuperAdmin || user?.role === 'BRAND_ADMIN'
  const [locations,setLocations] = useState<Location[]>([])
  const [tenants,setTenants] = useState<Tenant[]>([])
  const [keyword,setKeyword] = useState('')
  const [status,setStatus] = useState('ALL')
  const [tenantFilter,setTenantFilter] = useState('ALL')
  const [loading,setLoading] = useState(true)
  const [busy,setBusy] = useState(false)
  const [error,setError] = useState('')
  const [success,setSuccess] = useState('')
  const [reload,setReload] = useState(0)
  const [showForm,setShowForm] = useState(false)
  const [editing,setEditing] = useState<Location|null>(null)
  const [detail,setDetail] = useState<Location|null>(null)
  const requestKey = JSON.stringify([isSuperAdmin, user?.id, user?.tenantId, reload])
  const [previousRequestKey, setPreviousRequestKey] = useState(requestKey)
  if (previousRequestKey !== requestKey) {
    setPreviousRequestKey(requestKey)
    setLoading(true); setError(''); setLocations([]); setTenants([])
    setDetail(null); setEditing(null); setShowForm(false)
  }
  useEffect(()=>{
    let cancelled=false
    Promise.all([locationService.getAll(), isSuperAdmin ? tenantService.getAll() : Promise.resolve([] as Tenant[])])
      .then(([items,brands])=>{if(!cancelled){setLocations(items);setTenants(brands)}})
      .catch(err=>{if(!cancelled)setError(getApiErrorMessage(err))})
      .finally(()=>{if(!cancelled)setLoading(false)})
    return ()=>{cancelled=true}
  },[isSuperAdmin,user?.id,user?.tenantId,reload])
  const tenantName=(id:number)=> (tenants.find(t=>t.id===id) ? `${tenants.find(t=>t.id===id)?.name} (${tenants.find(t=>t.id===id)?.code})` : null) || (user?.tenantId===id ? user.tenantName || user.tenantCode : null) || `Tenant #${id}`
  const scoped = locations.filter(l => tenantFilter === "ALL" || String(l.tenantId) === tenantFilter)
  const filtered=scoped.filter(l=>(status==='ALL'||l.status===status)&&(tenantFilter==='ALL'||String(l.tenantId)===tenantFilter)&&[l.name,l.address,l.description||'',tenantName(l.tenantId)].some(v=>v.toLowerCase().includes(keyword.trim().toLowerCase())))
  async function open(item:Location, edit:boolean){
    if(edit&&!canManage)return
    setBusy(true);setError('');setSuccess('')
    try{const result=await locationService.getById(item.id);if(edit){setEditing(result);setShowForm(true)}else setDetail(result)}catch(err){setError(getApiErrorMessage(err))}finally{setBusy(false)}
  }
  async function save(data:CreateLocationRequest){
    if(!canManage)throw new Error((vi ? "Bạn không có quyền thực hiện thao tác này." : "You are not authorized to perform this action."))
    const result=editing?await locationService.update(editing.id,{name:data.name,address:data.address,description:data.description}):await locationService.create(data)
    setLocations(old=>editing?old.map(l=>l.id===result.id?result:l):[result,...old]);setSuccess(editing?(vi ? "Cập nhật thành công" : "Updated successfully"):(vi ? "Tạo địa điểm thành công" : "Location created successfully"))
  }
  async function deactivate(item:Location){
    if(!canManage||item.status==='INACTIVE'||!window.confirm((vi ? `Ngừng hoạt động địa điểm ${item.name}? Backend hiện chưa hỗ trợ kích hoạt lại.` : `Deactivate location ${item.name}? Reactivation is not supported by the backend.`)))return
    setBusy(true);setError('');setSuccess('')
    try{await locationService.deactivate(item.id);setLocations(old=>old.map(l=>l.id===item.id?{...l,status:'INACTIVE'}:l));setSuccess((vi ? "Đã ngừng hoạt động" : "Deactivated"));setReload(v=>v+1)}catch(err){setError(getApiErrorMessage(err))}finally{setBusy(false)}
  }
  const stats=[{label:(vi ? "Tổng địa điểm" : "Total locations"),value:scoped.length,icon:MapPin},{label:(vi ? "Đang hoạt động" : "Active"),value:scoped.filter(l=>l.status==='ACTIVE').length,icon:CheckCircle2},{label:(vi ? "Ngừng hoạt động" : "Inactive"),value:scoped.filter(l=>l.status==='INACTIVE').length,icon:Ban}]
  const control='rounded-xl border border-[#e8e5f5] bg-white px-3 py-3 text-sm outline-none'
  return <div className="space-y-6 text-[#302720]">
    <div className="flex flex-wrap items-center justify-between gap-4"><div><h1 className="text-2xl font-bold">{vi ? "Quản lý địa điểm" : "Location management"}</h1><p className="mt-1 text-sm text-[#95877c]">{vi ? "Quản lý các điểm phục vụ" : "Manage service locations"}</p><p className="mt-2 text-sm text-slate-500">{isSuperAdmin?(vi ? "Quản lý địa điểm toàn hệ thống" : "Manage locations across the platform"):user?.tenantName||user?.tenantCode||(vi ? "Địa điểm thuộc thương hiệu của bạn" : "Locations belonging to your brand")}</p></div><div className="flex gap-3"><button disabled={loading||busy} onClick={()=>{setSuccess('');setReload(v=>v+1)}} className={control+' flex items-center gap-2 disabled:opacity-50'}><RefreshCw size={17}/>{vi ? "Làm mới" : "Refresh"}</button>{canManage&&<button disabled={loading||busy} onClick={()=>{setEditing(null);setError('');setSuccess('');setShowForm(true)}} className="flex items-center gap-2 rounded-xl bg-[#5865f2] px-4 py-3 text-sm font-semibold text-white disabled:opacity-50"><Plus size={18}/>{vi ? "Thêm địa điểm" : "Add location"}</button>}</div></div>
    {error&&<p role="alert" className="rounded-xl border border-red-100 bg-red-50 p-4 text-sm text-red-700">{error}</p>}
    {success&&<p role="status" className="rounded-xl bg-green-50 p-4 text-sm text-green-700">{success}</p>}
    <div className="grid gap-4 sm:grid-cols-3">{stats.map(s=><div key={s.label} className="rounded-2xl border border-[#e8e5f5] bg-white p-5 shadow-sm"><s.icon className="mb-3 text-indigo-600"/><p className="text-sm text-slate-500">{s.label}</p><p className="mt-2 text-3xl font-bold">{loading?'—':s.value}</p></div>)}</div>
    <section className="overflow-hidden rounded-2xl border border-[#e8e5f5] bg-white shadow-sm"><div className="space-y-4 border-b border-slate-100 p-5"><h2 className="font-bold">{vi ? "Danh sách địa điểm" : "Locations"}</h2><p className="text-xs text-slate-500">{vi ? "Hiển thị" : "Showing"}{" "}{filtered.length} / {scoped.length}</p><div className="flex flex-wrap gap-3"><label className={control+' flex items-center gap-2'}><Search size={17}/><input aria-label="Search locations" value={keyword} onChange={e=>setKeyword(e.target.value)} placeholder={(vi ? "Tìm kiếm" : "Search")} className="outline-none"/></label>{isSuperAdmin&&<select aria-label="Tenant filter" value={tenantFilter} onChange={e=>setTenantFilter(e.target.value)} className={control}><option value="ALL">{vi ? "Tất cả thương hiệu" : "All brands"}</option>{tenants.map(t=><option key={t.id} value={t.id}>{t.name} ({t.code})</option>)}</select>}<select aria-label="Status filter" value={status} onChange={e=>setStatus(e.target.value)} className={control}><option value="ALL">{vi ? "Tất cả trạng thái" : "All statuses"}</option><option value="ACTIVE">{vi ? "Đang hoạt động" : "Active"}</option><option value="INACTIVE">{vi ? "Ngừng hoạt động" : "Inactive"}</option></select></div></div>
    {loading?<p className="p-12 text-center text-slate-500">{vi ? "Đang tải dữ liệu" : "Loading..."}</p>:<div className="overflow-x-auto"><table className="w-full min-w-[850px] text-left text-sm"><thead className="bg-[#f8f7ff] text-xs text-slate-600"><tr>{[(vi ? "Địa điểm" : "Location"),(vi ? "Thương hiệu" : "Brand"),(vi ? "Địa chỉ" : "Address"),(vi ? "Trạng thái" : "Status"),(vi ? "Thao tác" : "Actions")].map(t=><th key={t} className="p-4">{t}</th>)}</tr></thead><tbody className="divide-y divide-slate-100">{filtered.map(l=><tr key={l.id} className="hover:bg-indigo-50/30"><td className="p-4 font-semibold">{l.name}</td><td className="p-4">{tenantName(l.tenantId)}</td><td className="p-4">{l.address}</td><td className="p-4"><span className={'whitespace-nowrap rounded-full px-3 py-1 text-xs '+(l.status==='ACTIVE'?'bg-green-50 text-green-700':'bg-slate-100 text-slate-600')}>{(l.status === 'ACTIVE' ? (vi ? "Đang hoạt động" : "Active") : (vi ? "Ngừng hoạt động" : "Inactive"))}</span></td><td className="p-4"><div className="flex gap-2"><button title={(vi ? "Xem chi tiết" : "View details")} aria-label="View location" disabled={busy} onClick={()=>void open(l,false)} className="rounded-lg bg-blue-50 p-2 text-blue-600 disabled:opacity-50"><Eye size={17}/></button>{canManage&&<><button title={(vi ? "Chỉnh sửa" : "Edit")} aria-label="Edit location" disabled={busy} onClick={()=>void open(l,true)} className="rounded-lg bg-indigo-50 p-2 text-indigo-600 disabled:opacity-50"><Pencil size={17}/></button>{l.status==='ACTIVE'&&<button title={(vi ? "Ngừng hoạt động" : "Deactivate")} aria-label="Deactivate location" disabled={busy} onClick={()=>void deactivate(l)} className="rounded-lg bg-red-50 p-2 text-red-600 disabled:opacity-50"><Ban size={17}/></button>}</>}</div></td></tr>)}{filtered.length===0&&<tr><td colSpan={5} className="p-12 text-center text-slate-500">{error?(vi ? "Không thể tải dữ liệu" : "Unable to load data"):(vi ? "Không tìm thấy địa điểm" : "No locations found")}</td></tr>}</tbody></table></div>}</section>
    {showForm&&<LocationForm initialData={editing} tenants={tenants} isSuperAdmin={isSuperAdmin} tenantName={editing?tenantName(editing.tenantId):user?.tenantName||user?.tenantCode||(vi ? "Thương hiệu" : "Brand")} onSubmit={save} onClose={()=>{setShowForm(false);setEditing(null)}}/>}
    {detail&&<LocationDetail location={detail} tenantName={tenantName(detail.tenantId)} onClose={()=>setDetail(null)}/>}
  </div>
}
