import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, ArrowRight, CheckCircle2, Clock3, CreditCard, Droplets, LoaderCircle, Search, ShieldCheck, Sparkles, TriangleAlert, WifiOff } from 'lucide-react'
import { LanguageSwitcher } from '../../kiosk/language'
import { useKioskLanguage } from '../../kiosk/useKioskLanguage'
import { kioskService, configured, machineId, readSession, saveSession, clearSession, expiryMs } from '../../services/kioskService'
import type { KioskProduct, KioskOrder, KioskPayment } from '../../services/kioskService'
import axios from 'axios'

const primary = 'inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl bg-[#332346] px-6 py-3.5 font-semibold text-white transition hover:bg-[#51376a] focus-visible:outline-2 focus-visible:outline-purple-600 disabled:cursor-not-allowed disabled:opacity-40'
const secondary = 'inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl border border-purple-200 bg-white px-5 py-3 font-semibold text-purple-800 hover:bg-purple-50 disabled:opacity-40'
const panel = 'rounded-3xl border border-purple-100 bg-white shadow-sm'
const terminal = ['DISPENSED', 'FAILED', 'EXPIRED', 'REFUNDED', 'REVIEW']
const attemptKey = `scentstation-kiosk-create-uncertain-${machineId}`
const legacyAttemptKey = 'scentstation-kiosk-create-uncertain'
const money = (value: number, currency: string, en: boolean) => new Intl.NumberFormat(en ? 'en-US' : 'vi-VN', { style: 'currency', currency }).format(value)
const colors = ['from-pink-100 to-rose-200', 'from-amber-100 to-orange-200', 'from-cyan-100 to-blue-200', 'from-purple-100 to-violet-200', 'from-yellow-100 to-amber-200']
const categories = ['All', 'Floral', 'Fresh', 'Woody', 'Sweet', 'Other'] as const
type Family = typeof categories[number]
function family(p: KioskProduct): Family {
  const words = `${p.name} ${p.fragranceNotes ?? ''}`.toLowerCase()
  if (/rose|jasmine|floral|hoa hồng|nhài|peony|lavender/.test(words)) return 'Floral'
  if (/citrus|lemon|ocean|marine|sea salt|bergamot|fresh|chanh|cam quýt|biển/.test(words)) return 'Fresh'
  if (/wood|oud|sandal|gỗ|trầm/.test(words)) return 'Woody'
  if (/vanilla|caramel|gourmand|vani|sweet/.test(words)) return 'Sweet'
  return 'Other'
}
const familyVi: Record<Family, string> = { All: 'Tất cả', Floral: 'Hương hoa', Fresh: 'Tươi mát', Woody: 'Hương gỗ', Sweet: 'Hương ngọt', Other: 'Khác' }
function message(error: unknown, en: boolean) {
  if (axios.isAxiosError(error)) {
    const msg = String(error.response?.data?.message ?? '')
    if (/offline|not operational/i.test(msg)) return en ? 'This machine is temporarily unavailable. Please try again later.' : 'Máy đang tạm ngừng phục vụ. Vui lòng thử lại sau.'
    if (/expired/i.test(msg)) return en ? 'This payment session has expired. Do not transfer money.' : 'Đã hết thời gian thanh toán. Vui lòng không chuyển tiền.'
    if (error.response?.status === 409) return en ? 'This selection or payment is no longer available. Check the latest status.' : 'Sản phẩm hoặc phiên thanh toán không còn khả dụng. Vui lòng kiểm tra lại.'
    if (error.response?.status === 404) return en ? 'This session or service is unavailable.' : 'Phiên giao dịch hoặc dịch vụ không còn khả dụng.'
  }
  return en ? 'Connection interrupted. Check the latest status before trying again.' : 'Kết nối bị gián đoạn. Hãy kiểm tra trạng thái trước khi thử lại.'
}
function ProductArt({ product, large = false }: { product: KioskProduct; large?: boolean }) {
  const [failed, setFailed] = useState(false)
  const color = colors[(product.slotNumber - 1 + colors.length) % colors.length] || colors[0]
  return <div className={`relative flex items-center justify-center overflow-hidden bg-gradient-to-br ${color} ${large ? 'min-h-64 rounded-3xl md:min-h-96' : 'h-52'}`}>
    {product.imageUrl && /^https?:\/\//i.test(product.imageUrl) && !failed ? <img onError={() => setFailed(true)} src={product.imageUrl} alt={product.name} className="absolute inset-0 h-full w-full object-cover"/> : <><div className="absolute h-40 w-40 rounded-full bg-white/25 blur-2xl"/><Droplets size={large ? 110 : 76} strokeWidth={1} className="relative text-purple-700/45"/></>}
  </div>
}
export default function LiveKioskPage({ mode }: { mode: 'catalog' | 'detail' | 'order' }) {
  const { id } = useParams()
  const navigate = useNavigate()
  const { language, changeLanguage, isEnglish: en } = useKioskLanguage()
  const t = (vi: string, eng: string) => en ? eng : vi
  const [products, setProducts] = useState<KioskProduct[] | null>(null)
  const [order, setOrder] = useState<KioskOrder | null>(null)
  const [payments, setPayments] = useState<KioskPayment[]>([])
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [revision, setRevision] = useState(0)
  const [now, setNow] = useState(() => Date.now())
  const [search, setSearch] = useState('')
  const [category, setCategory] = useState<Family>('All')
  const [demo, setDemo] = useState<boolean | null>(null)
  const [uncertain, setUncertain] = useState(() => sessionStorage.getItem(attemptKey) === '1' || sessionStorage.getItem(legacyAttemptKey) === '1')
  const locked = useRef(false)
  const [session, setSession] = useState(readSession)

  useEffect(() => {
    // Re-query authoritative server state after a background tab becomes visible.
    // This never creates an order, retries payment, or sends another dispense command.
    const onVisible = () => {
      if (document.visibilityState === 'visible') {
        setNow(Date.now())
        setRevision(n => n + 1)
      }
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => document.removeEventListener('visibilitychange', onVisible)
  }, [])

  useEffect(() => {
    if (!configured) return
    const c = new AbortController()
    kioskService.demoEnabled(c.signal).then(value => { if (!c.signal.aborted) setDemo(value) }).catch(() => { if (!c.signal.aborted) setDemo(false) })
    return () => c.abort()
  }, [revision])
  useEffect(() => {
    if (!configured || mode === 'order') return
    const c = new AbortController()
    let timer: ReturnType<typeof setTimeout>
    async function poll() {
      try { const data = await kioskService.products(c.signal); if (!c.signal.aborted) { setProducts(data); setError('') } }
      catch (e) { if (!c.signal.aborted) { setProducts(null); setError(message(e, en)) } }
      finally { if (!c.signal.aborted) timer = setTimeout(poll, 15000) }
    }
    void poll()
    return () => { c.abort(); clearTimeout(timer) }
  }, [mode, revision, en])
  useEffect(() => {
    if (mode === 'order' || !session || busy) return
    const c = new AbortController()
    let timer: ReturnType<typeof setTimeout>
    async function check() {
      try {
        if (!session) return
        const current = await kioskService.order(session, c.signal)
        if (!c.signal.aborted && current.status === 'EXPIRED') {
          clearSession(); setSession(null); setOrder(null); setPayments([])
        }
      } catch { /* Preserve the session when the server cannot confirm expiration. */ }
      finally { if (!c.signal.aborted) timer = setTimeout(check, 15000) }
    }
    void check()
    return () => { c.abort(); clearTimeout(timer) }
  }, [mode, session, busy])
  useEffect(() => {
    if (mode !== 'order' || !session || String(session.id) !== id) return
    const c = new AbortController()
    let timer: ReturnType<typeof setTimeout>
    async function poll() {
      if (!session) return
      try {
        const data = await kioskService.order(session, c.signal)
        if (c.signal.aborted) return
        const list = await kioskService.payments(session, c.signal)
        if (!c.signal.aborted) { setOrder(data); setPayments(list); setError('') }
      } catch (e) { if (!c.signal.aborted) setError(message(e, en)) }
      finally { if (!c.signal.aborted) timer = setTimeout(poll, 2000) }
    }
    void poll()
    return () => { c.abort(); clearTimeout(timer) }
  }, [mode, session, id, revision, en])
  useEffect(() => {
    if (mode !== 'order') return
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [mode])

  const selected = products?.find(p => String(p.slotId) === id)
  const filtered = products?.filter(p => (category === 'All' || family(p) === category) && `${p.name} ${p.fragranceNotes ?? ''} ${p.description ?? ''}`.toLowerCase().includes(search.trim().toLowerCase())) ?? []
  const remaining = order ? Math.max(0, Math.ceil((expiryMs(order.expiresAt) - now) / 1000)) : 0
  const paid = payments.some(p => p.status === 'SUCCESS')
  const effectiveStatus = order?.status === 'PENDING_PAYMENT' && paid ? 'PAID' : order?.status
  const expired = effectiveStatus === 'EXPIRED' || (effectiveStatus === 'PENDING_PAYMENT' && remaining === 0)
  const canPay = demo === true && effectiveStatus === 'PENDING_PAYMENT' && !expired && Number.isFinite(remaining) && remaining > 0 && !error && !busy
  const resume = () => { if (session) navigate(`/kiosk/payment/${session.id}`) }
  const refresh = () => setRevision(n => n + 1)

  async function create() {
    if (!selected?.available || demo !== true || locked.current || session || uncertain || error) return
    locked.current = true; setBusy(true); setError('')
    sessionStorage.setItem(attemptKey, '1'); setUncertain(true)
    try {
      const result = await kioskService.create(selected)
      saveSession(result); sessionStorage.removeItem(attemptKey); setUncertain(false)
      setSession(readSession()); navigate(`/kiosk/payment/${result.id}`)
    } catch (e) {
      if (axios.isAxiosError(e) && [400, 404, 409, 422].includes(e.response?.status ?? 0)) { sessionStorage.removeItem(attemptKey); setUncertain(false) }
      setError(message(e, en))
    } finally { locked.current = false; setBusy(false) }
  }
  async function payment() {
    if (!session || locked.current || !canPay) return
    locked.current = true; setBusy(true); setError('')
    try {
      const result = await kioskService.simulatePayment(session)
      setPayments(old => [...old.filter(p => p.id !== result.id), result])
    } catch (e) { setError(message(e, en)) }
    finally { locked.current = false; setBusy(false); refresh() }
  }
  function finish() { clearSession(); setSession(null); setOrder(null); setPayments([]); navigate('/kiosk/fragrances') }
  const statusText: Record<string, string> = {
    PENDING_PAYMENT: t('Chờ thanh toán', 'Waiting for payment'), PAID: t('Đang chuẩn bị nước hoa', 'Preparing your fragrance'),
    DISPENSING: t('Đang xịt nước hoa', 'Dispensing fragrance'), DISPENSED: t('Trải nghiệm thành công!', 'Enjoy your fragrance!'),
    FAILED: t('Chưa hoàn thành lượt xịt', 'Dispense unsuccessful'), EXPIRED: t('Đơn hàng đã hết hạn thanh toán', 'Payment session expired'),
    REFUNDED: t('Giao dịch đã được ghi nhận hoàn lại', 'Refund recorded'), REVIEW: t('Chưa xác nhận kết quả xịt', 'Dispense outcome not confirmed'),
  }
  const finished = effectiveStatus != null && terminal.includes(effectiveStatus)
  const working = effectiveStatus === 'PAID' || effectiveStatus === 'DISPENSING'
  const success = effectiveStatus === 'DISPENSED'
  const refund = effectiveStatus === 'REFUNDED'
  const step = mode === 'catalog' ? 0 : mode === 'detail' ? 0 : finished ? 3 : working ? 2 : 1
  const machineCode = import.meta.env.VITE_KIOSK_MACHINE_CODE || `#${machineId}`

  return <div className="flex min-h-screen flex-col bg-[#faf7f9] text-[#30253b]">
    <header className="border-b border-purple-100 bg-white"><div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-5 py-4 md:px-8 md:py-5">
      <Link to={mode === 'catalog' ? '/kiosk' : '/kiosk/fragrances'} className="flex min-h-10 items-center gap-2 text-sm font-medium text-purple-700"><ArrowLeft size={18}/>{t('Quay lại', 'Back')}</Link>
      <Link to="/kiosk" className="flex items-center gap-2 text-xl font-bold md:text-2xl"><Sparkles size={25} className="text-purple-600"/>ScentStation</Link>
      <LanguageSwitcher language={language} onChange={changeLanguage}/>
    </div></header>
    <main className="mx-auto w-full max-w-7xl flex-1 px-5 pb-14 pt-5 md:px-8">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2 text-xs font-medium text-slate-500"><span className="flex items-center gap-2"><ShieldCheck size={16}/>{t('Máy', 'Machine')} {configured ? machineCode : '—'}</span><span className="rounded-full bg-amber-50 px-3 py-1.5 text-amber-900">{t('Thử nghiệm · Không chuyển tiền thật', 'Demo · No real payment')}</span></div>
      {!configured ? <div role="alert" className={`${panel} p-10 text-center`}><TriangleAlert className="mx-auto mb-4 text-amber-600" size={40}/><h1 className="text-2xl font-semibold">{t('Máy chưa được cấu hình', 'Machine not configured')}</h1><p className="mt-2 text-slate-500">{t('Vui lòng liên hệ nhân viên hỗ trợ.', 'Please contact support.')}</p></div> : <>
      {mode !== 'catalog' && <div className="mx-auto mb-7 flex max-w-3xl items-center justify-between gap-2">{[t('Chọn hương','Choose'),t('Thanh toán','Payment'),t('Trải nghiệm','Dispense'),t('Kết quả','Result')].map((label,i) => <div key={label} className="flex flex-1 flex-col items-center gap-2 text-center text-xs md:text-sm"><span className={`flex h-9 w-9 items-center justify-center rounded-full font-semibold ${i <= step ? 'bg-[#332346] text-white' : 'border border-purple-100 bg-white text-slate-400'}`}>{(i === 0 && step > 0 || i === 1 && paid && step > 1 || i === 2 && effectiveStatus === 'DISPENSED') ? <CheckCircle2 size={18}/> : i+1}</span><span className={i <= step ? 'font-semibold text-purple-900' : 'text-slate-400'}>{label}</span></div>)}</div>}
      {error && <div role="alert" className="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-rose-100 bg-rose-50 p-4 text-sm text-rose-900"><span className="flex items-center gap-2"><WifiOff size={20}/>{error}</span><button className={secondary} onClick={refresh}>{t('Kiểm tra lại','Check again')}</button></div>}
      {uncertain && !session && <div role="alert" className="mb-5 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">{t('Chưa xác nhận được yêu cầu tạo đơn trước. Vui lòng nhờ nhân viên kiểm tra, không tạo đơn trùng.', 'Previous order creation could not be verified. Ask staff before creating a duplicate.')}</div>}
      {mode !== 'order' && session && <div className="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-purple-200 bg-purple-50 p-4"><div><p className="font-semibold">{t('Bạn có một đơn đang mở','You have an open order')} #{session.id}</p><p className="text-sm text-slate-600">{t('Tiếp tục để xem trạng thái hoặc kết thúc đơn.', 'Resume to check the status or finish the order.')}</p></div><button className={primary} onClick={resume}>{t('Tiếp tục đơn','Resume order')} <ArrowRight size={18}/></button></div>}
      {mode === 'catalog' && <>
        <section className="pb-10 pt-8 text-center md:pt-14"><p className="mb-3 text-xs font-semibold uppercase tracking-[0.3em] text-purple-500 md:text-sm">{t('Bộ sưu tập nước hoa','The fragrance collection')}</p><h1 className="mb-4 text-4xl font-bold tracking-tight md:text-5xl">{t('Khám phá mùi hương của bạn','Find your perfect scent')}</h1><p className="mx-auto max-w-2xl text-slate-500">{t('Chọn một hương thơm phù hợp với phong cách và tận hưởng trải nghiệm ngay tại máy.', 'Discover a fragrance that matches your style and enjoy it right here.')}</p></section>
        <div className="relative mb-5"><Search className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400" size={21}/><input className="w-full rounded-2xl border border-purple-100 bg-white py-4 pl-12 pr-4 outline-none focus:border-purple-400" aria-label={t('Tìm nước hoa','Search fragrances')} value={search} onChange={e => setSearch(e.target.value)} placeholder={t('Tìm nước hoa...', 'Search fragrances...')}/></div>
        <div className="mb-6 flex flex-wrap gap-2">{categories.filter(c => c === 'All' || products?.some(p => family(p) === c)).map(c => <button key={c} aria-pressed={category === c} onClick={() => setCategory(c)} className={`min-h-11 rounded-full px-5 py-2 text-sm font-medium ${category === c ? 'bg-[#332346] text-white' : 'border border-purple-100 bg-white text-slate-600 hover:bg-purple-50'}`}>{en ? c : familyVi[c]}</button>)}</div>
        {demo === false && <p className="mb-4 rounded-2xl bg-amber-50 p-4 text-sm text-amber-900">{t('Thanh toán demo chưa được bật. Bạn có thể xem danh sách nhưng chưa thể mua.', 'Demo payment is disabled. You can browse, but cannot purchase yet.')}</p>}
        {!products && !error && <div className={`${panel} p-12 text-center`}><LoaderCircle className="mx-auto mb-3 animate-spin text-purple-600"/>{t('Đang tải bộ sưu tập...','Loading fragrances...')}</div>}
        {products && <p className="mb-5 text-sm text-slate-500">{t('Hiển thị','Showing')} {filtered.length} {t('mùi hương','fragrances')}</p>}
        {products && filtered.length === 0 && <div className={`${panel} p-12 text-center`}><Droplets size={48} className="mx-auto mb-3 text-purple-300"/><h2 className="text-xl font-semibold">{t('Không tìm thấy nước hoa','No fragrances found')}</h2><button className={`${secondary} mt-4`} onClick={() => { setSearch(''); setCategory('All'); refresh() }}>{t('Xóa bộ lọc và làm mới','Clear filters and refresh')}</button></div>}
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">{filtered.map(p => <article key={p.slotId} className={`${panel} overflow-hidden transition hover:shadow-lg`}><div className="relative"><ProductArt key={p.imageUrl} product={p}/><span className={`absolute right-3 top-3 rounded-full bg-white px-3 py-1.5 text-xs font-semibold shadow-sm ${p.available ? 'text-emerald-700' : 'text-amber-800'}`}>{p.available ? t('Có sẵn','Available') : p.availabilityReason === 'OUT_OF_STOCK' ? t('Hết nước hoa','Out of stock') : t('Tạm ngừng phục vụ','Temporarily unavailable')}</span></div><div className="p-5"><p className="mb-2 text-xs font-semibold uppercase tracking-wider text-purple-500">{en ? family(p) : familyVi[family(p)]}</p><h2 className="text-xl font-bold">{p.name}</h2><p className="mt-2 line-clamp-2 min-h-10 text-sm text-slate-500">{p.fragranceNotes || p.description || t('Khám phá mùi hương này','Discover this fragrance')}</p><div className="my-4 border-t border-purple-50 pt-4"><p className="text-xs text-slate-500">{t('Mỗi lượt xịt','Per spray')} · {p.volumePerSprayMl} ml</p><p className="mt-1 text-2xl font-bold text-purple-900">{money(p.price,p.currency,en)}</p></div><Link className={`${secondary} w-full`} to={`/kiosk/fragrances/${p.slotId}`}>{t('Xem chi tiết','View details')} <ArrowRight size={17}/></Link></div></article>)}</div>
      </>}
      {mode === 'detail' && <>{selected ? <section className={`${panel} grid gap-8 p-6 md:grid-cols-2 md:p-9`}><ProductArt key={`${selected.slotId}-${selected.imageUrl}`} product={selected} large/><div className="flex flex-col justify-center"><p className="text-sm font-semibold uppercase tracking-widest text-purple-500">{en ? family(selected) : familyVi[family(selected)]}</p><h1 className="mt-3 text-4xl font-bold">{selected.name}</h1><p className="mt-4 leading-relaxed text-slate-600">{selected.description || t('Một trải nghiệm hương thơm dành riêng cho bạn.', 'A fragrance experience just for you.')}</p><div className="my-5 rounded-2xl bg-purple-50 p-4"><p className="text-xs font-semibold uppercase tracking-wide text-purple-600">{t('Thành phần hương','Fragrance notes')}</p><p className="mt-2">{selected.fragranceNotes || '—'}</p></div><div className="mb-5 flex items-end justify-between border-t border-purple-100 pt-5"><div><p className="text-sm text-slate-500">{t('Giá mỗi lượt','Price per spray')}</p><p className="text-3xl font-bold text-purple-900">{money(selected.price, selected.currency,en)}</p></div><span className="rounded-full bg-slate-50 px-3 py-2 text-sm">{selected.volumePerSprayMl} ml</span></div>{!selected.available && <p className="mb-4 rounded-xl bg-amber-50 p-3 text-sm text-amber-900">{t('Mùi hương đang tạm thời không khả dụng. Hãy chọn mùi khác.', 'This fragrance is temporarily unavailable. Please choose another.')}</p>}{demo === false && <p className="mb-4 text-sm text-amber-800">{t('Chưa bật thanh toán demo.','Demo payment is disabled.')}</p>}<button className={`${primary} w-full`} disabled={busy || !!session || uncertain || !!error || !selected.available || demo !== true} onClick={() => void create()}>{busy ? <LoaderCircle size={20} className="animate-spin"/> : <CreditCard size={20}/>} {t('Mua ngay','Continue to payment')} <ArrowRight size={18}/></button><p className="mt-3 text-center text-xs text-slate-500">{t('Một lượt xịt · Không chuyển tiền thật trong chế độ demo.','One spray · No real money in demo mode.')}</p></div></section> : <div className={`${panel} p-10 text-center`}>{error || products ? t('Sản phẩm hoặc máy không khả dụng.','Product or machine unavailable.') : t('Đang tải thông tin...','Loading details...')}<div><Link className={`${secondary} mt-4`} to="/kiosk/fragrances">{t('Về danh sách','Back to catalog')}</Link></div></div>}</>}
      {mode === 'order' && (!session || String(session.id) !== id ? <div className={`${panel} mx-auto max-w-2xl p-10 text-center`}><TriangleAlert className="mx-auto mb-4 text-amber-600" size={42}/><h1 className="text-xl font-bold">{t('Không có phiên đơn hàng hợp lệ.','No valid order session.')}</h1><Link className={`${secondary} mt-5`} to="/kiosk/fragrances">{t('Về danh sách','Back to catalog')}</Link></div> : !order || String(order.id) !== id ? <div className={`${panel} mx-auto max-w-2xl p-12 text-center`}><LoaderCircle className="mx-auto mb-4 animate-spin text-purple-600"/>{t('Đang kiểm tra đơn hàng...','Checking your order...')}</div> : <section className={`${panel} mx-auto max-w-3xl overflow-hidden`}>
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-purple-100 bg-white px-6 py-5 md:px-9"><div><p className="text-xs font-medium text-slate-500">{t('Mã đơn','Order')} #{order.id}</p><h1 className="mt-1 text-2xl font-bold">{order.productName}</h1></div><p className="text-2xl font-bold text-purple-900">{money(order.unitPrice,order.currency,en)}</p></div>
        <div className="space-y-5 p-6 text-center md:p-9" aria-live="polite">
          {!finished && !working && <><div className="mx-auto flex h-20 w-20 items-center justify-center rounded-3xl bg-purple-50 text-purple-700"><CreditCard size={42} strokeWidth={1.5}/></div><h2 className="text-3xl font-bold">{expired ? statusText.EXPIRED : statusText.PENDING_PAYMENT}</h2><p className="mx-auto max-w-lg text-slate-500">{t('Đây là giao dịch mô phỏng. Không quét mã hoặc chuyển tiền thật.','This is a simulated payment. Do not scan a code or transfer real money.')}</p>{!expired && Number.isFinite(remaining) && <div className="mx-auto max-w-sm rounded-2xl border border-purple-100 bg-purple-50 p-5"><p className="flex items-center justify-center gap-2 text-sm text-purple-700"><Clock3 size={17}/>{t('Thời gian còn lại','Time remaining')}</p><p className="mt-2 text-4xl font-bold tabular-nums text-[#332346]">{String(Math.floor(remaining/60)).padStart(2,'0')}:{String(remaining%60).padStart(2,'0')}</p></div>}{expired ? <p className="text-sm text-amber-800">{t('Phiên đã hết thời gian. Hệ thống đang xác nhận trạng thái cuối. Không thực hiện thanh toán.','The time limit has passed. Checking the final server status. Do not pay.')}</p> : <><button className={`${primary} mx-auto w-full max-w-sm`} onClick={() => void payment()} disabled={!canPay}>{busy ? <LoaderCircle className="animate-spin" size={20}/> : <CreditCard size={20}/>} {t('Thanh toán thử nghiệm','Pay in demo mode')}</button>{demo !== true && <p className="text-sm text-amber-800">{t('Thanh toán demo chưa được bật cho máy này.','Demo payment is not enabled for this machine.')}</p>}</>}</>}
          {working && <><div className="relative mx-auto flex h-28 w-28 items-center justify-center rounded-full bg-purple-50"><span className="absolute inset-0 animate-pulse rounded-full border-4 border-purple-200"/><Droplets size={58} className="relative text-purple-700" strokeWidth={1.5}/></div><h2 className="text-3xl font-bold">{statusText[effectiveStatus ?? 'PAID']}</h2><p className="mx-auto max-w-lg text-slate-600">{t('Đặt tay đúng vị trí vòi xịt và chờ thông báo kết quả. Không thanh toán lại hoặc yêu cầu xịt lần nữa.','Place your wrist at the nozzle and wait for the result. Do not pay or request another spray.')}</p><p className="flex items-center justify-center gap-2 text-sm text-purple-600"><LoaderCircle className="animate-spin" size={17}/>{t('Đang nhận trạng thái từ thiết bị...','Receiving device status...')}</p></>}
          {finished && <><div className={`mx-auto flex h-24 w-24 items-center justify-center rounded-full ${success || refund ? 'bg-emerald-50 text-emerald-600' : 'bg-amber-50 text-amber-700'}`}>{success || refund ? <CheckCircle2 size={52} strokeWidth={1.5}/> : expired ? <Clock3 size={48} strokeWidth={1.5}/> : <TriangleAlert size={48} strokeWidth={1.5}/>}</div><h2 className="text-3xl font-bold">{statusText[effectiveStatus ?? 'REVIEW']}</h2><p className="mx-auto max-w-lg leading-relaxed text-slate-600">{success ? t('Cảm ơn bạn đã trải nghiệm ScentStation. Chúc bạn một ngày thật thơm!','Thank you for trying ScentStation. Enjoy your day!') : expired ? t('Không cần thanh toán cho phiên đã hết hạn. Hãy tạo đơn mới nếu muốn trải nghiệm.','Do not pay for an expired session. Start a new order if you wish.') : refund ? t('Nếu đây là giao dịch mô phỏng, không có tiền thật được chuyển hoặc hoàn lại.','For a simulated payment, no real money was transferred or refunded.') : t('Bạn không cần đứng chờ tại máy. Hãy lưu mã đơn bên dưới để nhân viên hỗ trợ. Không thanh toán hoặc xịt lại cho đơn này.','You do not need to wait at the machine. Keep the order reference for support. Do not pay or dispense again for this order.')}</p>{!success && !expired && !refund && <p className="mx-auto max-w-sm rounded-2xl bg-slate-50 p-4 font-semibold">{t('Mã hỗ trợ','Support reference')} #{order.id} · {machineCode}</p>}<button className={`${primary} w-full max-w-sm`} onClick={finish} disabled={busy || !!error}>{t('Kết thúc và về danh sách','Finish and return')} <ArrowRight size={18}/></button></>}
        </div>
        <details className="border-t border-purple-100 px-6 py-4 text-sm md:px-9"><summary className="cursor-pointer font-medium text-slate-600">{t('Chi tiết giao dịch thử nghiệm','Test transaction details')}</summary>{payments.length ? payments.map(p => <div key={p.id} className="mt-3 flex flex-wrap items-center justify-between gap-2 rounded-xl bg-slate-50 p-3"><span>{t('Giao dịch','Payment')} #{p.id} · {money(p.amount,p.currency,en)}</span><span className="font-medium">{p.status === 'SUCCESS' ? t('Đã ghi nhận','Recorded') : p.status === 'PENDING' ? t('Chờ thanh toán','Pending') : p.status === 'REFUNDED' ? t('Hoàn lại mô phỏng','Simulated refund') : t('Đã kết thúc','Closed')}</span></div>) : <p className="mt-3 text-slate-500">{t('Chưa có giao dịch','No payment yet')}</p>}</details>
      </section>)}
      </>}
    </main><footer className="border-t border-purple-100 bg-white px-5 py-6 text-center text-xs text-slate-400">ScentStation · {t('Trải nghiệm hương thơm đẳng cấp','A premium fragrance experience')}</footer>
  </div>
}
