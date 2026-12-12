import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import type { ScopeRow } from '../../../components/filters/scopeTypes'
import type { MaintenancePriority, MaintenanceTicket, MaintenanceUserSummary } from '../../../types/maintenanceApiTypes'
import type { AlertRecord } from '../../../types/alertApiTypes'
import type { ApiPage } from '../../../types/monitoringApiTypes'
import { maintenanceService } from '../../../services/maintenanceService'
import { alertService } from '../../../services/alertService'
import { getApiErrorMessage } from '../../../services/apiClient'
import { Dialog } from '../monitoring/MonitoringControls'
import { button, control, panel, primary, label } from '../monitoring/monitoringUtils'

export function CreateTicket({ vi, machines, onClose, onCreated }: { vi: boolean; machines: ScopeRow[]; onClose: () => void; onCreated: (id: number) => void }) {
  const [machine, setMachine] = useState('')
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [priority, setPriority] = useState<MaintenancePriority>('MEDIUM')
  const [alert, setAlert] = useState<AlertRecord | null>(null)
  const [page, setPage] = useState(0)
  const [result, setResult] = useState<{ key: string; data: ApiPage<AlertRecord> | null; error: string } | null>(null)
  const [busy, setBusy] = useState(false)
  const lock = useRef(false)
  const [error, setError] = useState('')
  const key = `${machine}:${page}`
  const current = result?.key === key ? result : null
  useEffect(() => {
    if (!machine) return
    const c = new AbortController()
    alertService.list({ machineId: Number(machine), page, size: 20 }, c.signal).then(data => { if (!c.signal.aborted) setResult({key,data,error:''}) }).catch(e => { if (!c.signal.aborted) setResult({key,data:null,error:getApiErrorMessage(e)}) })
    return () => c.abort()
  }, [machine,page,key])
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (lock.current || !machines.some(m=>String(m.machineId)===machine) || !title.trim() || !description.trim()) return
    lock.current = true; setBusy(true); setError('')
    try {
      const created = await maintenanceService.create({machineId:Number(machine),title:title.trim(),description:description.trim(),priority,...(alert ? {alertId:alert.id} : {})})
      onCreated(created.id)
    } catch(e) { setError(getApiErrorMessage(e)) }
    finally { lock.current=false; setBusy(false) }
  }
  return <Dialog vi={vi} title={vi?'Tạo phiếu bảo trì':'Create maintenance ticket'} onClose={()=>{if(!lock.current)onClose()}}>
    <form onSubmit={submit} className="space-y-4">
      <fieldset disabled={busy} className="space-y-4">
        <label className="block space-y-1 text-sm">{vi?'Máy nước hoa':'Machine'}<select required className={control} value={machine} onChange={e=>{setMachine(e.target.value);setAlert(null);setPage(0)}}><option value="">{vi?'Chọn máy':'Select machine'}</option>{machines.map(m=><option key={m.machineId} value={m.machineId}>{m.machineCode ?? `#${m.machineId}`} — {m.locationName ?? '—'}</option>)}</select></label>
        <label className="block space-y-1 text-sm">{vi?'Tiêu đề':'Title'}<input required maxLength={200} className={control} value={title} onChange={e=>setTitle(e.target.value)}/></label>
        <label className="block space-y-1 text-sm">{vi?'Mô tả sự cố':'Issue description'}<textarea required maxLength={4000} rows={4} className={control} value={description} onChange={e=>setDescription(e.target.value)}/></label>
        <label className="block space-y-1 text-sm">{vi?'Mức ưu tiên':'Priority'}<select className={control} value={priority} onChange={e=>setPriority(e.target.value as MaintenancePriority)}>{(['LOW','MEDIUM','HIGH','CRITICAL'] as const).map((p,i)=><option key={p} value={p}>{vi?['Thấp','Trung bình','Cao','Nghiêm trọng'][i]:p}</option>)}</select></label>
        {machine && <details className={panel}><summary className="cursor-pointer font-medium">{vi?'Cảnh báo liên quan (không bắt buộc)':'Related alert (optional)'}</summary><p className="my-2 text-sm">{alert?`#${alert.id} · ${alert.title}`:(vi?'Không chọn cảnh báo':'No alert selected')}</p>{alert && <button type="button" className={button} onClick={()=>setAlert(null)}>{vi?'Bỏ liên kết':'Clear selection'}</button>}
          {!current && <p>{vi?'Đang tải...':'Loading...'}</p>}{current?.error && <p role="alert" className="text-red-700">{current.error}</p>}
          {current?.data?.content.map(a=><label key={a.id} className="flex items-center gap-2 border-b border-gray-100 py-2 text-sm"><input type="radio" name="relatedAlert" checked={alert?.id===a.id} onChange={()=>setAlert(a)}/>#{a.id} · {label(a.type,vi)} — {a.title} ({label(a.status,vi)})</label>)}
          {current?.data?.content.length===0 && <p className="text-sm text-slate-500">{vi?'Không có cảnh báo':'No alerts'}</p>}
          <div className="mt-3 flex justify-end gap-2"><button type="button" className={button} disabled={page===0} onClick={()=>setPage(p=>p-1)}>{vi?'Trước':'Previous'}</button><span>{page+1}/{Math.max(1,current?.data?.totalPages??1)}</span><button type="button" className={button} disabled={!current?.data || page+1>=current.data.totalPages} onClick={()=>setPage(p=>p+1)}>{vi?'Sau':'Next'}</button></div>
        </details>}
      </fieldset>
      {error && <p role="alert" className="text-red-700">{error}</p>}
      <button type="submit" disabled={busy||!machine||!title.trim()||!description.trim()} className={primary}>{busy?(vi?'Đang tạo...':'Creating...'):(vi?'Tạo phiếu':'Create ticket')}</button>
    </form>
  </Dialog>
}

export function AssignTechnician({ ticket, vi, onAssigned }: { ticket: MaintenanceTicket; vi: boolean; onAssigned: () => void }) {
  const [options,setOptions] = useState<MaintenanceUserSummary[] | null>(null)
  const [selected,setSelected] = useState('')
  const [error,setError] = useState('')
  const [busy,setBusy] = useState(false)
  const lock = useRef(false)
  useEffect(()=>{
    const c=new AbortController()
    maintenanceService.getTechnicians(c.signal).then(rows=>{if(!c.signal.aborted)setOptions(rows)}).catch(e=>{if(!c.signal.aborted)setError(getApiErrorMessage(e))})
    return ()=>c.abort()
  },[])
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if(lock.current || !options?.some(t=>String(t.id)===selected) || Number(selected)===ticket.assignedToUserId)return
    lock.current=true;setBusy(true);setError('')
    try { await maintenanceService.assign(ticket.id,{technicianId:Number(selected)});onAssigned() }
    catch(e){setError(getApiErrorMessage(e))}
    finally{lock.current=false;setBusy(false)}
  }
  return <section className={panel}><h3 className="mb-3 font-semibold">{vi?'Phân công kỹ thuật viên':'Assign technician'}</h3><form onSubmit={submit} className="space-y-3"><select aria-label={vi?'Kỹ thuật viên':'Technician'} required className={control} disabled={busy||!options} value={selected} onChange={e=>setSelected(e.target.value)}><option value="">{vi?'Chọn kỹ thuật viên':'Select technician'}</option>{options?.filter(t=>t.id!==ticket.assignedToUserId).map(t=><option key={t.id} value={t.id}>{t.fullName} (#{t.id})</option>)}</select>{!options&&!error&&<p>{vi?'Đang tải...':'Loading...'}</p>}{options?.filter(t=>t.id!==ticket.assignedToUserId).length===0&&<p>{vi?'Không có kỹ thuật viên khác khả dụng':'No other available technicians'}</p>}{error&&<p role="alert" className="text-red-700">{error}</p>}<button className={primary} type="submit" disabled={busy||!selected||!options}>{busy?(vi?'Đang lưu...':'Saving...'):(vi?'Xác nhận phân công':'Confirm assignment')}</button></form></section>
}
