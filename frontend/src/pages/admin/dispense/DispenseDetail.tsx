import { lazy, Suspense } from 'react'
const ReconciliationPanel = lazy(() => import('../../../components/reconciliation/ReconciliationPanel'))
import WorkflowPanel, { DispenseTimeline } from '../../../components/workflow/WorkflowPanel'
import { useEffect, useState } from 'react'
import { X } from 'lucide-react'
import { dispenseService } from '../../../services/dispenseService'
import { machineSlotService } from '../../../services/machineSlotService'
import { getApiErrorMessage } from '../../../services/apiClient'
import type { DispenseCommand, DispenseExecution } from '../../../types/dispenseApiTypes'
import type { MachineSlot } from '../../../types/machineSlot'
import type { ScopeRow } from '../../../components/filters/scopeTypes'
import { formatOrderDate } from '../orders/orderUtils'
import { statusDescriptions, errorDescriptions } from './dispenseLabels'
import DispenseStatusBadge from './DispenseStatusBadge'
interface Props { id: number; scopeRow?: ScopeRow; language: 'vi' | 'en'; onClose: () => void; onChanged?: () => void }
export default function DispenseDetail({ id, scopeRow, language, onClose, onChanged }: Props) {
  const vi = language === 'vi'
  const [tab, setTab] = useState("overview")
  const [revision, setRevision] = useState(0)
  const [command, setCommand] = useState<DispenseCommand | null>(null)
  const [execution, setExecution] = useState<DispenseExecution | null>(null)
  const [slot, setSlot] = useState<MachineSlot | null>(null)
  const [error, setError] = useState('')
  const [executionError, setExecutionError] = useState('')
  const [slotError, setSlotError] = useState(false)
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    const c = new AbortController()
    async function load() {
      try {
        const data = await dispenseService.getById(id, c.signal)
        if (c.signal.aborted) return
        setCommand(data)
        const [e, s] = await Promise.allSettled([dispenseService.getExecution(id, c.signal), machineSlotService.getById(data.slotId)])
        if (c.signal.aborted) return
        if (e.status === 'fulfilled') setExecution(e.value)
        else setExecutionError(getApiErrorMessage(e.reason))
        if (s.status === 'fulfilled') setSlot(s.value)
        else setSlotError(true)
      } catch (err) { if (!c.signal.aborted) setError(getApiErrorMessage(err)) }
      finally { if (!c.signal.aborted) setLoading(false) }
    }
    void load()
    return () => c.abort()
  }, [id, revision])
  useEffect(() => {
    const handle = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose() }
    window.addEventListener('keydown', handle)
    return () => window.removeEventListener('keydown', handle)
  }, [onClose])
  const canInvestigate = command?.status === "UNCERTAIN"
  const activeTab = tab === "incident" && !canInvestigate ? "overview" : tab
  const fields = command ? [

    [vi ? 'Đơn hàng' : 'Order', command.orderId == null ? '—' : `#${command.orderId}`],
    [vi ? 'Loại lệnh' : 'Command type', command.commandType === 'CUSTOMER_ORDER' ? (vi ? 'Xịt theo đơn hàng' : 'Customer dispense') : (vi ? 'Xịt kiểm tra kỹ thuật' : 'Technical test')],
    [vi ? 'Thương hiệu' : 'Brand', scopeRow?.tenantName ?? scopeRow?.tenantCode ?? '—'],
    [vi ? 'Máy nước hoa' : 'Machine', scopeRow?.machineCode ?? `#${command.machineId}`],
    [vi ? 'Địa điểm' : 'Location', scopeRow?.locationName ?? '—'],
    [vi ? 'Khe chứa' : 'Slot', command.slotNumber != null ? String(command.slotNumber) : slot ? String(slot.slotNumber) : `ID ${command.slotId}`],
    [vi ? 'Nước hoa theo đơn hàng' : 'Ordered fragrance', command.productName ?? '—'],
    [vi ? 'Sản phẩm hiện tại trong khe' : 'Current slot product', slot?.productName ?? '—'],
    [vi ? 'Lượng yêu cầu' : 'Requested volume', `${command.volumeMl} ml`],
    [vi ? 'Ngày tạo' : 'Created', formatOrderDate(command.createdAt, language)],
    [vi ? 'Đã gửi' : 'Sent', formatOrderDate(command.sentAt, language)],
    [vi ? 'Thiết bị xác nhận (ACK)' : 'Device acknowledgement (ACK)', formatOrderDate(command.acknowledgedAt, language)],
    [vi ? 'Hoàn thành / kết thúc' : 'Completed / closed', formatOrderDate(command.completedAt, language)],
  ] : []
  return <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
    <section role="dialog" aria-modal="true" aria-labelledby="dispense-title" className="flex max-h-[90vh] w-full max-w-3xl flex-col overflow-hidden rounded-2xl bg-white shadow-xl">
      <header className="flex items-center justify-between border-b p-5"><h2 id="dispense-title" className="text-xl font-bold">{vi ? 'Chi tiết lệnh xịt' : 'Dispense details'} #{id}</h2><button type="button" onClick={onClose} aria-label={vi ? 'Đóng' : 'Close'}><X /></button></header>
      <div className="flex shrink-0 flex-wrap gap-2 border-b border-gray-100 px-5 py-3" aria-label={vi ? 'Nội dung chi tiết' : 'Detail sections'}><button key="overview" type="button" aria-pressed={activeTab === "overview"} onClick={() => setTab("overview")} className={`rounded-lg px-3 py-2 text-sm font-medium ${activeTab === "overview" ? "bg-indigo-600 text-white" : "bg-slate-50 text-slate-700 hover:bg-indigo-50"}`}>{vi ? 'Tổng quan' : 'Overview'}</button>{canInvestigate && <button key="incident" type="button" aria-pressed={tab === "incident"} onClick={() => setTab("incident")} className={`rounded-lg px-3 py-2 text-sm font-medium ${tab === "incident" ? "bg-indigo-600 text-white" : "bg-slate-50 text-slate-700 hover:bg-indigo-50"}`}>{vi ? 'Xử lý sự cố' : 'Incident'}</button>}<button key="history" type="button" aria-pressed={activeTab === "history"} onClick={() => setTab("history")} className={`rounded-lg px-3 py-2 text-sm font-medium ${activeTab === "history" ? "bg-indigo-600 text-white" : "bg-slate-50 text-slate-700 hover:bg-indigo-50"}`}>{vi ? 'Lịch sử' : 'History'}</button><button key="related" type="button" aria-pressed={activeTab === "related"} onClick={() => setTab("related")} className={`rounded-lg px-3 py-2 text-sm font-medium ${activeTab === "related" ? "bg-indigo-600 text-white" : "bg-slate-50 text-slate-700 hover:bg-indigo-50"}`}>{vi ? 'Đơn liên quan' : 'Related order'}</button></div><div className="overflow-y-auto p-5 space-y-4">
        {loading ? <p>{vi ? 'Đang tải...' : 'Loading...'}</p> : error ? <p role="alert" className="text-red-700">{error}</p> : command && <>
          <div className="flex items-center justify-between rounded-xl bg-indigo-50 p-4"><span className="font-semibold">{command.productName ?? slot?.productName ?? (vi ? "Lệnh xịt" : "Dispense")} · {scopeRow?.machineCode ?? `#${command.machineId}`}</span><DispenseStatusBadge status={command.status} language={language}/></div>
          {activeTab === "overview" && <>
          <p className="rounded-xl bg-slate-50 p-3 text-sm">{statusDescriptions[command.status]?.[language]}</p>
          {command.status === 'UNCERTAIN' && <p className="rounded-xl bg-orange-50 p-3 text-orange-800">{vi ? 'Chưa xác định chắc chắn kết quả xịt. Cần đối soát, không tự gửi lại lệnh.' : 'Dispense outcome is uncertain. Reconcile before any repeat command.'}</p>}
          <div className="grid gap-3 sm:grid-cols-2">{fields.map(([label, value]) => <div key={label} className="min-w-0 rounded-xl border border-gray-100 p-3"><div className="text-xs text-slate-500">{label}</div><div className="break-all text-sm font-medium">{value}</div></div>)}</div>
          {slotError && <p className="text-sm text-amber-700">{vi ? 'Không tải được thông tin khe hiện tại.' : 'Current slot details could not be loaded.'}</p>}
          <div className="rounded-xl border p-4 space-y-2"><h3 className="font-semibold">{vi ? 'Kết quả thực thi' : 'Execution result'}</h3>
            {executionError ? <p role="alert" className="text-red-700">{executionError}</p> : execution ? <><DispenseStatusBadge status={execution.executionStatus} language={language}/><p className="text-sm">{vi ? 'Mã lỗi' : 'Error code'}: {execution.errorCode ?? '—'}</p>{execution.errorCode && errorDescriptions[execution.errorCode] && <p className="text-sm text-amber-800">{errorDescriptions[execution.errorCode][language]}</p>}<p className="text-sm">{vi ? 'Lượng xịt thực tế' : 'Actual dispensed volume'}: {execution.volumeDispensedMl != null ? `${execution.volumeDispensedMl} ml` : (vi ? 'Chưa có dữ liệu' : 'Unavailable')}</p><p className="text-sm">{vi ? 'Thời điểm ghi nhận' : 'Recorded at'}: {formatOrderDate(execution.recordedAt, language)}</p></> : <p className="text-sm text-slate-500">{vi ? 'Chưa có bản ghi thực thi.' : 'No execution record available.'}</p>}
            <p className="text-xs text-slate-500">{vi ? 'Dấu — nghĩa là chưa có dữ liệu ghi nhận; không đồng nghĩa với 0 ml hoặc thiết bị chưa nhận lệnh.' : 'A dash means no recorded data, not zero volume or proof the device did not receive the command.'}</p>
          </div>
          </>}
          {canInvestigate && activeTab === "incident" && <Suspense fallback={<p role="status">{vi ? "Đang tải..." : "Loading..."}</p>}><ReconciliationPanel kind="DISPENSE_COMMAND" machineCode={scopeRow?.machineCode} id={id} language={language} onChanged={() => { setRevision(n => n + 1); onChanged?.() }}/></Suspense>}
          {activeTab === "history" && <DispenseTimeline command={command} execution={execution} language={language}/>}
          {activeTab === "related" && command.orderId == null && <p>{vi ? "Không có đơn hàng liên quan." : "No related order."}</p>}
          {activeTab === "related" && command.orderId != null && <WorkflowPanel key={command.orderId} orderId={command.orderId} source="dispenses" language={language} view="records"/>}
        </>}
      </div>
      <footer className="flex justify-end border-t p-4"><button type="button" className="rounded-xl bg-indigo-600 px-5 py-2 text-white" onClick={onClose}>{vi ? 'Đóng' : 'Close'}</button></footer>
    </section>
  </div>
}
