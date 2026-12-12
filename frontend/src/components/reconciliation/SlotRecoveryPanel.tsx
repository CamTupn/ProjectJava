import { useRef, useState } from 'react'
import apiClient, { getApiErrorMessage, type ApiResponse } from '../../services/apiClient'

type State = { commandId: number; slotId: number; commandStatus: string; operationalStatus: string; backendVolumeMl: number; readingId: number | null; measuredVolumeMl: number | null; fresh: boolean; recovered: boolean; slotLocked: boolean; auditId: number | null; blockedReason: string | null }
type Props = { id: number; language: 'vi' | 'en'; onChanged?: () => void }
export default function SlotRecoveryPanel({ id, language, onChanged }: Props) {
  const t = (vi: string, en: string) => language === 'vi' ? vi : en
  const [state, setState] = useState<State | null>(null)
  const [busy, setBusy] = useState(false)
  const pending = useRef(false)
  const [error, setError] = useState('')
  const [checked, setChecked] = useState(false)
  const [safe, setSafe] = useState(false)
  const [note, setNote] = useState('')
  const url = `/dispense-commands/${id}/slot-recovery`
  const reasons: Record<string,string> = {
    NOT_UNCERTAIN:t('Lệnh không còn ở trạng thái chưa xác định.','Command is no longer uncertain.'),
    ORDER_NOT_IN_REVIEW:t('Đơn chưa chuyển sang cần đối soát.','Order is not in review.'),
    TERMINAL_EXECUTION_EXISTS:t('Đã có kết quả thực thi, hãy đối soát thông thường.','Use normal reconciliation for recorded result.'),
    DEVICE_RESULT_EXISTS:t('Đã có RESULT, hãy đối soát bằng bằng chứng thiết bị.','Use normal device-result reconciliation.'),
    MACHINE_OFFLINE:t('Máy đang mất kết nối.','Machine offline.'),
    MAINTENANCE_REQUIRED:t('Chuyển máy sang bảo trì trước khi kiểm tra.','Switch machine to maintenance before inspection.'),
    SLOT_UNAVAILABLE:t('Khe hoặc sản phẩm không đủ điều kiện.','Slot or product unavailable.'),
    PRODUCT_CHANGED:t('Sản phẩm đã thay đổi.','Product changed.'),
    ACTIVE_ORDER_OR_COMMAND:t('Còn đơn hoặc lệnh đang thực thi.','Active order or command exists.'),
    FRESH_TELEMETRY_REQUIRED:t('Cần dữ liệu cảm biến mới.','Fresh sensor reading required.'),
    STOCK_MISMATCH:t('Tồn kho không khớp. Không thể mở khóa.','Stock mismatch; recovery blocked.'),
  }
  async function run(submit: boolean) {
    if (pending.current) return
    if (submit && (!state || state.blockedReason || state.recovered || !checked || !safe || note.trim().length < 10 || !state.readingId)) return
    pending.current = true; setBusy(true); setError('')
    try {
      const response = submit && state
        ? await apiClient.post<ApiResponse<State>>(url, {readingId: state.readingId, expectedVolumeMl:state.backendVolumeMl, deviceChecked:checked, oldCommandCannotExecute:safe, note:note.trim()})
        : await apiClient.get<ApiResponse<State>>(url)
      setState(response.data.data)
      if (!submit) { setChecked(false); setSafe(false) }
      if (submit) onChanged?.()
    } catch (err) { setError(getApiErrorMessage(err)); setState(null) }
    finally { pending.current=false; setBusy(false) }
  }
  return <section className="space-y-3 rounded-xl border border-indigo-200 bg-white p-4 text-sm">
    <h4 className="font-semibold text-indigo-950">{t('Khôi phục khe khi mất bằng chứng cũ','Recover slot when old evidence is unavailable')}</h4>
    <p>{t('Chỉ sử dụng khi không thể xác định kết quả xịt cũ, đã kiểm tra thiết bị và tồn kho thực tế khớp. Không xác nhận đơn thành công/thất bại, không hoàn tiền hay phát lại lệnh.','Use only when old evidence cannot be recovered, the device was inspected, and measured stock matches the ledger. Does not settle the order, refund or resend commands.')}</p>
    <button type="button" disabled={busy} className="rounded-lg border border-indigo-200 px-3 py-2 text-indigo-800 disabled:opacity-40" onClick={()=>void run(false)}>{t('Kiểm tra điều kiện khôi phục','Check recovery conditions')}</button>
    {error && <p role="alert" className="text-red-700">{error}</p>}
    {state && <><div className="grid gap-2 rounded-lg bg-slate-50 p-3 sm:grid-cols-2"><p>{t('Khe ID','Slot ID')}: {state.slotId}</p><p>{t('Máy','Machine')}: {state.operationalStatus}</p><p>Backend: {state.backendVolumeMl} ml</p><p>{t('Cảm biến','Sensor')}: {state.measuredVolumeMl ?? '—'} ml · {state.fresh ? t('Mới','Fresh') : t('Cũ hoặc thiếu','Stale or missing')}</p></div>
      {state.recovered ? <p role="status" className="rounded-lg bg-emerald-50 p-3 text-emerald-800">{t('Đã ghi nhận khôi phục','Recovery recorded')} #{state.auditId}. {state.slotLocked ? t('Còn điều kiện khóa khác.','Other stock locks remain.') : t('Khóa của lệnh cũ đã được gỡ. Đơn cũ vẫn cần đối soát.','Old command lock released; the historical order remains in review.')}</p> : <>
        {state.blockedReason && <p className="rounded-lg bg-amber-50 p-3 text-amber-900">{reasons[state.blockedReason] ?? state.blockedReason}</p>}
        <label className="flex items-start gap-2"><input type="checkbox" checked={checked} onChange={e=>setChecked(e.target.checked)} disabled={busy || !!state.blockedReason}/>{t('Đã kiểm tra thiết bị, xác nhận vận hành an toàn và dung tích thực tế khớp.','Device inspected; safe operation and physical volume verified.')}</label>
        <label className="flex items-start gap-2"><input type="checkbox" checked={safe} onChange={e=>setSafe(e.target.checked)} disabled={busy || !!state.blockedReason}/>{t('Đã kiểm tra thiết bị không còn lệnh cũ đang chạy/chờ và lệnh này không thể thực thi lại.','Verified no old command is running/queued and this command cannot execute again.')}</label>
        <label className="block">{t('Biên bản kiểm tra / lý do','Inspection evidence / reason')}<textarea className="mt-1 w-full rounded-lg border p-2" maxLength={500} rows={3} value={note} onChange={e=>setNote(e.target.value)} disabled={busy || !!state.blockedReason}/></label>
        <button type="button" className="rounded-lg bg-indigo-600 px-4 py-2 text-white disabled:opacity-40" disabled={busy || !!state.blockedReason || !checked || !safe || note.trim().length<10 || !state.readingId} onClick={()=>{if(window.confirm(t('Ghi nhận khôi phục khe? Kết quả đơn cũ vẫn chưa xác định.','Record slot recovery? Historical outcome stays uncertain.')))void run(true)}}>{t('Xác nhận khôi phục khe','Confirm slot recovery')}</button>
      </>}
    </>}
  </section>
}
