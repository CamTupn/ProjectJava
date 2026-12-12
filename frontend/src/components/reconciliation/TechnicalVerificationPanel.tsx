import { useEffect, useRef, useState } from 'react'
import { useAuth } from '../../auth/useAuth'
import { getApiErrorMessage } from '../../services/apiClient'
import { maintenanceService } from '../../services/maintenanceService'
import { technicalVerificationService as api, type Outcome, type RejectionReason, type VerificationReport } from '../../services/technicalVerificationService'
import type { DispenseCommand } from '../../types/dispenseApiTypes'
import type { MaintenanceTicket, MaintenanceLog } from '../../types/maintenanceApiTypes'
import type { ApiPage } from '../../types/monitoringApiTypes'
import { formatOrderDate } from '../../pages/admin/orders/orderUtils'
const reasons: RejectionReason[] = ['INSUFFICIENT_EVIDENCE','CONFLICTING_EVIDENCE','INCORRECT_REPORT','FURTHER_INVESTIGATION_REQUIRED']
const outcomes: Outcome[] = ['SUCCESS','FAILED','PARTIAL','UNKNOWN']
const button = 'rounded-lg border border-indigo-200 px-3 py-2 text-sm text-indigo-700 disabled:opacity-40'
const field = 'w-full rounded-lg border border-slate-300 bg-white p-2 text-sm'
function description(log: MaintenanceLog) { try { const value = JSON.parse(log.description ?? '{}').description; return typeof value === 'string' ? value : '' } catch { return '' } }
export default function TechnicalVerificationPanel({command, language, onChanged}: {command: DispenseCommand; language: 'vi' | 'en'; onChanged: () => void}) {
  const { user } = useAuth()
  const technician = user?.role === 'TECHNICIAN'
  const manager = !!user && ['PLATFORM_SUPER_ADMIN','BRAND_ADMIN','OPERATIONS_MANAGER'].includes(user.role)
  const actor = Number(user?.id)
  const t = (a: string,b: string) => language === 'vi' ? a : b
  const labels: Record<string,string> = {SUCCESS:t('Đã xịt đủ lượng','Full dispense'),FAILED:t('Chưa xịt','No dispense'),PARTIAL:t('Xịt một phần','Partial dispense'),UNKNOWN:t('Chưa xác định','Unknown'),PENDING:t('Chờ phê duyệt','Pending'),APPROVED:t('Đã duyệt','Approved'),REJECTED:t('Đã từ chối','Rejected'),INSUFFICIENT_EVIDENCE:t('Thiếu bằng chứng','Insufficient evidence'),CONFLICTING_EVIDENCE:t('Bằng chứng mâu thuẫn','Conflicting evidence'),INCORRECT_REPORT:t('Biên bản không chính xác','Incorrect report'),FURTHER_INVESTIGATION_REQUIRED:t('Cần xác minh thêm','Further investigation required')}
  const [page,setPage] = useState(0)
  const [revision,setRevision] = useState(0)
  const [reports,setReports] = useState<ApiPage<VerificationReport> | null>(null)
  const [tickets,setTickets] = useState<ApiPage<MaintenanceTicket> | null>(null)
  const [ticketPage,setTicketPage] = useState(0)
  const [ticket,setTicket] = useState(0)
  const [logPage,setLogPage] = useState(0)
  const [logs,setLogs] = useState<ApiPage<MaintenanceLog> | null>(null)
  const [logId,setLogId] = useState(0)
  const [outcome,setOutcome] = useState<Outcome>('UNKNOWN')
  const [amount,setAmount] = useState('')
  const [reason,setReason] = useState<RejectionReason>('INSUFFICIENT_EVIDENCE')
  const [error,setError] = useState('')
  const [ticketError,setTicketError] = useState('')
  const [logError,setLogError] = useState('')
  const [notice,setNotice] = useState('')
  const [busy,setBusy] = useState(false)
  const pending = useRef(false)
  const uncertain = command.status === 'UNCERTAIN'
  const canRequest = user?.role === 'BRAND_ADMIN' || user?.role === 'OPERATIONS_MANAGER'
  const [requestedTicket,setRequestedTicket] = useState<MaintenanceTicket | null>(null)
  async function requestVerification() {
    if (!canRequest || !uncertain || pending.current || busy) return
    if (!window.confirm(t('Tạo hoặc mở yêu cầu xác minh kết quả xịt? Không gửi lại lệnh xịt.','Create or retrieve verification request? No repeat dispense.'))) return
    await mutate(async () => { setRequestedTicket(await api.request(command.id)) }, false)
  }
  useEffect(() => {
    if (!manager && !technician) return
    const c = new AbortController()
    api.list(command.id,page,c.signal).then(v=>{if(!c.signal.aborted){setReports(v);setError('')}}).catch(e=>{if(!c.signal.aborted){setReports(null);setError(getApiErrorMessage(e))}})
    return ()=>c.abort()
  },[command.id,page,revision,manager,technician,actor])
  useEffect(()=>{
    if(!technician || !uncertain) return
    const c=new AbortController()
    maintenanceService.list({machineId:command.machineId,technicianId:actor,page:ticketPage,size:20},c.signal).then(v=>{if(!c.signal.aborted){setTickets(v);setTicketError('')}}).catch(e=>{if(!c.signal.aborted){setTickets(null);setTicketError(getApiErrorMessage(e))}})
    return ()=>c.abort()
  },[command.machineId,technician,uncertain,actor,ticketPage,revision])
  useEffect(()=>{
    if(!technician || !uncertain || !ticket) return
    const c=new AbortController()
    maintenanceService.getLogs(ticket,logPage,20,c.signal).then(v=>{if(!c.signal.aborted){setLogs(v);setLogError('')}}).catch(e=>{if(!c.signal.aborted){setLogs(null);setLogError(getApiErrorMessage(e))}})
    return ()=>c.abort()
  },[ticket,logPage,revision,technician,uncertain])
  const eligibleTickets = tickets?.content.filter(x=>x.machineId===command.machineId && x.assignedToUserId===actor && x.status!=='CANCELLED') ?? []
  const marker = `[DISPENSE #${command.id}]`
  const eligibleLogs = logs?.content.filter(x=>x.ticketId===ticket && x.performedByUserId===actor && x.action==='WORK_LOG' && x.createdAt >= command.createdAt && description(x).startsWith(marker) && description(x).slice(marker.length).trim().length>=10) ?? []
  const selected = eligibleLogs.find(x=>x.id===logId)
  const volume = outcome==='SUCCESS'?command.volumeMl:outcome==='FAILED'?0:outcome==='UNKNOWN'?null:Number(amount)
  const validVolume = outcome!=='PARTIAL' || (/^\d+(\.\d{1,2})?$/.test(amount) && Number(amount)>0 && Number(amount)<command.volumeMl)
  function refresh(){setReports(null);setTickets(null);setLogs(null);setLogId(0);setRevision(x=>x+1)}
  async function mutate(work:()=>Promise<unknown>, changed:boolean){
    if(pending.current || busy || !uncertain) return
    pending.current=true;setBusy(true);setNotice('')
    try { await work();setNotice(t('Đã ghi nhận yêu cầu thành công.','Request recorded successfully.'));refresh();if(changed)onChanged() }
    catch(e){setNotice(`${t('Không xác nhận được kết quả. Kiểm tra lại trước khi thử lại.','Result not confirmed. Check before retrying.')} ${getApiErrorMessage(e)}`);refresh();if(changed)onChanged()}
    finally{pending.current=false;setBusy(false)}
  }
  function submit(){if(!technician||!selected||!eligibleTickets.some(x=>x.id===ticket)||!validVolume||!reports)return;if(!window.confirm(t('Gửi biên bản dựa trên nhật ký đã chọn? Không thay đổi tồn kho.','Submit report using selected log? Inventory remains unchanged.')))return;void mutate(()=>api.submit(command.id,{maintenanceLogId:logId,outcome,actualVolumeMl:volume}),false)}
  const canApprove = (r: VerificationReport) => !!r.evidenceDescription && (['SUCCESS','FAILED'].includes(r.outcome) || (r.outcome==='UNKNOWN' && command.orderId!=null && (user?.role==='OPERATIONS_MANAGER'||user?.role==='PLATFORM_SUPER_ADMIN')))
  function decide(r:VerificationReport,decision:'APPROVE'|'REJECT'){
    if(!manager||r.status!=='PENDING'||r.technicianId===actor||!reports)return
    if(decision==='APPROVE'&&!canApprove(r))return
    if(!window.confirm(decision==='APPROVE'?(r.outcome==='UNKNOWN'?t('Chỉ thực hiện sau khi đã khôi phục khe an toàn. Hoàn toàn bộ tiền mô phỏng, giữ nguyên kết quả xịt chưa xác định và tồn kho. Xác nhận?', 'After safe slot recovery only: refund mock payment, keep dispense uncertain and inventory unchanged. Confirm?'):t('Phê duyệt bằng chứng này có thể cập nhật tồn kho. Không gửi lại lệnh xịt hoặc hoàn tiền.','Approval may update inventory. No repeat dispense or refund.')):t('Từ chối biên bản này?','Reject this report?')))return
    void mutate(()=>api.decide(command.id,r.reportId,{decision,...(decision==='REJECT'?{rejectionReason:reason}:{})}),true)
  }
  if(!manager&&!technician)return null
  return <section className="space-y-3 rounded-xl border border-indigo-200 bg-white p-4 text-sm">
    <div className="flex flex-wrap items-center justify-between gap-2"><h4 className="font-semibold text-indigo-900">{t('Xác minh kỹ thuật','Technical verification')} · #{command.id}</h4><button type="button" className={button} disabled={busy} onClick={refresh}>{t('Làm mới','Refresh')}</button></div>
    <p className="text-slate-500">{t('Chỉ dùng khi cần xác minh sự cố thiết bị. Không cần lập biên bản cho lỗi thanh toán.','Use only for device investigations, not payment issues.')}</p>
    {notice&&<p role="status" className="rounded bg-indigo-50 p-3">{notice}</p>}{error&&<p role="alert" className="text-red-700">{error}</p>}
    {canRequest && uncertain && <div className="space-y-2 rounded-lg bg-indigo-50 p-3">
      <h5 className="font-semibold">{t('Yêu cầu xác minh kết quả xịt','Request dispense verification')}</h5>
      <p>{t('Tạo yêu cầu kiểm tra cho lệnh này. Quản lý vận hành phân công kỹ thuật viên; không yêu cầu sửa chữa nếu chưa phát hiện lỗi.','Request investigation for this command. Operations assigns a technician; no repair required without a confirmed fault.')}</p>
      <button type="button" className="rounded-lg bg-indigo-600 px-4 py-2 text-white disabled:opacity-40" disabled={busy || !reports} onClick={() => void requestVerification()}>{t('Yêu cầu / xem phiếu xác minh','Request / retrieve verification ticket')}</button>
      {requestedTicket && <p role="status">{t('Phiếu xác minh','Verification ticket')} #{requestedTicket.id} · {requestedTicket.assignee?.fullName || t('Chưa phân công','Not assigned')} · <a className="underline text-indigo-700" href={`${user?.role==='OPERATIONS_MANAGER'?'/operations':'/tenant-admin'}/maintenance?detail=${requestedTicket.id}`}>{t('Mở phiếu','Open ticket')}</a></p>}
    </div>}
    {technician&&uncertain&&<div className="space-y-3 rounded-lg bg-slate-50 p-3">
      <h5 className="font-semibold">{t('Gửi biên bản xác minh','Submit verification report')}</h5>
      <p className="text-slate-600">{t('Ghi nhật ký công việc trong phiếu bảo trì được phân công, bắt đầu bằng','Add a work log to your assigned maintenance ticket, starting with')} <code>{marker}</code>. {t('Mô tả nguồn bằng chứng và kết quả kiểm tra.','Describe the evidence source and findings.')}</p>
      {ticketError&&<p role="alert" className="text-red-700">{ticketError}</p>}
      <label className="block">{t('Phiếu bảo trì','Maintenance ticket')}<select className={field} value={ticket} disabled={busy||!tickets} onChange={e=>{setTicket(Number(e.target.value));setLogPage(0);setLogs(null);setLogId(0);setLogError('')}}><option value={0}>{t('Chọn phiếu','Select ticket')}</option>{eligibleTickets.map(x=><option key={x.id} value={x.id}>#{x.id} · {x.title}</option>)}</select></label>
      {tickets&&tickets.totalPages>1&&<div className="flex gap-2 items-center"><button type="button" className={button} disabled={busy||ticketPage===0} onClick={()=>{setTicketPage(p=>p-1);setTickets(null);setTicket(0);setLogs(null);setLogId(0)}}>{t('Trước','Previous')}</button><span>{ticketPage+1}/{Math.max(1,tickets.totalPages)}</span><button type="button" className={button} disabled={busy||ticketPage+1>=tickets.totalPages} onClick={()=>{setTicketPage(p=>p+1);setTickets(null);setTicket(0);setLogs(null);setLogId(0)}}>{t('Sau','Next')}</button></div>}
      {tickets&&!eligibleTickets.length&&<p>{t('Không có phiếu phù hợp trên trang này.','No eligible ticket on this page.')}</p>}
      {ticket>0&&<><label className="block">{t('Nhật ký kiểm tra','Work log')}<select className={field} disabled={busy||!logs} value={logId} onChange={e=>setLogId(Number(e.target.value))}><option value={0}>{t('Chọn nhật ký','Select log')}</option>{eligibleLogs.map(x=><option key={x.id} value={x.id}>{description(x).slice(marker.length).trim().slice(0,100)} · {formatOrderDate(x.createdAt,language)} (#{x.id})</option>)}</select></label>{logError&&<p role="alert" className="text-red-700">{logError}</p>}{logs&&logs.totalPages>1&&<div className="flex gap-2 items-center"><button type="button" className={button} disabled={busy||logPage===0} onClick={()=>{setLogPage(p=>p-1);setLogs(null);setLogId(0)}}>{t('Trước','Previous')}</button><span>{logPage+1}/{Math.max(1,logs.totalPages)}</span><button type="button" className={button} disabled={busy||logPage+1>=logs.totalPages} onClick={()=>{setLogPage(p=>p+1);setLogs(null);setLogId(0)}}>{t('Sau','Next')}</button></div>}{logs&&!eligibleLogs.length&&<p>{t('Không có nhật ký phù hợp trên trang này.','No eligible work log on this page.')}</p>}</>}
      {selected&&<p className="whitespace-pre-wrap break-words rounded border bg-white p-3">{description(selected)}</p>}
      <label className="block">{t('Kết quả kiểm tra','Outcome')}<select className={field} value={outcome} disabled={busy} onChange={e=>{setOutcome(e.target.value as Outcome);setAmount('')}}>{outcomes.map(x=><option key={x} value={x}>{labels[x]}</option>)}</select></label>
      {outcome==='PARTIAL'?<label className="block">{t('Lượng thực tế (ml)','Actual volume (ml)')}<input className={field} type="number" min="0" max={command.volumeMl} step="0.01" value={amount} disabled={busy} onChange={e=>setAmount(e.target.value)}/></label>:<p>{t('Lượng xác minh','Verified volume')}: {volume==null?'—':`${volume} ml`}</p>}
      <button type="button" className="rounded-lg bg-indigo-600 px-4 py-2 text-white disabled:opacity-40" disabled={busy||!selected||!validVolume||!reports||!eligibleTickets.some(x=>x.id===ticket)} onClick={submit}>{t('Gửi biên bản','Submit report')}</button>
    </div>}
    <h5 className="font-semibold">{t('Danh sách biên bản','Verification reports')}</h5>
    {!reports&&!error&&<p>{t('Đang tải...','Loading...')}</p>}{reports?.content.length===0&&<p className="text-slate-500">{t('Chưa có biên bản','No reports yet')}</p>}
    {reports?.content.map(r=><article key={r.reportId} className="space-y-2 rounded-lg border border-slate-200 p-3"><div className="flex flex-wrap justify-between gap-2"><strong>#{r.reportId} · {labels[r.status]}</strong><span>{formatOrderDate(r.createdAt,language)}</span></div><p>{t('Kỹ thuật viên','Technician')}: {r.technicianName || (r.technicianId===actor ? user?.name : null) || `#${r.technicianId}`} · {t('Phiếu bảo trì','Maintenance ticket')}: {r.maintenanceTicketTitle || (r.maintenanceTicketId ? `#${r.maintenanceTicketId}` : '—')} · {t('Nhật ký','Log')} #{r.maintenanceLogId}</p><p>{labels[r.outcome]} · {r.actualVolumeMl==null?'—':`${r.actualVolumeMl} ml`}</p><p className="whitespace-pre-wrap break-words rounded bg-slate-50 p-3">{r.evidenceDescription??t('Không còn truy xuất được bằng chứng hợp lệ.','Eligible evidence is no longer available.')}</p>{r.reviewerId!=null&&<p>{t('Người duyệt','Reviewer')}: {r.reviewerName || (r.reviewerId===actor ? user?.name : null) || `#${r.reviewerId}`} · {formatOrderDate(r.decidedAt,language)} · {r.rejectionReason?labels[r.rejectionReason]:''}</p>}{manager&&uncertain&&r.status==='PENDING'&&r.technicianId!==actor&&<div className="space-y-2"><label className="block">{t('Lý do nếu từ chối','Reason if rejecting')}<select className={field} disabled={busy} value={reason} onChange={e=>setReason(e.target.value as RejectionReason)}>{reasons.map(x=><option key={x} value={x}>{labels[x]}</option>)}</select></label><div className="flex flex-wrap gap-2"><button type="button" className={button} disabled={busy} onClick={()=>decide(r,'REJECT')}>{t('Từ chối','Reject')}</button><button type="button" className="rounded-lg bg-indigo-600 px-3 py-2 text-white disabled:opacity-40" disabled={busy||!canApprove(r)} onClick={()=>decide(r,'APPROVE')}>{r.outcome==='UNKNOWN'?t('Duyệt và hoàn tiền hỗ trợ','Approve and refund'):t('Phê duyệt','Approve')}</button></div></div>}</article>)}
    {reports&&reports.totalPages>1&&<div className="flex items-center gap-2"><button type="button" className={button} disabled={busy||page===0} onClick={()=>{setReports(null);setPage(p=>p-1)}}>{t('Trước','Previous')}</button><span>{page+1}/{Math.max(1,reports.totalPages)}</span><button type="button" className={button} disabled={busy||page+1>=reports.totalPages} onClick={()=>{setReports(null);setPage(p=>p+1)}}>{t('Sau','Next')}</button></div>}
  </section>
}
