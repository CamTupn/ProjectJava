import { useEffect, useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import { machineService } from '../../../services/machineService'
import { monitoringService } from '../../../services/monitoringService'
import { machineSlotService } from '../../../services/machineSlotService'
import type { MachineSlot } from '../../../types/machineSlot'
import type { ApiPage, DeviceEvent, MachineMonitoring, SensorReading } from '../../../types/monitoringApiTypes'
import { getApiErrorMessage } from '../../../services/apiClient'
import { formatOrderDate } from '../orders/orderUtils'
import { Dialog, Pager, Status } from './MonitoringControls'
import { button, label, panel } from './monitoringUtils'
export default function MachineMonitoringDetail({id,tenantId,vi,onClose}:{id:number;tenantId?:number;vi:boolean;onClose:()=>void}) {
  const {user}=useAuth()
  const canOperate=user?.role==='OPERATIONS_MANAGER'
  const [statusBusy,setStatusBusy]=useState(false)
  const [statusError,setStatusError]=useState('')
  const [detail,setDetail]=useState<MachineMonitoring|null>(null)
  const [slots,setSlots]=useState<MachineSlot[]|null>(null)
  const [sensors,setSensors]=useState<ApiPage<SensorReading>|null>(null)
  const [events,setEvents]=useState<ApiPage<DeviceEvent>|null>(null)
  const [sensorPage,setSensorPage]=useState(0), [eventPage,setEventPage]=useState(0)
  const [reload,setReload]=useState(0)
  const [error,setError]=useState(''), [slotError,setSlotError]=useState(''), [sensorError,setSensorError]=useState(''), [eventError,setEventError]=useState('')
  async function changeOperation(next:'ACTIVE'|'MAINTENANCE') {
    if(!canOperate || !detail || statusBusy || detail.operationalStatus==='DISABLED') return
    if(next==='ACTIVE' && (detail.operationalStatus!=='MAINTENANCE' || detail.connectionStatus!=='ONLINE')) return
    if(!window.confirm(next==='MAINTENANCE'?(vi?'Tạm ngừng phục vụ để bảo trì máy?':'Pause service for maintenance?'):(vi?'Xác nhận đã kiểm tra an toàn và hoàn tất xử lý trước khi đưa máy hoạt động?':'Confirm safety checks and incident handling are complete before resuming service?'))) return
    setStatusBusy(true);setStatusError('')
    try {
      const updated=await machineService.status(id,next)
      setDetail(old=>old?{...old,operationalStatus:updated.operationalStatus}:old)
      setReload(v=>v+1)
    } catch(e) {setStatusError(getApiErrorMessage(e))}
    finally {setStatusBusy(false)}
  }
  const date=(v:string|null)=>formatOrderDate(v,vi?'vi':'en')
  useEffect(()=>{const c=new AbortController(); monitoringService.machine(id,tenantId,c.signal).then(v=>{if(!c.signal.aborted){setDetail(v);setError('')}}).catch(e=>{if(!c.signal.aborted)setError(getApiErrorMessage(e))}); machineSlotService.getAll(id).then(v=>{if(!c.signal.aborted){setSlots(v);setSlotError('')}}).catch(e=>{if(!c.signal.aborted)setSlotError(getApiErrorMessage(e))});return()=>c.abort()},[id,tenantId,reload])
  useEffect(()=>{const c=new AbortController(); monitoringService.sensors(id,sensorPage,tenantId,c.signal).then(v=>{if(!c.signal.aborted){setSensors(v);setSensorError('')}}).catch(e=>{if(!c.signal.aborted)setSensorError(getApiErrorMessage(e))});return()=>c.abort()},[id,tenantId,sensorPage,reload])
  useEffect(()=>{const c=new AbortController(); monitoringService.events(id,eventPage,tenantId,c.signal).then(v=>{if(!c.signal.aborted){setEvents(v);setEventError('')}}).catch(e=>{if(!c.signal.aborted)setEventError(getApiErrorMessage(e))});return()=>c.abort()},[id,tenantId,eventPage,reload])
  return <Dialog title={`${vi?'Chi tiết thiết bị':'Device details'} — ${detail?.machineCode??`#${id}`}`} vi={vi} onClose={onClose}><div className="space-y-4"><button className={button} onClick={()=>setReload(v=>v+1)}>{vi?'Làm mới':'Refresh'}</button>{error&&<p role="alert" className="text-red-700">{error}</p>}{detail&&<div className={`${panel} grid gap-3 md:grid-cols-2`}><div>{vi?'Kết nối':'Connection'}: <Status value={detail.connectionStatus} vi={vi}/></div><div>{vi?'Vận hành':'Operation'}: <Status value={detail.operationalStatus} vi={vi}/></div><div>Heartbeat: {date(detail.lastPingAt)}</div><div>{vi?'Cảnh báo hoạt động':'Active alerts'}: {detail.activeAlertCount}</div><div className="break-all">Device ID: {detail.deviceIdentity}</div></div>}
  {canOperate&&detail&&<section className={panel}><h3 className="mb-2 font-semibold">{vi?'Điều khiển vận hành':'Operational controls'}</h3><p className="mb-3 text-sm text-slate-500">{vi?'Chỉ thay đổi trạng thái vận hành; kết nối được xác nhận bởi thiết bị.':'Changes operation only; connection is confirmed by the device.'}</p><div className="flex flex-wrap gap-2">{(detail.operationalStatus==='ACTIVE'||detail.operationalStatus==='ERROR')&&<button className={button} disabled={statusBusy||!!error} onClick={()=>void changeOperation('MAINTENANCE')}>{vi?'Chuyển sang bảo trì':'Enter maintenance'}</button>}{detail.operationalStatus==='MAINTENANCE'&&<button className={button} disabled={statusBusy||!!error||detail.connectionStatus!=='ONLINE'} onClick={()=>void changeOperation('ACTIVE')}>{vi?'Đưa máy về hoạt động':'Resume operation'}</button>}{detail.operationalStatus==='DISABLED'&&<p className="text-sm">{vi?'Máy đã bị vô hiệu hóa; liên hệ quản trị viên.':'Machine disabled; contact an administrator.'}</p>}</div>{statusError&&<p role="alert" className="mt-2 text-red-700">{statusError}</p>}</section>}
  <section className={panel}><h3 className="mb-3 font-semibold">{vi?'Tồn kho ghi nhận trong hệ thống':'Recorded inventory'}</h3>{slotError?<p className="text-red-700">{slotError}</p>:slots===null?<p>...</p>:slots.length===0?<p>{vi?'Chưa có khe':'No slots'}</p>:slots.map(s=><div key={s.id} className="mb-4"><div className="flex flex-wrap justify-between gap-2 text-sm"><span>{vi?'Khe':'Slot'} {s.slotNumber} — {s.productName??'—'}</span><span>{s.currentVolumeMl}/{s.capacityMl} ml <Status value={s.status} vi={vi}/></span></div><div className="mt-2 h-2 rounded bg-gray-100"><div className="h-2 rounded bg-indigo-500" style={{width:`${s.capacityMl>0?Math.min(100,Math.max(0,s.currentVolumeMl/s.capacityMl*100)):0}%`}}/></div></div>)}</section>
  <section className={panel}><h3 className="font-semibold">{vi?'Lịch sử cảm biến':'Sensor history'}</h3><p className="mb-3 text-sm text-slate-500">{vi?'Số đo thiết bị, không thay thế tồn kho hệ thống.':'Device readings do not replace recorded inventory.'}</p>{sensorError&&<p className="text-red-700">{sensorError}</p>}<div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead><tr className="bg-slate-50"><th className="p-2">{vi?'Cảm biến':'Sensor'}</th><th>{vi?'Khe':'Slot'}</th><th>{vi?'Giá trị':'Value'}</th><th>{vi?'Thời điểm':'Time'}</th></tr></thead><tbody>{sensors?.content.map(s=><tr key={s.id} className="border-b"><td className="p-2">{label(s.sensorType,vi)}</td><td>{s.slotId==null?'—':slots?.find(x=>x.id===s.slotId)?.slotNumber??`ID ${s.slotId}`}</td><td>{s.sensorValue} {s.unit}</td><td>{date(s.recordedAt)}</td></tr>)}</tbody></table></div>{sensors?.content.length===0&&<p className="p-3 text-sm">{vi?'Chưa có dữ liệu':'No data'}</p>}<Pager data={sensors} page={sensorPage} onChange={setSensorPage} vi={vi}/></section>
  <section className={panel}><h3 className="mb-3 font-semibold">{vi?'Lịch sử sự kiện IoT':'IoT event history'}</h3>{eventError&&<p className="text-red-700">{eventError}</p>}{events?.content.map(e=><article key={e.id} className="border-b py-3 text-sm"><div className="flex flex-wrap gap-2"><strong>#{e.id} · {label(e.eventType,vi)}</strong><span>{e.eventCode}</span>{e.severity&&<Status value={e.severity} vi={vi}/>}</div><p className="break-words">{e.message??'—'}</p><p className="text-slate-500">{date(e.occurredAt)} · {vi?'Nhận lúc':'Received'}: {date(e.receivedAt)}</p></article>)}{events?.content.length===0&&<p>{vi?'Chưa có sự kiện':'No events'}</p>}<Pager data={events} page={eventPage} onChange={setEventPage} vi={vi}/></section></div></Dialog>
}
