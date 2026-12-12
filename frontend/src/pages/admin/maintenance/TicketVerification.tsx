import { useEffect, useRef, useState } from 'react'
import { dispenseService } from '../../../services/dispenseService'
import { maintenanceService } from '../../../services/maintenanceService'
import { technicalVerificationService as api, type Outcome, type VerificationReport } from '../../../services/technicalVerificationService'
import { getApiErrorMessage } from '../../../services/apiClient'
import type { MaintenanceTicket, MaintenanceLog } from '../../../types/maintenanceApiTypes'
import type { DispenseCommand } from '../../../types/dispenseApiTypes'
import { button, control, panel, primary } from '../monitoring/monitoringUtils'
import TechnicalVerificationPanel from '../../../components/reconciliation/TechnicalVerificationPanel'

export default function TicketVerification({ ticket, commandId, vi, technician, onChanged }: { ticket: MaintenanceTicket; commandId: number; vi: boolean; technician: boolean; onChanged: () => void }) {
  const t = (a: string, b: string) => vi ? a : b
  const [command, setCommand] = useState<DispenseCommand | null>(null)
  const [reports, setReports] = useState<VerificationReport[] | null>(null)
  const [logs, setLogs] = useState<MaintenanceLog[]>([])
  const [revision, setRevision] = useState(0)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [outcome, setOutcome] = useState<Outcome>('UNKNOWN')
  const [amount, setAmount] = useState('')
  const [notes, setNotes] = useState('')
  const [existing, setExisting] = useState(0)
  const [confirmed, setConfirmed] = useState(false)
  const lock = useRef(false)
  const marker = `[DISPENSE #${commandId}]`
  useEffect(() => {
    const c = new AbortController()
    async function load() {
      try {
        const cmd = await dispenseService.getById(commandId, c.signal)
        if (cmd.machineId !== ticket.machineId) throw new Error('Ticket and command machine mismatch')
        const all: VerificationReport[] = []
        const work: MaintenanceLog[] = []
        if (technician) {
          for (let page = 0; ; page++) {
            const data = await api.list(commandId, page, c.signal)
            all.push(...data.content)
            if (page + 1 >= data.totalPages) break
          }
          for (let page = 0; ; page++) {
            const data = await maintenanceService.getLogs(ticket.id, page, 100, c.signal)
            work.push(...data.content)
            if (page + 1 >= data.totalPages) break
          }
        }
        if (!c.signal.aborted) { setCommand(cmd); setReports(all); setLogs(work); setError('') }
      } catch (e) { if (!c.signal.aborted) { setCommand(null); setReports(null); setError(getApiErrorMessage(e)) } }
    }
    void load()
    return () => c.abort()
  }, [commandId, ticket.id, ticket.machineId, technician, revision])
  const refresh = () => { setCommand(null); setReports(null); setRevision(v => v + 1) }
  const labels: Record<Outcome, string> = { SUCCESS: t('Đã xịt đủ lượng','Full dispense'), FAILED: t('Chưa xịt','No dispense'), PARTIAL: t('Xịt một phần','Partial dispense'), UNKNOWN: t('Chưa đủ bằng chứng','Unknown') }
  const ownReports = reports?.filter(r => r.maintenanceTicketId === ticket.id) ?? []
  const pending = reports?.some(r => r.status === 'PENDING') ?? false
  const approved = ownReports.some(r => r.status === 'APPROVED')
  function logText(log: MaintenanceLog) { try { const v: unknown = JSON.parse(log.description ?? '{}').description; return typeof v === 'string' ? v : '' } catch { return '' } }
  const available = logs.filter(l => l.action === 'WORK_LOG' && command !== null && l.createdAt >= command.createdAt && l.performedByUserId === ticket.assignedToUserId && logText(l).startsWith(marker) && logText(l).slice(marker.length).trim().length >= 10 && !reports?.some(r => r.maintenanceLogId === l.id))
  const volume = outcome === 'SUCCESS' ? command?.volumeMl ?? null : outcome === 'FAILED' ? 0 : outcome === 'UNKNOWN' ? null : Number(amount)
  const valid = outcome !== 'PARTIAL' || (/^\d+(\.\d{1,2})?$/.test(amount) && Number(amount)>0 && Number(amount)<(command?.volumeMl ?? 0))
  const canSubmit = technician && ticket.status === 'IN_PROGRESS' && command?.status === 'UNCERTAIN' && reports !== null && !pending && valid && confirmed && (existing ? available.some(l => l.id === existing) : notes.trim().length >= 10)
  async function submit() {
    if (!canSubmit || lock.current) return
    lock.current = true; setBusy(true); setError('')
    try {
      const logId = existing || (await maintenanceService.addLog(ticket.id, {description: `${marker} ${notes.trim()}`})).id
      await api.submit(commandId, {maintenanceLogId: logId, outcome, actualVolumeMl: volume})
      setNotes(''); setExisting(0); setConfirmed(false); refresh()
    } catch (e) { setError(getApiErrorMessage(e)); setConfirmed(false); setCommand(null); setReports(null) }
    finally { lock.current = false; setBusy(false) }
  }
  async function complete() {
    if (!technician || ticket.status !== 'IN_PROGRESS' || !command || !['SUCCESS','FAILED'].includes(command.status) || lock.current) return
    if (!window.confirm(t('Kết thúc công việc xác minh? Không thay đổi kết quả xịt.','Complete verification work? Dispense result will not change.'))) return
    lock.current = true; setBusy(true); setError('')
    try { await maintenanceService.resolve(ticket.id, { description: `${marker} Verification completed after reconciliation`, result: command.status }); onChanged() }
    catch(e) { setError(getApiErrorMessage(e)) }
    finally { lock.current=false; setBusy(false) }
  }
  return <section className={`${panel} space-y-4`}>
    <div className="flex items-center justify-between gap-2"><h3 className="font-semibold">{t('Xác minh kết quả xịt','Verify dispense result')} #{commandId}</h3><button type="button" className={button} disabled={busy} onClick={refresh}>{t('Làm mới','Refresh')}</button></div>
    {error && <p role="alert" className="text-red-700">{error}</p>}
    {!command && !error && <p>{t('Đang tải...','Loading...')}</p>}
    {command && <><div className="grid gap-3 rounded-xl bg-indigo-50 p-3 text-sm sm:grid-cols-2"><div>{t('Đơn hàng','Order')}: #{command.orderId ?? '—'}</div><div>{t('Máy','Machine')}: {ticket.machine?.machineCode ?? ticket.machineId}</div><div>{t('Nước hoa','Fragrance')}: {command.productName ?? '—'}</div><div>{t('Khe','Slot')}: {command.slotNumber ?? command.slotId}</div><div>{t('Lượng yêu cầu','Requested')}: {command.volumeMl} ml</div><div>{t('Kết quả lệnh','Command result')}: {command.status === 'UNCERTAIN' ? t('Chưa xác định','Unknown') : command.status === 'SUCCESS' ? labels.SUCCESS : command.status === 'FAILED' ? labels.FAILED : command.status}</div></div>
    {!technician && <TechnicalVerificationPanel command={command} language={vi?'vi':'en'} onChanged={refresh}/>}
    {technician && <>
      {ownReports.map(r => <article key={r.reportId} className="rounded-xl border border-slate-200 p-3 text-sm space-y-1"><strong>#{r.reportId} · {r.status === 'PENDING' ? t('Chờ duyệt','Pending') : r.status === 'APPROVED' ? t('Đã duyệt','Approved') : t('Đã từ chối','Rejected')}</strong><p>{labels[r.outcome]} · {r.actualVolumeMl ?? '—'} ml</p><p className="whitespace-pre-wrap break-words">{r.evidenceDescription}</p>{r.reviewerName && <p>{t('Người duyệt','Reviewer')}: {r.reviewerName}</p>}</article>)}
      {pending && <p className="rounded-lg bg-amber-50 p-3 text-sm">{t('Đã có biên bản chờ duyệt. Không gửi thêm; liên hệ quản lý nếu cần xác minh bổ sung.','A report is pending. Do not submit another; contact the manager if further investigation is required.')}</p>}
      {ticket.status === 'IN_PROGRESS' && command.status === 'UNCERTAIN' && reports && !pending && <form className="space-y-3" onSubmit={e=>{e.preventDefault();void submit()}}>
        <label className="block text-sm">{t('Kết quả kiểm tra','Outcome')}<select className={control} value={outcome} disabled={busy} onChange={e=>{setOutcome(e.target.value as Outcome);setConfirmed(false)}}>{(['UNKNOWN','SUCCESS','FAILED','PARTIAL'] as Outcome[]).map(o=><option key={o} value={o}>{labels[o]}</option>)}</select></label>
        {outcome === 'PARTIAL' ? <label className="block text-sm">{t('Lượng thực tế (ml)','Actual volume (ml)')}<input className={control} type="number" step="0.01" min="0.01" max={command.volumeMl} value={amount} onChange={e=>{setAmount(e.target.value);setConfirmed(false)}} disabled={busy}/></label> : <p className="text-sm">{t('Lượng xác minh','Verified volume')}: {volume === null ? '—' : `${volume} ml`}</p>}
        {available.length>0 && <label className="block text-sm">{t('Sử dụng lại nhật ký đã lưu (nếu gửi lỗi)','Reuse saved evidence (if submission failed)')}<select className={control} value={existing} disabled={busy} onChange={e=>{setExisting(Number(e.target.value));setConfirmed(false)}}><option value={0}>{t('Tạo nhật ký mới','New work log')}</option>{available.map(l=><option key={l.id} value={l.id}>#{l.id} · {logText(l).slice(0,100)}</option>)}</select></label>}
        {existing ? <p className="whitespace-pre-wrap break-words text-sm">{available.filter(l=>l.id===existing).map(logText).join('')}</p> : <label className="block text-sm">{t('Nguồn bằng chứng và nội dung kiểm tra','Evidence source and findings')}<textarea className={control} rows={4} maxLength={3900} value={notes} disabled={busy} onChange={e=>{setNotes(e.target.value);setConfirmed(false)}} required/></label>}
        <label className="flex items-start gap-2 text-sm"><input type="checkbox" checked={confirmed} disabled={busy} onChange={e=>setConfirmed(e.target.checked)}/>{t('Tôi xác nhận nội dung phản ánh bằng chứng thực tế; không suy đoán kết quả chỉ vì timeout.','I confirm the findings reflect actual evidence; timeout alone is not proof.')}</label>
        <p className="text-sm text-slate-600">{t('Biên bản chưa thay đổi tồn kho. Kết quả một phần hoặc chưa xác định cần điều tra thêm.','The report does not change inventory. Partial or unknown outcomes require further investigation.')}</p>
        <button type="submit" className={primary} disabled={!canSubmit||busy}>{t('Gửi biên bản xác minh','Submit verification report')}</button>
      </form>}
      {ticket.status === 'IN_PROGRESS' && ['SUCCESS','FAILED'].includes(command.status) && <button type="button" className={primary} disabled={busy} onClick={()=>void complete()}>{t('Hoàn thành xác minh','Complete verification')}</button>}
      {approved && <p className="text-sm text-green-700">{t('Biên bản đã được duyệt.','Report approved.')}</p>}
    </>}
    </>}
  </section>
}
