import TechnicalVerificationPanel from './TechnicalVerificationPanel'
import SlotRecoveryPanel from './SlotRecoveryPanel'
import { useEffect, useRef, useState } from 'react'
import { useAuth } from '../../auth/useAuth'
import { getApiErrorMessage } from '../../services/apiClient'
import { reconciliationService as api, type CommandContext, type OrderContext, type History, type Kind, type DispenseRequest, type Request } from '../../services/reconciliationService'
import { formatOrderDate } from '../../pages/admin/orders/orderUtils'

const managers = ['PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER']
type Props = { kind: Kind; id: number; language: 'vi' | 'en'; machineCode?: string | null; onChanged?: () => void }
type Choice = { key: string; label: string; body: Request | DispenseRequest; kind: Kind; id: number }
export default function ReconciliationPanel(props: Props) {
  const { user } = useAuth()
  const manager = !!user && managers.includes(user.role)
  if (!manager && !(user?.role === 'TECHNICIAN' && props.kind === 'DISPENSE_COMMAND')) return null
  return <Panel key={`${user?.id}-${user?.tenantId}-${user?.role}-${props.kind}-${props.id}`} {...props} manager={manager} canCloseMock={manager} canRecover={manager}/>
}
function Panel({kind, id, language, machineCode, onChanged, manager, canCloseMock, canRecover}: Props & {manager: boolean; canCloseMock: boolean; canRecover: boolean}) {
  const vi = language === 'vi'
  const t = (a: string, b: string) => vi ? a : b
  const statusLabel = (value: string) => ({
    REVIEW: t('Cần đối soát', 'Needs review'), UNCERTAIN: t('Chưa xác định', 'Uncertain'),
    SUCCESS: t('Thành công', 'Success'), FAILED: t('Thất bại', 'Failed'),
    DISPENSED: t('Hoàn thành', 'Completed'), PENDING_PAYMENT: t('Chờ thanh toán', 'Pending payment'),
    PAID: t('Đã thanh toán', 'Paid'), DISPENSING: t('Đang xịt', 'Dispensing'),
    EXPIRED: t('Hết hạn', 'Expired'), REFUNDED: t('Đã hoàn tiền', 'Refunded'),
    PENDING: t('Đang chờ', 'Pending'), SENT: t('Đã gửi', 'Sent'), ACKED: t('Đã tiếp nhận', 'Acknowledged'), ACKNOWLEDGED: t('Đã tiếp nhận', 'Acknowledged'),
    CANCELLED: t('Đã hủy', 'Cancelled'), MOCK: t('Mô phỏng', 'Mock'),
    RECONCILE_ORDER: t('Đối soát đơn hàng', 'Order reconciliation'),
    RECONCILE_DISPENSE: t('Đối soát lệnh xịt', 'Dispense reconciliation'),
    DEVICE_EVENT: t('Sự kiện thiết bị', 'Device event'), DISPENSE_EXECUTION: t('Kết quả thực thi', 'Execution'),
    PAYMENT: t('Thanh toán', 'Payment'), DEVICE_RESULT_VERIFIED: t('Đã xác minh kết quả thiết bị', 'Device result verified'),
    DISPENSE_FAILURE_VERIFIED: t('Đã xác minh xịt thất bại', 'Dispense failure verified'),
    INVENTORY_DISCREPANCY: t('Sai lệch tồn kho', 'Inventory discrepancy'),
    MOCK_REFUND_UNKNOWN_OUTCOME: t('Hoàn tiền hỗ trợ khi chưa xác định kết quả xịt', 'Goodwill refund for unknown dispense'),
    MOCK_REFUND_VERIFIED_FAILURE: t('Đã hoàn tiền mô phỏng', 'Mock refund recorded'),
    MOCK_PAYMENT_REVIEW_CLOSED: t('Đã kết thúc đối soát mô phỏng', 'Mock payment review closed'),
    PAYMENT_MISMATCH: t('Sai lệch thanh toán', 'Payment mismatch'), LATE_PAYMENT: t('Thanh toán muộn', 'Late payment'),
  } as Record<string, string>)[value] ?? value
  function snapshot(values: Record<string, unknown> | null) {
    const labels: Record<string, string> = {
      status: t('Trạng thái', 'Status'), orderStatus: t('Trạng thái đơn', 'Order status'),
      commandStatus: t('Trạng thái lệnh', 'Command status'), executionStatus: t('Kết quả thực thi', 'Execution status'),
      actualVolumeMl: t('Lượng xịt thực tế (ml)', 'Actual volume (ml)'), reasonCode: t('Lý do', 'Reason'),
      evidenceType: t('Loại bằng chứng', 'Evidence type'), evidenceId: t('Mã bằng chứng', 'Evidence ID'),
      inventoryChanged: t('Đã cập nhật tồn kho', 'Inventory changed'), orderId: t('Mã đơn', 'Order ID'),
      commandId: t('Mã lệnh', 'Command ID'), executionId: t('Mã thực thi', 'Execution ID'),
    }
    const entries = Object.entries(values ?? {})
    return entries.length ? <dl className="space-y-1">{entries.map(([key, value]) => <div key={key} className="flex flex-wrap justify-between gap-2"><dt className="text-slate-500">{labels[key] ?? key}</dt><dd className="break-all text-slate-800">{value == null ? '—' : typeof value === 'boolean' ? (value ? t('Có','Yes') : t('Không','No')) : typeof value === 'string' ? statusLabel(value) : typeof value === 'object' ? JSON.stringify(value) : String(value)}</dd></div>)}</dl> : <p className="text-slate-500">—</p>
  }
  const [open, setOpen] = useState(false)
  const [context, setContext] = useState<CommandContext | OrderContext | null>(null)
  const [history, setHistory] = useState<History | null>(null)
  const [page, setPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [historyError, setHistoryError] = useState('')
  const [selected, setSelected] = useState('')
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState('')
  const pending = useRef(false)
  useEffect(() => {
    if (!open) return
    const abort = new AbortController()
    const request = kind === 'ORDER' ? api.order(id, abort.signal) : api.command(id, abort.signal)
    request.then(value => { if (!abort.signal.aborted) { setContext(value); setError('') } })
      .catch(err => { if (!abort.signal.aborted) { setContext(null); setError(getApiErrorMessage(err)) } })
      .finally(() => { if (!abort.signal.aborted) setLoading(false) })
    return () => abort.abort()
  }, [open, kind, id, revision])
  useEffect(() => {
    if (!open) return
    const abort = new AbortController()
    api.history(kind, id, page, abort.signal).then(value => { if (!abort.signal.aborted) { setHistory(value); setHistoryError('') } })
      .catch(err => { if (!abort.signal.aborted) { setHistory(null); setHistoryError(getApiErrorMessage(err)) } })
    return () => abort.abort()
  }, [open, kind, id, page, revision])
  function reload() { setLoading(true); setContext(null); setHistory(null); setSelected(''); setError(''); setRevision(n => n + 1) }
  const order = context && 'order' in context ? context : null
  const command = context ? ('command' in context ? context : context.dispense) : null
  const waitingForDevice = command?.command.status === 'UNCERTAIN'
  // Poll stored evidence only: no MQTT dispatch, no status mutation.
  useEffect(() => {
    if (!open || !waitingForDevice || busy || loading || selected) return
    const abort = new AbortController()
    let timer: number
    const poll = async () => {
      try {
        const value = await (kind === 'ORDER' ? api.order(id, abort.signal) : api.command(id, abort.signal))
        if (!abort.signal.aborted && !pending.current) setContext(value)
      } catch { /* Keep previous evidence; manual refresh remains available. */ }
      if (!abort.signal.aborted) timer = window.setTimeout(() => void poll(), 10000)
    }
    timer = window.setTimeout(() => void poll(), 10000)
    return () => { abort.abort(); window.clearTimeout(timer) }
  }, [open, waitingForDevice, busy, loading, selected, kind, id, revision])
  const incident = order?.incident
  const incidentLabels: Record<string, [string, string, string, string]> = {
    NOT_IN_REVIEW: ['Đơn không cần đối soát', 'Order does not need review', 'Xem tiến trình giao dịch.', 'View transaction history.'],
    PAYMENT_UNVERIFIED: ['Chưa xác minh được thanh toán', 'Payment not verified', 'Kiểm tra giao dịch; chưa cần bảo trì.', 'Check payment records; maintenance is not required yet.'],
    PAYMENT_MISMATCH: ['Thanh toán sai số tiền hoặc tiền tệ', 'Payment amount or currency mismatch', 'Kiểm tra giao dịch thanh toán.', 'Review payment records.'],
    LATE_PAYMENT: ['Thanh toán sau thời hạn', 'Payment after expiry', 'Kiểm tra khoản tiền đã nhận. Không phát lệnh xịt mới; chưa tích hợp hoàn tiền thật.', 'Review received funds. Do not dispatch; real refunds are not integrated.'],
    NO_COMMAND: ['Không tìm thấy lệnh xịt', 'No dispense command found', 'Kiểm tra quá trình tạo lệnh và thanh toán. Chưa thể kết luận máy chưa xịt chỉ từ dữ liệu thiếu.', 'Review dispatch and payment. A missing record alone does not prove no dispense.'],
    COMMAND_CANCELLED: ['Lệnh xịt đã hủy', 'Dispense command cancelled', 'Xác minh thời điểm và nguyên nhân hủy trước khi xử lý thanh toán.', 'Verify cancellation timing and cause before payment handling.'],
    COMMAND_IN_PROGRESS: ['Lệnh chưa có kết quả cuối', 'Command has no final result', 'Kiểm tra dữ liệu thực thi mới nhất; không gửi lại lệnh.', 'Refresh execution data; do not resend.'],
    DEVICE_RESULT_UNKNOWN: ['Chưa xác định kết quả xịt', 'Dispense outcome unknown', 'Kiểm tra bằng chứng đã nhận. Chỉ yêu cầu kỹ thuật viên khi cần kiểm tra thiết bị thực tế.', 'Check received evidence. Involve a technician only for actual device investigation.'],
    EVIDENCE_INCONSISTENT: ['Bằng chứng chưa nhất quán', 'Evidence inconsistent', 'Kiểm tra dữ liệu hệ thống; không chốt đơn khi còn mâu thuẫn.', 'Investigate data; do not close while evidence conflicts.'],
    VERIFIED_FAILURE: ['Đã xác minh xịt thất bại', 'Dispense failure verified', 'Chuyển xử lý thanh toán; chưa tích hợp hoàn tiền thật.', 'Handle payment; real refunds are not integrated.'],
    VERIFIED_SUCCESS: ['Có kết quả xịt thành công phù hợp', 'Matching successful execution', 'Có thể yêu cầu hệ thống đồng bộ đơn và tồn kho. Backend kiểm tra lại trước khi ghi.', 'Request order and inventory synchronization. Server revalidates before writing.'],
  }
  const incidentText = incident ? incidentLabels[incident.code] : undefined
  const choices: Choice[] = []
  const canAct = manager && (kind === 'DISPENSE_COMMAND' || ['REVIEW','FAILED'].includes(order?.order.status ?? ''))
  if (canAct && kind === 'DISPENSE_COMMAND' && command && ['UNCERTAIN','SUCCESS','FAILED'].includes(command.command.status)) {
    const c = command.command
    const evidence = [...command.deviceEvidence.map(e => ({...e, type: 'DEVICE_EVENT' as const})), ...(command.execution ? [{id: command.execution.id, outcome: command.execution.executionStatus, actualVolumeMl: command.execution.volumeDispensedMl ?? null, type: 'DISPENSE_EXECUTION' as const}] : [])]
    for (const e of evidence) {
      if (e.outcome !== 'SUCCESS' && e.outcome !== 'FAILED') continue
      if (e.actualVolumeMl == null || !Number.isFinite(e.actualVolumeMl) || c.volumeMl <= 0 || (e.outcome === 'SUCCESS' ? e.actualVolumeMl !== c.volumeMl : e.actualVolumeMl !== 0)) continue
      if (c.status !== 'UNCERTAIN' && (c.status !== e.outcome || command.execution?.executionStatus !== e.outcome)) continue
      if (command.execution && command.execution.executionStatus !== 'UNCERTAIN' && command.execution.executionStatus !== e.outcome) continue
      const reasonCode = e.outcome === 'SUCCESS' ? 'DEVICE_RESULT_VERIFIED' : 'DISPENSE_FAILURE_VERIFIED'
      choices.push({key: `disp-${e.type}-${e.id}`, label: `${t('Đối soát lệnh xịt', 'Reconcile dispense')} · ${statusLabel(e.outcome)} · ${statusLabel(e.type)} #${e.id} · ${e.actualVolumeMl} ml`, kind: 'DISPENSE_COMMAND', id: c.id, body: { evidenceType: e.type, evidenceId: e.id, reasonCode, outcome: e.outcome, actualVolumeMl: e.actualVolumeMl }})

    }
  }
  if (canAct && order && incident?.canSynchronize && incident.code === 'VERIFIED_SUCCESS' && incident.executionId != null) {
    choices.push({ key: 'sync-order', label: t('Đồng bộ đơn hàng và tồn kho', 'Synchronize order and inventory'), kind: 'ORDER', id, body: { evidenceType: 'DISPENSE_EXECUTION', evidenceId: incident.executionId, reasonCode: 'DEVICE_RESULT_VERIFIED' } })
  }
  const mockFailure = order && incident?.code === 'VERIFIED_FAILURE' && command?.execution &&
    order.payments.every(p => p.provider === 'MOCK' && !['PENDING', 'REFUNDED'].includes(p.status)) &&
    order.payments.filter(p => p.status === 'SUCCESS').length === 1
  if (canAct && canCloseMock && mockFailure && command?.execution) {
    choices.push({key: 'close-mock', label: t('Hoàn tiền mô phỏng', 'Simulate refund'), kind: 'ORDER', id,
      body: {evidenceType: 'DISPENSE_EXECUTION', evidenceId: command.execution.id, reasonCode: 'MOCK_REFUND_VERIFIED_FAILURE'}})
  }
  const choice = choices.find(c => c.key === selected)
  async function submit(action = choice) {
    if (!action || !canAct || pending.current || loading) return
    if (!window.confirm(action.key === 'close-mock' ? t('Xác nhận hoàn toàn bộ tiền mô phỏng? Không chuyển tiền thật, không xịt lại và không trừ tồn kho.', 'Record full mock refund? No real transfer, repeat dispense or stock deduction.') : t('Xác nhận gửi yêu cầu đối soát? Backend sẽ kiểm tra lại bằng chứng. Không gửi thêm lệnh xịt hoặc hoàn tiền.', 'Submit reconciliation? The server revalidates evidence. No repeat dispense or refund.'))) return
    pending.current = true; setBusy(true); setError(''); setResult('')
    try {
      const r = await api.reconcile(action.kind, action.id, action.body)
      setResult(r.disposition === 'MOCK_REFUNDED' ? t('Đã ghi nhận hoàn tiền mô phỏng. Không chuyển tiền thật.', 'Mock refund recorded. No real money transferred.') : r.disposition === 'PAYMENT_REVIEW_REQUIRED' ? t('Vẫn cần đối soát thanh toán. Chưa hoàn tiền.', 'Payment review still required. No refund issued.') : `${t('Backend đã xử lý', 'Server processed')}: ${statusLabel(r.status)}. ${r.inventoryChanged ? t('Đã cập nhật tồn kho.', 'Inventory updated.') : t('Không phát sinh thay đổi tồn kho.', 'No inventory change.')} ${r.slotHasUnreconciledCommands === true ? t('Khe còn lệnh chưa đối soát.', 'Slot still has unreconciled commands.') : ''}`)
      reload(); onChanged?.()
    } catch (err) { reload(); setResult(`${t('Không xác nhận được kết quả. Kiểm tra dữ liệu mới trước khi thử lại.', 'Result not confirmed. Review refreshed data before retrying.')} ${getApiErrorMessage(err)}`) }
    finally { pending.current = false; setBusy(false) }
  }
  const button = 'rounded-lg border border-indigo-200 px-3 py-2 text-sm font-medium text-indigo-700 disabled:opacity-40'
  return <section className="space-y-4 rounded-xl border border-indigo-200 bg-white p-4">
    <div className="flex flex-wrap items-center justify-between gap-2"><h3 className="font-semibold text-indigo-900">{t('Xử lý sự cố', 'Resolve issue')}</h3><button type="button" className={button} disabled={busy} onClick={() => { if (!open) reload(); setOpen(!open) }}>{open ? t('Thu gọn','Collapse') : t('Xem hướng xử lý','View next steps')}</button></div>
    {open && <>
      <div className="flex items-center justify-between gap-2"><p className="text-xs text-slate-500">{manager ? t('Chỉ xác nhận dựa trên bằng chứng hệ thống.', 'Confirm only using system evidence.') : t('Chỉ xem – không có quyền xác nhận.', 'Read only – confirmation not permitted.')}</p><button type="button" className={button} disabled={busy || loading} onClick={reload}>{t('Kiểm tra dữ liệu','Check data')}</button></div>
      {waitingForDevice && <p className="text-xs text-slate-500">{t('Tự kiểm tra bằng chứng đã nhận mỗi 10 giây khi cửa sổ mở. Không gửi lại lệnh xịt.','Checks received evidence every 10 seconds while open. Never resends the dispense command.')}</p>}
      {result && <p role="status" className="rounded-lg bg-indigo-50 p-3 text-sm">{result}</p>}
      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
      {loading && <p className="text-sm">{t('Đang tải...','Loading...')}</p>}
      {context && !loading && <div className="rounded-xl border border-indigo-100 bg-indigo-50 p-4 text-sm space-y-2">
        <h4 className="font-semibold text-indigo-950">{incidentText ? t(incidentText[0], incidentText[1]) : t('Hướng xử lý','Recommended next step')}</h4>
        {order && <p className="font-medium">{order.order.productName} · {order.order.machineCode ?? `#${order.order.machineId}`} · {order.order.locationName ?? '—'}</p>}
        <p>{incidentText ? t(incidentText[2], incidentText[3]) : order && !command ? t('Kiểm tra giao dịch và việc tạo lệnh xịt trước. Không cần tạo phiếu bảo trì nếu chưa phát hiện lỗi thiết bị.','Check payment and dispatch first. Maintenance is unnecessary without a device issue.') : command?.command.status === 'UNCERTAIN' ? t('Chưa xác nhận được kết quả xịt. Làm mới để kiểm tra bằng chứng đã nhận; chỉ yêu cầu kỹ thuật viên khi cần kiểm tra thiết bị.','Dispense outcome unknown. Refresh received evidence; involve a technician only if device investigation is necessary.') : t('Kiểm tra kết quả thực thi và đồng bộ đơn hàng nếu cần.','Check execution and synchronize the order if needed.')}</p>
        <p className="text-slate-600">{t('Không phát lại lệnh xịt. Chưa tích hợp hoàn tiền thật.','Do not resend dispense commands. Real refunds are not integrated.')}</p>
      </div>}
      {order && <div className="space-y-2 rounded-lg bg-slate-50 p-3 text-sm"><h4 className="font-medium">{t('Thanh toán liên quan (gồm thử nghiệm; không phải doanh thu)', 'Related payments (including tests; not revenue)')}</h4><p>{t('Trạng thái đơn','Order status')}: {statusLabel(order.order.status)}</p>{order.payments.map(p => <p key={p.id}>#{p.id} · {statusLabel(p.provider)} · {statusLabel(p.status)} · {new Intl.NumberFormat(vi ? 'vi-VN' : 'en-US').format(p.amount)} {p.currency === 'VND' ? 'đ' : p.currency} · {formatOrderDate(p.paidAt, language)}</p>)}{!order.payments.length && <p>{t('Chưa có giao dịch','No payments')}</p>}<p className="text-amber-800">{mockFailure ? t('Đã xác minh chưa xịt. Có thể ghi nhận hoàn toàn bộ tiền mô phỏng, giữ mã giao dịch gốc.', 'Verified zero dispense. Record full mock refund and preserve the original payment reference.') : t('Thanh toán sai lệch hoặc cần hoàn tiền phải tiếp tục xác minh; chưa tích hợp hoàn tiền thật.', 'Payment discrepancies or refunds require further review; real refunds are not integrated.')}</p></div>}
      {command && <div className="space-y-2 text-sm"><h4 className="font-medium">{t('Lệnh xịt','Dispense command')} #{command.command.id} · {statusLabel(command.command.status)}</h4><p>{t('Máy','Machine')} {order?.order.machineCode ?? machineCode ?? `#${command.command.machineId}`} · {t('Khe','Slot')} {command.command.slotNumber ?? command.command.slotId} · {command.command.volumeMl} ml</p>{command.execution && <p>{t('Kết quả thực thi','Execution')} #{command.execution.id} · {statusLabel(command.execution.executionStatus)} · {command.execution.volumeDispensedMl ?? '—'} ml</p>}<h4 className="font-medium">{t('Bằng chứng thiết bị','Device evidence')}</h4>{command.deviceEvidence.map(e => <div key={e.id} className="rounded-lg border p-2">#{e.id} · {statusLabel(e.outcome)} · {e.actualVolumeMl ?? t('Thiếu lượng xịt','Missing volume')}{e.actualVolumeMl != null && ' ml'} · {formatOrderDate(e.occurredAt, language)}</div>)}{!command.deviceEvidence.length && <p>{t('Không có sự kiện phù hợp','No matching events')}</p>}{command.moreDeviceEvidence && <p>{t('API chỉ trả 50 sự kiện gần nhất.', 'API returns only the latest 50 events.')}</p>}</div>}
      {order && !command && !incidentText && <p className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">{t('Không có lệnh xịt liên quan trong dữ liệu đối soát. Cần kiểm tra quy trình tạo lệnh và thanh toán; chưa thể chốt đơn.', 'No associated dispense command in reconciliation data. Review dispatch and payment before resolving the order.')}</p>}
      {canAct && context && !loading && !incidentText && choices.length === 0 && <div role="status" className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900"><h4 className="font-semibold">{t('Chưa có thao tác đối soát khả dụng', 'No eligible reconciliation action')}</h4><p className="mt-1">{command?.command.status === 'UNCERTAIN' ? t('Chưa có bằng chứng đủ điều kiện xác nhận kết quả xịt. Giữ nguyên trạng thái và không mở khóa khe. Cần xác minh thiết bị và làm mới bằng chứng.', 'No eligible evidence to confirm dispensing. Keep the status and slot restrictions unchanged. Verify the device and refresh evidence.') : t('Dữ liệu hiện tại chưa đủ điều kiện xử lý tự động hoặc thủ công qua API này. Không thay đổi trạng thái.', 'Current data does not qualify for an action through this API. Status remains unchanged.')}</p></div>}
      {canAct && order && !loading && choices.length === 1 && <button type="button" className="rounded-lg bg-indigo-600 px-4 py-2 text-sm text-white disabled:opacity-40" disabled={busy} onClick={() => void submit(choices[0])}>{busy ? t('Đang xử lý...','Submitting...') : choices[0].label}</button>}
      {canAct && !order && context && !loading && choices.length > 0 && <div className="space-y-2 rounded-lg bg-slate-50 p-3"><label className="block text-sm font-medium" htmlFor={`rec-choice-${kind}-${id}`}>{t('Thao tác dựa trên bằng chứng','Evidence-based action')}</label><select id={`rec-choice-${kind}-${id}`} className="w-full rounded-lg border bg-white p-2 text-sm" value={selected} disabled={busy} onChange={e => setSelected(e.target.value)}><option value="">{t('Chọn bằng chứng và thao tác','Select evidence and action')}</option>{choices.map(c => <option key={c.key} value={c.key}>{c.label}</option>)}</select><button type="button" className="rounded-lg bg-indigo-600 px-4 py-2 text-sm text-white disabled:opacity-40" disabled={!choice || busy || loading} onClick={() => void submit()}>{busy ? t('Đang xử lý...','Submitting...') : t('Xác nhận đối soát','Confirm reconciliation')}</button></div>}
      {canRecover && waitingForDevice && command && <SlotRecoveryPanel key={command.command.id} id={command.command.id} language={language} onChanged={onChanged}/>}
      {command && (!order || command.command.status === 'UNCERTAIN') && <details className="rounded-xl border border-slate-200 p-3" open={command.command.status === 'UNCERTAIN' || !manager || undefined}><summary className="cursor-pointer font-medium text-indigo-800">{t('Xác minh kết quả xịt','Verify dispense outcome')}</summary><div className="mt-3"><TechnicalVerificationPanel key={command.command.id} command={command.command} language={language} onChanged={() => { reload(); onChanged?.() }}/></div></details>}
      <details className="space-y-2 border-t pt-3"><summary className="cursor-pointer font-medium">{t('Lịch sử đối soát','Reconciliation history')}</summary>{historyError && <p role="alert" className="text-sm text-red-700">{historyError}</p>}{history?.content.map(a => <div key={a.id} className="rounded-lg border p-3 text-xs"><p className="font-semibold">#{a.id} · {statusLabel(a.action)} · {formatOrderDate(a.createdAt, language)}</p><p>{t('Người xử lý','Actor')} #{a.actorUserId ?? '—'}</p><div className="mt-2 grid gap-2 sm:grid-cols-2"><div className="rounded bg-slate-50 p-2"><p className="mb-1 font-medium">{t('Trước','Before')}</p>{snapshot(a.oldValues)}</div><div className="rounded bg-slate-50 p-2"><p className="mb-1 font-medium">{t('Sau','After')}</p>{snapshot(a.newValues)}</div></div></div>)}{history && !history.content.length && <p className="text-sm text-slate-500">{t('Chưa có lịch sử','No history')}</p>}{history && history.totalPages > 1 && <div className="flex items-center gap-3"><button type="button" className={button} disabled={page === 0 || busy} onClick={() => {setHistory(null); setPage(p => p - 1)}}>{t('Trước','Previous')}</button><span className="text-xs">{page + 1}/{Math.max(1, history.totalPages)}</span><button type="button" className={button} disabled={page + 1 >= history.totalPages || busy} onClick={() => {setHistory(null); setPage(p => p + 1)}}>{t('Sau','Next')}</button></div>}</details>
    </>}
  </section>
}
