import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { Boxes, Droplets, RefreshCw, AlertTriangle, Package } from 'lucide-react'
import { useAuth } from '../../auth/useAuth'
import { useManagementLanguage } from '../../i18n/useManagementLanguage'
import { inventoryService } from '../../services/inventoryService'
import type { InventorySlot, RefillEvidence, RefillHistory } from '../../services/inventoryService'
import { getApiErrorMessage } from '../../services/apiClient'
import { button, control, panel, primary } from '../admin/monitoring/monitoringUtils'
import { Status } from '../admin/monitoring/MonitoringControls'
import { formatOrderDate } from '../admin/orders/orderUtils'

type Mode = 'dashboard' | 'stock' | 'refills'
type T = (vi: string, en: string) => string
function ml(n: number | null | undefined) { return n == null ? '—' : `${Number(n.toFixed(2))} ml` }
function stockState(s: InventorySlot) {
  if (!s.productId || s.status === 'DISABLED' || s.status === 'ERROR') return 'inactive'
  if (s.currentVolumeMl <= 0) return 'empty'
  if (s.currentVolumeMl <= s.lowStockThresholdMl) return 'low'
  return 'healthy'
}
function VolumeBar({slot}: {slot: InventorySlot}) {
  const percent = slot.capacityMl > 0 ? Math.min(100, Math.max(0, slot.currentVolumeMl / slot.capacityMl * 100)) : 0
  return <div className="min-w-32 space-y-1"><p className="font-medium tabular-nums">{ml(slot.currentVolumeMl)} / {ml(slot.capacityMl)}</p><div className="h-2 rounded-full bg-slate-100"><div className={`h-full rounded-full ${stockState(slot)==='low'?'bg-amber-500':'bg-teal-500'}`} style={{width:`${percent}%`}}/></div><p className="text-xs text-slate-500">{Math.round(percent)}%</p></div>
}
export default function InventoryWorkspace({mode}: {mode: Mode}) {
  const {user} = useAuth()
  return <Workspace key={`${user?.id}-${user?.tenantId}-${mode}`} mode={mode}/>
}
function Workspace({mode}: {mode: Mode}) {
  const [language] = useManagementLanguage(), vi = language === 'vi'
  const t: T = (a,b)=>vi?a:b
  const {user} = useAuth()
  const staff = user?.role === 'INVENTORY_STAFF'
  const [params, setParams] = useSearchParams()
  const selectedId = Number(params.get('slotId') || 0)
  const [machine, setMachine] = useState(''), [filter, setFilter] = useState(''), [search, setSearch] = useState('')
  const [reload, setReload] = useState(0), [notice, setNotice] = useState('')
  const [response, setResponse] = useState<{version:number; rows:InventorySlot[]; error:string}|null>(null)
  useEffect(()=>{
    const c = new AbortController()
    inventoryService.list(c.signal).then(rows=>{if(!c.signal.aborted)setResponse({version:reload,rows,error:''})})
      .catch(e=>{if(!c.signal.aborted)setResponse({version:reload,rows:[],error:getApiErrorMessage(e)})})
    return ()=>c.abort()
  },[reload])
  const current = response?.version===reload ? response : null
  const rows = current?.rows ?? []
  const selected = rows.find(s=>s.slotId===selectedId)
  const machines = Array.from(new Map(rows.map(s=>[s.machineId,s.machineCode])))
  const filtered = rows.filter(s=>(!machine||String(s.machineId)===machine)&&(!filter||stockState(s)===filter)&&`${s.machineCode} ${s.productName??''} ${s.slotNumber}`.toLowerCase().includes(search.toLowerCase()))
  const stats = [{title:t('Tổng khe','Total slots'),value:rows.length,icon:Boxes},{title:t('Đủ tồn kho','Healthy'),value:rows.filter(s=>stockState(s)==='healthy').length,icon:Droplets},{title:t('Sắp hết','Low stock'),value:rows.filter(s=>stockState(s)==='low').length,icon:AlertTriangle},{title:t('Hết nước hoa','Empty'),value:rows.filter(s=>stockState(s)==='empty').length,icon:Package},{title:t('Không khả dụng','Unavailable'),value:rows.filter(s=>stockState(s)==='inactive').length,icon:AlertTriangle}]
  const title = mode==='dashboard'?t('Tổng quan tồn kho','Inventory overview'):mode==='stock'?t('Tồn kho nước hoa','Fragrance inventory'):t('Nạp hàng & lịch sử','Refills & history')
  const refillPath = staff ? '/inventory/refills' : user?.role==='OPERATIONS_MANAGER'?'/operations/refills':'/tenant-admin/refills'
  const tableRows = mode==='dashboard' ? rows.filter(s=>['empty','low'].includes(stockState(s))) : filtered
  return <div className="space-y-6">
    <header className="flex flex-wrap items-center justify-between gap-3"><div><p className="mb-1 text-xs font-semibold uppercase tracking-widest text-violet-600">ScentStation · {t('Tồn kho','Inventory')}</p><h1 className="text-2xl font-bold text-slate-900">{title}</h1><p className="mt-1 text-sm text-slate-500">{t('Theo dõi dung tích, bổ sung nước hoa và lịch sử ghi nhận.','Track stock, physical refills and recorded history.')}</p></div><button className={`${button} flex items-center gap-2`} onClick={()=>setReload(v=>v+1)}><RefreshCw size={16}/>{t('Làm mới','Refresh')}</button></header>
    {notice&&<p role="status" className="rounded-xl bg-emerald-50 p-4 text-sm text-emerald-800">{notice}</p>}
    {!current&&<p className={panel}>{t('Đang tải dữ liệu...','Loading inventory...')}</p>}
    {current?.error&&<p role="alert" className="rounded-xl bg-red-50 p-4 text-red-700">{current.error}</p>}
    {current&&!current.error&&<>
      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">{stats.map(({title,value,icon:Icon})=><div key={title} className={panel}><div className="flex items-center justify-between text-sm text-slate-500">{title}<Icon size={18} className="text-violet-500"/></div><p className="mt-2 text-3xl font-bold tabular-nums text-slate-900">{value}</p></div>)}</div>
      {mode==='dashboard'&&<div className="flex flex-wrap gap-3"><Link className={primary} to="/inventory/stock">{t('Xem toàn bộ tồn kho','View all inventory')}</Link><Link className={button} to="/inventory/alerts">{t('Cảnh báo tồn kho','Stock alerts')}</Link></div>}
      {mode==='refills'&&<section className={`${panel} space-y-3`}><h2 className="font-semibold">{t('Chọn khe để nạp hoặc xem lịch sử','Select a slot for refill or history')}</h2><select className={control} aria-label={t('Chọn khe','Select slot')} value={selected?.slotId??''} onChange={e=>{setNotice('');setParams(e.target.value?{slotId:e.target.value}:{})}}><option value="">{t('Chọn máy / khe / sản phẩm','Select machine / slot / product')}</option>{rows.map(s=><option key={s.slotId} value={s.slotId}>{s.machineCode} · {t('Khe','Slot')} {s.slotNumber} · {s.productName??'—'}</option>)}</select>
        {selectedId>0&&!selected&&<p className="text-sm text-red-700">{t('Không tìm thấy khe trong phạm vi thương hiệu.','Slot not found in your brand.')}</p>}
      </section>}
      {mode==='refills'&&selected&&<RefillPanel key={`${selected.slotId}-${selected.currentVolumeMl}-${selected.productId}-${selected.status}-${reload}`} slot={selected} t={t} vi={vi} writable={staff || user?.role==='BRAND_ADMIN' || user?.role==='OPERATIONS_MANAGER'} onSaved={message=>{setNotice(message);setReload(v=>v+1)}}/>}
      {mode!=='refills'&&<section className={`${panel} space-y-4`}><h2 className="text-lg font-semibold">{mode==='dashboard'?t('Khe cần bổ sung','Refill needed'):t('Danh sách khe chứa','Cartridge slots')}</h2>
        {mode==='stock'&&<div className="grid gap-3 md:grid-cols-3"><select aria-label={t('Máy','Machine')} className={control} value={machine} onChange={e=>setMachine(e.target.value)}><option value="">{t('Tất cả máy','All machines')}</option>{machines.map(([id,code])=><option key={id} value={id}>{code}</option>)}</select><select aria-label={t('Tình trạng','Stock state')} className={control} value={filter} onChange={e=>setFilter(e.target.value)}><option value="">{t('Tất cả trạng thái','All states')}</option>{[['healthy',t('Đủ tồn kho','Healthy')],['low',t('Sắp hết','Low')],['empty',t('Hết nước hoa','Empty')],['inactive',t('Không khả dụng','Unavailable')]].map(([v,n])=><option key={v} value={v}>{n}</option>)}</select><input aria-label={t('Tìm kiếm','Search')} className={control} value={search} onChange={e=>setSearch(e.target.value)} placeholder={t('Tìm máy, sản phẩm, khe...','Search machine, product, slot...')}/></div>}
        <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-indigo-50 text-slate-700"><tr>{[t('Máy / Khe','Machine / Slot'),t('Nước hoa','Fragrance'),t('Dung tích còn lại','Remaining'),t('Ngưỡng thấp','Low threshold'),t('Trạng thái','Status'),t('Thao tác','Action')].map(x=><th key={x} className="p-3">{x}</th>)}</tr></thead><tbody>{tableRows.map(s=><tr key={s.slotId} className="border-b border-slate-100"><td className="p-3"><strong>{s.machineCode}</strong><p className="text-slate-500">{t('Khe','Slot')} {s.slotNumber}</p></td><td className="p-3">{s.productName??'—'}</td><td className="p-3"><VolumeBar slot={s}/></td><td className="p-3">{ml(s.lowStockThresholdMl)}</td><td className="p-3"><Status value={s.status} vi={vi}/></td><td className="p-3"><Link className={button} to={`${refillPath}?slotId=${s.slotId}`}>{t('Nạp / lịch sử','Refill / history')}</Link></td></tr>)}</tbody></table></div>{!tableRows.length&&<p className="p-4 text-center text-sm text-slate-500">{t('Không có khe phù hợp.','No matching slots.')}</p>}
      </section>}
    </>}
  </div>
}
function RefillPanel({slot,t,vi,writable,onSaved}:{slot:InventorySlot;t:T;vi:boolean;writable:boolean;onSaved:(message:string)=>void}) {
  const [amount,setAmount] = useState(''), [notes,setNotes] = useState(''), [confirmed,setConfirmed] = useState(false)
  const [version,setVersion] = useState(0), [busy,setBusy] = useState(false), [failure,setFailure] = useState(''), [uncertain,setUncertain] = useState(false)
  const submitting = useRef(false)
  const [data,setData] = useState<{version:number;evidence:RefillEvidence;history:RefillHistory[]}|null>(null)
  const [loadError,setLoadError] = useState<{version:number;message:string}|null>(null)
  useEffect(()=>{const c=new AbortController();Promise.all([inventoryService.evidence(slot.slotId,c.signal),inventoryService.history(slot.slotId,c.signal)]).then(([evidence,history])=>{if(!c.signal.aborted)setData({version,evidence,history})}).catch(e=>{if(!c.signal.aborted)setLoadError({version,message:getApiErrorMessage(e)})});return()=>c.abort()},[slot.slotId,version])
  const evidence = data?.version===version?data.evidence:null
  const history = data?.version===version?data.history:[]
  const quantity=Number(amount), target=Math.round((slot.currentVolumeMl+quantity)*100)/100
  const capacity=Math.round(slot.remainingCapacityMl*100)/100
  const valid=/^\d{1,6}(?:\.\d{1,2})?$/.test(amount)&&quantity>0&&quantity<=capacity
  const unchanged=evidence?.currentVolumeMl===slot.currentVolumeMl&&evidence?.productId===slot.productId
  const matched=!!evidence?.fresh&&evidence.measuredVolumeMl===target
  const canRecord=writable&&valid&&confirmed&&unchanged&&matched&&!!slot.productId&&!evidence?.blockedReason&&!busy&&!uncertain
  const messages:Record<string,string>={PRODUCT_UNAVAILABLE:t('Sản phẩm chưa hoạt động hoặc chưa được gán.','Product unavailable.'),SLOT_UNAVAILABLE:t('Khe hoặc máy không khả dụng.','Slot or machine unavailable.'),MACHINE_OFFLINE:t('Máy đang mất kết nối.','Machine is offline.'),UNRECONCILED_COMMAND:t('Khe còn lệnh xịt cần đối soát.','Slot has unresolved dispense commands.'),ACTIVE_ORDER:t('Khe đang có đơn hàng.','Slot has an active order.'),REFILL_LOCK_REQUIRED:t('Hãy khóa riêng khe này trước khi nạp.','Lock this slot before refilling.')}
  async function changeLock(cancel: boolean){
    if(busy||submitting.current)return
    if(cancel&&!window.confirm(t('Chỉ hủy khi chưa bổ sung nước hoa và đã đóng khe an toàn. Xác nhận?','Cancel only if no liquid was added and the cartridge is safe. Confirm?')))return
    submitting.current=true;setBusy(true);setFailure('')
    try{if(cancel)await inventoryService.cancel(slot.slotId);else await inventoryService.lock(slot.slotId);onSaved(cancel?t('Đã hủy khóa nạp.','Refill lock cancelled.'):t('Đã khóa khe để nạp.','Slot locked for refill.'))}
    catch(e){setFailure(getApiErrorMessage(e));setVersion(v=>v+1)}finally{submitting.current=false;setBusy(false)}
  }
  async function submit(){
    if(!canRecord||!slot.productId||submitting.current)return
    submitting.current=true;setBusy(true);setFailure('')
    try{const saved=await inventoryService.record({slotId:slot.slotId,expectedProductId:slot.productId,expectedCurrentVolumeMl:slot.currentVolumeMl,volumeMl:quantity,notes,physicallyRefilled:true});onSaved(t(`Đã ghi nhận phiếu #${saved.id}. Tồn kho sau nạp: ${ml(saved.slotCurrentVolumeMl)}.`,`Refill #${saved.id} recorded. New stock: ${ml(saved.slotCurrentVolumeMl)}.`))}
    catch(e){setFailure(getApiErrorMessage(e));setUncertain(true);setVersion(v=>v+1)}finally{submitting.current=false;setBusy(false)}
  }
  return <div className="space-y-5"><section className={`${panel} space-y-4`}><div className="flex flex-wrap items-center justify-between gap-2"><div><h2 className="text-xl font-bold">{slot.productName??'—'}</h2><p className="text-sm text-slate-500">{slot.machineCode} · {t('Khe','Slot')} {slot.slotNumber} · Slot ID {slot.slotId}</p></div><Status value={slot.status} vi={vi}/></div><VolumeBar slot={slot}/>
    <div className="grid gap-3 sm:grid-cols-2"><div className="rounded-xl bg-slate-50 p-4"><p className="text-xs text-slate-500">{t('Tồn kho Backend','Backend stock')}</p><p className="mt-1 text-xl font-semibold">{ml(slot.currentVolumeMl)}</p></div><div className="rounded-xl bg-indigo-50 p-4"><p className="text-xs text-slate-500">{t('Cảm biến thiết bị','Device telemetry')}</p><p className="mt-1 text-xl font-semibold">{ml(evidence?.measuredVolumeMl)}</p><p className="text-xs text-slate-600">{evidence?`${formatOrderDate(evidence.recordedAt,vi?'vi':'en')} · ${evidence.fresh?t('Mới','Fresh'):t('Cũ / không có','Stale / missing')}`:t('Đang tải...','Loading...')}</p></div></div>
    <button className={button} disabled={busy} onClick={()=>setVersion(v=>v+1)}>{t('Kiểm tra dữ liệu thiết bị','Check device reading')}</button>
    {loadError?.version===version&&<p role="alert" className="text-sm text-red-700">{loadError.message}</p>}
    {evidence?.blockedReason&&<p className="rounded-xl bg-amber-50 p-3 text-sm text-amber-800">{messages[evidence.blockedReason]??evidence.blockedReason}</p>}
    {evidence&&!unchanged&&<p className="text-sm text-red-700">{t('Tồn kho hoặc sản phẩm đã thay đổi. Làm mới trang trước khi tiếp tục.','Stock or product changed. Refresh the page before continuing.')}</p>}
    {writable&&!evidence?.refillLocked&&evidence?.blockedReason==='REFILL_LOCK_REQUIRED'&&<button type="button" className={primary} disabled={busy||capacity<=0} onClick={()=>void changeLock(false)}>{t('Khóa khe để nạp nước hoa','Lock slot for refill')}</button>}
    {evidence?.refillLocked&&<p className="rounded-xl bg-amber-50 p-3 text-sm text-amber-800">{t('Khe đã khóa để nạp nước hoa.','Slot locked for refill.')}</p>}
    {writable&&evidence?.refillLocked&&<button type="button" className={button} disabled={busy} onClick={()=>void changeLock(true)}>{t('Hủy khóa nạp (chưa bổ sung)','Cancel refill lock (nothing added)')}</button>}
    {writable&&<form className="space-y-4 border-t border-slate-100 pt-4" onSubmit={e=>{e.preventDefault();void submit()}}><h3 className="font-semibold">{t('Ghi nhận bổ sung thực tế','Record physical refill')}</h3><div className="rounded-xl bg-amber-50 p-4 text-sm text-amber-900">{t('Khe hết nước hoa đã bị chặn bán; với khe còn nước hoa, khóa riêng khe trước khi nạp. Chỉ nạp khi không còn giao dịch đang chạy và không có cảnh báo chặn bên trên. Bổ sung nước hoa tại máy (demo: cập nhật đúng Slot ID trên Simulator). Sau đó kiểm tra telemetry mới và ghi sổ. Không có lệnh MQTT tự động nạp nước hoa.','Empty slots are already blocked from sale; lock nonempty slots before refilling. Refill only when no transactions are active and no blocking reason is shown. Refill the physical machine (demo: update the correct Slot ID in the Simulator), then check fresh telemetry and record it. No automatic MQTT refill command.')}</div>
      <label className="block space-y-1 text-sm font-medium">{t('Lượng bổ sung (ml)','Added volume (ml)')}<input className={control} type="number" min="0.01" max={capacity} step="0.01" value={amount} disabled={busy||uncertain} onChange={e=>{setAmount(e.target.value);setConfirmed(false)}} placeholder="0.00"/></label><div className="flex flex-wrap gap-2"><button type="button" className={button} disabled={capacity<=0||busy||uncertain} onClick={()=>{setAmount(String(capacity));setConfirmed(false)}}>{t('Nạp đầy','Fill to capacity')}</button><span className="self-center text-sm text-slate-500">{t('Có thể bổ sung tối đa','Maximum add')}: {ml(capacity)}</span></div>
      {valid&&<div className="rounded-xl bg-slate-50 p-4"><p className="text-sm text-slate-500">{t('Dung tích cần xác nhận trên thiết bị','Expected device total')}</p><p className="text-2xl font-bold">{ml(target)}</p><p className={`mt-1 text-sm ${matched?'text-green-700':'text-amber-700'}`}>{matched?t('Telemetry mới khớp dung tích dự kiến.','Fresh reading matches expected total.'):t('Chưa có telemetry mới khớp. Sau khi nạp, kiểm tra lại dữ liệu thiết bị.','No matching fresh reading. Check device reading after filling.')}</p></div>}
      <label className="block space-y-1 text-sm font-medium">{t('Ghi chú','Notes')}<textarea className={control} rows={3} maxLength={700} value={notes} disabled={busy||uncertain} onChange={e=>setNotes(e.target.value)}/></label><label className="flex items-start gap-2 text-sm"><input type="checkbox" className="mt-1" checked={confirmed} disabled={busy||uncertain} onChange={e=>setConfirmed(e.target.checked)}/>{t('Tôi đã bổ sung đúng lượng vào thiết bị và kiểm tra dung tích thực tế.','I have physically added the stated amount and checked the device volume.')}</label>
      <button className={primary} disabled={!canRecord} type="submit">{busy?t('Đang ghi nhận...','Recording...'):t('Ghi nhận nạp và mở bán lại','Record refill and release slot')}</button>{failure&&<p role="alert" className="text-sm text-red-700">{failure}</p>}{uncertain&&<p className="rounded-xl bg-amber-50 p-3 text-sm">{t('Không gửi lại ngay. Kiểm tra lịch sử và làm mới toàn bộ trang để xác định request trước đã được ghi nhận hay chưa.','Do not resubmit immediately. Check history and refresh the whole page to determine whether the previous request was recorded.')}</p>}
    </form>}
    {!writable&&<p className="text-sm text-slate-500">{t('Chế độ theo dõi dành cho quản lý. Nhân viên kho thực hiện ghi nhận nạp hàng.','Management view. Inventory staff records physical refills.')}</p>}
  </section><section className={`${panel} space-y-3`}><h3 className="text-lg font-semibold">{t('Lịch sử nạp hàng','Refill history')}</h3><p className="text-sm text-slate-500">{t('50 lần ghi nhận gần nhất của khe đang chọn.','Latest 50 refill records for the selected slot.')}</p><div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-indigo-50"><tr>{[t('Phiếu','Refill'),t('Lượng thêm','Added'),t('Nhân viên','Staff'),t('Thời gian','Time'),t('Ghi chú / bằng chứng','Notes / evidence')].map(x=><th key={x} className="p-3">{x}</th>)}</tr></thead><tbody>{history.map(({refill:r,performerName})=><tr key={r.id} className="border-b border-slate-100"><td className="p-3">#{r.id}<p className="text-slate-500">{r.productName}</p></td><td className="p-3 font-semibold text-green-700">+{ml(r.volumeAddedMl)}</td><td className="p-3">{performerName??(r.performedByUserId?`#${r.performedByUserId}`:'—')}</td><td className="p-3">{formatOrderDate(r.refilledAt,vi?'vi':'en')}</td><td className="max-w-xs whitespace-pre-wrap break-words p-3">{r.notes??'—'}</td></tr>)}</tbody></table></div>{data?.version===version&&!history.length&&<p className="text-sm text-slate-500">{t('Chưa có lịch sử nạp hàng.','No refill history.')}</p>}</section></div>
}
