import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { maintenanceService } from '../../../services/maintenanceService'
import { getApiErrorMessage } from '../../../services/apiClient'
import type { MaintenanceTicket } from '../../../types/maintenanceApiTypes'
import { button, control, panel, primary } from '../monitoring/monitoringUtils'

type Action = 'start' | 'log' | 'resolve' | 'close' | 'cancel'
const names: Record<Action, [string, string]> = {
  start: ['Bắt đầu bảo trì', 'Start maintenance'], log: ['Thêm nhật ký', 'Add work log'],
  resolve: ['Hoàn thành sửa chữa', 'Complete repair'], close: ['Nghiệm thu phiếu', 'Accept and close'], cancel: ['Hủy phiếu', 'Cancel ticket'],
}
export default function MaintenanceWorkflow({ ticket, vi, technician, operations, onChanged, verification = false }: { ticket: MaintenanceTicket; vi: boolean; technician: boolean; operations: boolean; onChanged: () => void; verification?: boolean }) {
  const [action, setAction] = useState<Action | null>(null)
  const [description, setDescription] = useState('')
  const [result, setResult] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const lock = useRef(false)
  const actions: Action[] = []
  if (technician && ticket.status === 'OPEN') actions.push('start')
  if (technician && !verification && ticket.status === 'IN_PROGRESS') actions.push('log', 'resolve')
  if (operations && ticket.status === 'RESOLVED') actions.push('close')
  if (operations && ticket.status === 'OPEN') actions.push('cancel')
  const text = (a: Action) => verification && a === 'start' ? (vi ? 'Bắt đầu xác minh' : 'Start verification') : verification && a === 'close' ? (vi ? 'Nghiệm thu xác minh' : 'Accept verification') : names[a][vi ? 0 : 1]
  function choose(a: Action | null) { setAction(a); setDescription(''); setResult(''); setError('') }
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (!action || !actions.includes(action) || lock.current) return
    const d = description.trim(), r = result.trim()
    if ((['log', 'resolve', 'cancel'].includes(action) && !d) || (action === 'resolve' && !r)) return
    lock.current = true; setBusy(true); setError('')
    try {
      switch (action) {
        case 'start': await maintenanceService.start(ticket.id); break
        case 'log': await maintenanceService.addLog(ticket.id, { description: d }); break
        case 'resolve': await maintenanceService.resolve(ticket.id, { description: d, result: r }); break
        case 'close': await maintenanceService.close(ticket.id, d ? { note: d } : {}); break
        case 'cancel': await maintenanceService.cancel(ticket.id, { reason: d }); break
      }
      choose(null); onChanged()
    } catch (e) { setError(getApiErrorMessage(e)) }
    finally { lock.current = false; setBusy(false) }
  }
  if (!actions.length) return null
  return <section className={`${panel} space-y-3`}>
    <h3 className="font-semibold">{vi ? 'Việc cần làm tiếp theo' : 'Next action'}</h3><p className="text-sm text-slate-500">{verification ? (vi ? 'Xử lý phiếu xác minh kết quả xịt. Không thay đổi thanh toán hoặc phát lại lệnh xịt.' : 'Handle dispense verification only. Do not change payments or repeat dispensing.') : (vi ? 'Chỉ xử lý công việc liên quan đến thiết bị. Không dùng phiếu bảo trì để xác nhận thanh toán.' : 'Handle device work only. Do not use maintenance tickets to verify payments.')}</p>
    <div className="flex flex-wrap gap-2">{actions.map(a => <button key={a} type="button" disabled={busy} className={`${action === a || (action === null && a === actions[0]) ? primary : button} ${a === 'cancel' && action !== a ? 'text-red-700' : ''}`} onClick={() => choose(a)}>{text(a)}</button>)}</div>
    {action && actions.includes(action) && <form onSubmit={submit} className="space-y-3 rounded-xl border border-slate-200 p-4">
      <fieldset disabled={busy} className="space-y-3">
        <p className="font-medium">{text(action)}</p>
        {action === 'start' && <p className="text-sm text-slate-600">{vi ? 'Xác nhận bắt đầu công việc trên phiếu này?' : 'Confirm starting work on this ticket?'}</p>}
        {action !== 'start' && <label className="block space-y-1 text-sm">{action === 'cancel' ? (vi ? 'Lý do hủy' : 'Cancellation reason') : action === 'close' ? (vi ? 'Ghi chú nghiệm thu (không bắt buộc)' : 'Acceptance note (optional)') : (vi ? 'Nội dung công việc' : 'Work description')}<textarea className={control} rows={3} maxLength={4000} required={action !== 'close'} value={description} onChange={e => setDescription(e.target.value)}/></label>}
        {action === 'resolve' && <label className="block space-y-1 text-sm">{vi ? 'Kết quả sửa chữa' : 'Repair result'}<textarea className={control} rows={3} required maxLength={4000} value={result} onChange={e => setResult(e.target.value)}/></label>}
      </fieldset>
      {error && <p role="alert" className="text-red-700">{error}</p>}
      <div className="flex flex-wrap gap-2"><button type="submit" className={primary} disabled={busy || (['log','resolve','cancel'].includes(action) && !description.trim()) || (action === 'resolve' && !result.trim())}>{busy ? (vi ? 'Đang xử lý...' : 'Processing...') : (vi ? 'Xác nhận' : 'Confirm')}</button><button type="button" className={button} disabled={busy} onClick={() => choose(null)}>{vi ? 'Quay lại' : 'Back'}</button></div>
    </form>}
  </section>
}
