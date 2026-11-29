import { useEffect, useState } from 'react'
import { Package, Plus, Search, Eye, Pencil, Ban, RefreshCw } from 'lucide-react'
import { useAuth } from '../../../auth/AuthContext'
import { productService } from '../../../services/productService'
import { tenantService } from '../../../services/tenantService'
import { getApiErrorMessage } from '../../../services/apiClient'
import { PRODUCT_STATUS_LABELS, type Product, type CreateProductRequest, type UpdateProductRequest } from '../../../types/product'
import type { Tenant } from '../../../types/tenant'
import ProductForm from './ProductForm'
import ProductDetail from './ProductDetail'

export default function ProductsPage() {
  const { user } = useAuth()
  const isSuperAdmin = user?.role === 'PLATFORM_SUPER_ADMIN'
  const canManage = isSuperAdmin || user?.role === 'BRAND_ADMIN'
  const [products, setProducts] = useState<Product[]>([])
  const [tenants, setTenants] = useState<Tenant[]>([])
  const [keyword, setKeyword] = useState('')
  const [status, setStatus] = useState('ALL')
  const [tenant, setTenant] = useState('ALL')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [reload, setReload] = useState(0)
  const [form, setForm] = useState(false)
  const [editing, setEditing] = useState<Product | null>(null)
  const [detail, setDetail] = useState<Product | null>(null)
  useEffect(() => {
    let cancelled = false
    async function load() {
      setLoading(true); setError(''); setProducts([]); setTenants([])
      try {
        const [p, t] = await Promise.all([productService.getAll(), isSuperAdmin ? tenantService.getAll() : Promise.resolve([] as Tenant[])])
        if (!cancelled) { setProducts(p); setTenants(t) }
      } catch (err) { if (!cancelled) setError(getApiErrorMessage(err)) }
      finally { if (!cancelled) setLoading(false) }
    }
    void load()
    return () => { cancelled = true }
  }, [isSuperAdmin, user?.id, reload])
  const tenantName = (id: number) => tenants.find(t => t.id === id)?.name ?? (user?.tenantId === id ? user.tenantName || user.tenantCode : null) ?? `Tenant #${id}`
  const filtered = products.filter(p => (status === 'ALL' || p.status === status) && (tenant === 'ALL' || String(p.tenantId) === tenant) && [p.name, p.sku, p.fragranceNotes ?? '', tenantName(p.tenantId)].some(s => s.toLowerCase().includes(keyword.trim().toLowerCase())))
  async function open(p: Product, edit: boolean) {
    setBusy(true); setError(''); setSuccess('')
    try { const item = await productService.getById(p.id); if (edit) { setEditing(item); setForm(true) } else setDetail(item) }
    catch (err) { setError(getApiErrorMessage(err)) } finally { setBusy(false) }
  }
  async function create(data: CreateProductRequest) {
    const item = await productService.create(data)
    setProducts(prev => [item, ...prev]); setSuccess('Tạo sản phẩm thành công / Created successfully')
  }
  async function update(id: number, data: UpdateProductRequest) {
    const item = await productService.update(id, data)
    setProducts(prev => prev.map(p => p.id === id ? item : p)); setSuccess('Cập nhật thành công / Updated successfully')
  }
async function deactivate(p: Product) {
  if (
    !canManage ||
    p.status !== 'ACTIVE' ||
    !window.confirm(
      `Bạn có muốn ngừng hoạt động sản phẩm ${p.name}?`
    )
  ) return

  setBusy(true)
  setError('')
  setSuccess('')

  try {
    await productService.deactivate(p.id)

    setProducts(prev =>
      prev.map(item =>
        item.id === p.id
          ? { ...item, status: 'INACTIVE' }
          : item
      )
    )

    setSuccess(
      'Ngừng hoạt động sản phẩm thành công.'
    )

    setReload(n => n + 1)

  } catch (err) {
    const message = getApiErrorMessage(err)

    const displayMessage =
      message.includes(
        'Product cannot be deactivated while assigned to a Machine Slot'
      )
        ? `Không thể ngừng hoạt động sản phẩm "${p.name}" vì sản phẩm đang được gán vào khe máy nước hoa. Vui lòng xử lý lượng nước hoa còn lại và gỡ sản phẩm khỏi khe máy trước.`
        : message

    setError(displayMessage)
    window.alert(displayMessage)

  } finally {
    setBusy(false)
  }
}
  return (
    <div className="space-y-6 text-[#302720]">
      <div className="flex flex-wrap items-center justify-between gap-4"><div><h1 className="text-2xl font-bold">Quản lý sản phẩm</h1><p className="text-sm text-slate-500">Product Management · {isSuperAdmin ? 'Toàn hệ thống' : user?.tenantName || user?.tenantCode}</p></div><div className="flex gap-2"><button disabled={busy || loading} onClick={() => { setSuccess(''); setReload(n => n + 1) }} className="flex items-center gap-2 rounded-xl border bg-white px-4 py-3"><RefreshCw size={17} /> Làm mới</button>{canManage && <button disabled={busy || loading} onClick={() => { setEditing(null); setError(''); setSuccess(''); setForm(true) }} className="flex items-center gap-2 rounded-xl bg-[#5865f2] px-4 py-3 font-semibold text-white"><Plus size={18} /> Thêm / Add product</button>}</div></div>
      {error && <p role="alert" className="rounded-xl bg-red-50 p-4 text-red-700">{error}</p>}{success && <p role="status" className="rounded-xl bg-green-50 p-4 text-green-700">{success}</p>}
      <div className="grid gap-4 sm:grid-cols-3">{[['Tổng sản phẩm / Total', products.length], ['Đang hoạt động / Active', products.filter(p => p.status === 'ACTIVE').length], ['Ngừng hoạt động / Inactive', products.filter(p => p.status === 'INACTIVE').length]].map(([label, count]) => <div key={label} className="rounded-2xl border border-violet-100 bg-white p-5 shadow-sm"><Package className="mb-3 text-indigo-500" /><p className="text-sm text-slate-500">{label}</p><p className="mt-2 text-3xl font-bold">{loading ? '—' : count}</p></div>)}</div>
      <section className="overflow-hidden rounded-2xl border border-violet-100 bg-white shadow-sm"><div className="space-y-3 border-b border-violet-100 p-5"><h2 className="font-bold">Danh sách sản phẩm / Products ({filtered.length})</h2><div className="flex flex-wrap gap-3"><label className="flex items-center gap-2 rounded-xl border border-violet-100 px-3"><Search size={17} /><input className="py-3 outline-none" placeholder="Tìm kiếm / Search" value={keyword} onChange={e => setKeyword(e.target.value)} /></label>{isSuperAdmin && <select aria-label="Tenant filter" className="rounded-xl border border-violet-100 p-3" value={tenant} onChange={e => setTenant(e.target.value)}><option value="ALL">Tất cả thương hiệu</option>{tenants.map(t => <option key={t.id} value={t.id}>{t.name}</option>)}</select>}<select aria-label="Status filter" className="rounded-xl border border-violet-100 p-3" value={status} onChange={e => setStatus(e.target.value)}><option value="ALL">Tất cả trạng thái</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></div></div>
      {loading ? <p className="p-10 text-center">Đang tải / Loading...</p> : <div className="overflow-x-auto"><table className="w-full min-w-[900px] text-left text-sm"><thead className="bg-violet-50 text-slate-600"><tr>{['Sản phẩm / Product','Thương hiệu / Tenant','Giá / Price','ml / Spray','Trạng thái / Status','Thao tác / Actions'].map(h => <th key={h} className="p-4">{h}</th>)}</tr></thead><tbody className="divide-y divide-violet-50">{filtered.map(p => <tr key={p.id} className="hover:bg-violet-50/40"><td className="p-4"><div className="flex items-center gap-3"><Package className="shrink-0 text-indigo-500" /><div><p className="font-semibold">{p.name}</p><p className="text-xs text-slate-500">{p.sku}</p></div></div></td><td className="p-4">{tenantName(p.tenantId)}</td><td className="p-4">{p.price.toLocaleString('vi-VN')} đ</td><td className="p-4">{p.volumePerSprayMl}</td><td className="p-4"><span className={`rounded-full px-3 py-1 text-xs ${p.status === 'ACTIVE' ? 'bg-green-50 text-green-700' : 'bg-slate-100 text-slate-600'}`}>{PRODUCT_STATUS_LABELS[p.status]}</span></td><td className="p-4"><div className="flex gap-2"><button disabled={busy} title="Xem / View" aria-label="View product" onClick={() => void open(p, false)} className="rounded-lg bg-blue-50 p-2 text-blue-600"><Eye size={17} /></button>{canManage && <><button disabled={busy} title="Sửa / Edit" aria-label="Edit product" onClick={() => void open(p, true)} className="rounded-lg bg-indigo-50 p-2 text-indigo-600"><Pencil size={17} /></button>{p.status === 'ACTIVE' && <button disabled={busy} title="Ngừng hoạt động / Deactivate" aria-label="Deactivate product" onClick={() => void deactivate(p)} className="rounded-lg bg-red-50 p-2 text-red-600"><Ban size={17} /></button>}</>}</div></td></tr>)}{!filtered.length && <tr><td colSpan={6} className="p-10 text-center text-slate-500">{error ? 'Không thể tải dữ liệu' : 'Không tìm thấy sản phẩm / No products found'}</td></tr>}</tbody></table></div>}</section>
      {form && <ProductForm initialData={editing} tenants={tenants} isSuperAdmin={isSuperAdmin} tenantName={editing ? tenantName(editing.tenantId) : user?.tenantName || user?.tenantCode || ''} onCreate={create} onUpdate={update} onClose={() => setForm(false)} />}
      {detail && <ProductDetail product={detail} tenantName={tenantName(detail.tenantId)} onClose={() => setDetail(null)} />}
    </div>
  )
}
