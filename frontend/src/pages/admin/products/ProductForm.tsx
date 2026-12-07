import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import { useState, type FormEvent } from 'react'
import { X } from 'lucide-react'
import type { Product, CreateProductRequest, UpdateProductRequest } from '../../../types/product'
import type { Tenant } from '../../../types/tenant'
import { getApiErrorMessage } from '../../../services/apiClient'

const field = 'w-full rounded-xl border border-violet-100 bg-white px-3 py-3 text-sm outline-none focus:border-violet-500'
interface Props {
  initialData: Product | null
  tenants: Tenant[]
  isSuperAdmin: boolean
  tenantName: string
  onClose: () => void
  onCreate: (data: CreateProductRequest) => Promise<void>
  onUpdate: (id: number, data: UpdateProductRequest) => Promise<void>
}
export default function ProductForm({ initialData, tenants, isSuperAdmin, tenantName, onClose, onCreate, onUpdate }: Props) {
  const [language] = useManagementLanguage()
  const vi = language === 'vi'

  const [tenantId, setTenantId] = useState(String(initialData?.tenantId ?? ''))
  const [sku, setSku] = useState(initialData?.sku ?? '')
  const [name, setName] = useState(initialData?.name ?? '')
  const [description, setDescription] = useState(initialData?.description ?? '')
  const [notes, setNotes] = useState(initialData?.fragranceNotes ?? '')
  const [url, setUrl] = useState(initialData?.imageUrl ?? '')
  const [price, setPrice] = useState(String(initialData?.price ?? ''))
  const [volume, setVolume] = useState(String(initialData?.volumePerSprayMl ?? ''))
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (busy) return
    setError('')
    if (!name.trim() || (!initialData && !sku.trim())) { setError((vi ? "Vui lòng nhập tên và SKU hợp lệ." : "Please enter a valid name and SKU.")); return }
    if (!/^\d{1,10}(\.\d{1,2})?$/.test(price) || !/^\d{1,6}(\.\d{1,2})?$/.test(volume) || Number(volume) <= 0) {
      setError((vi ? "Giá và dung tích không hợp lệ (tối đa 2 chữ số thập phân)." : "Invalid price or volume (maximum two decimal places).")); return
    }
    if (!initialData && isSuperAdmin && !tenants.some(t => String(t.id) === tenantId && t.status === 'ACTIVE')) { setError((vi ? "Chọn thương hiệu đang hoạt động." : "Select an active brand.")); return }
    const data: UpdateProductRequest = { name: name.trim(), description, fragranceNotes: notes, imageUrl: url.trim(), price: Number(price), volumePerSprayMl: Number(volume) }
    setBusy(true)
    try {
      if (initialData) await onUpdate(initialData.id, data)
      else await onCreate({ ...data, sku: sku.trim(), status: 'ACTIVE', ...(isSuperAdmin ? { tenantId: Number(tenantId) } : {}) })
      onClose()
    } catch (err) { setError(getApiErrorMessage(err)) } finally { setBusy(false) }
  }
  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/40 p-4">
      <section role="dialog" aria-modal="true" aria-labelledby="product-form-title" className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-5 flex items-center justify-between"><h2 id="product-form-title" className="text-xl font-bold">{initialData ? (vi ? "Chỉnh sửa" : "Edit product") : (vi ? "Thêm sản phẩm" : "Add product")}</h2><button type="button" aria-label="Close" disabled={busy} onClick={onClose}><X /></button></div>
        {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
        <form onSubmit={submit} className="space-y-4">
          <fieldset disabled={busy} className="grid gap-4 sm:grid-cols-2">
            <label className="text-sm">{vi ? "Thương hiệu" : "Brand"}{isSuperAdmin && !initialData ? <select className={field} required value={tenantId} onChange={e => setTenantId(e.target.value)}><option value="">{vi ? "Chọn thương hiệu" : "Select brand"}</option>{tenants.filter(t => t.status === 'ACTIVE').map(t => <option key={t.id} value={t.id}>{t.name} ({t.code})</option>)}</select> : <input className={field} readOnly value={tenantName} />}</label>
            <label className="text-sm">SKU<input className={field} required maxLength={100} readOnly={!!initialData} value={sku} onChange={e => setSku(e.target.value)} /></label>
            <label className="text-sm sm:col-span-2">{vi ? "Tên" : "Name"}<input className={field} required maxLength={200} value={name} onChange={e => setName(e.target.value)} /></label>
            <label className="text-sm">{vi ? "Giá mỗi lần xịt" : "Price (VND)"}<input className={field} required type="number" min="0" max="9999999999.99" step="0.01" value={price} onChange={e => setPrice(e.target.value)} /></label>
            <label className="text-sm">{vi ? "Dung tích mỗi lần xịt" : "Volume (ml)"}<input className={field} required type="number" min="0.01" max="999999.99" step="0.01" value={volume} onChange={e => setVolume(e.target.value)} /></label>
            <label className="text-sm sm:col-span-2">{vi ? "Hương thơm" : "Fragrance notes"}<textarea className={field} value={notes} onChange={e => setNotes(e.target.value)} /></label>
            <label className="text-sm sm:col-span-2">{vi ? "Mô tả" : "Description"}<textarea className={field} value={description} onChange={e => setDescription(e.target.value)} /></label>
            <label className="text-sm sm:col-span-2">{vi ? "Đường dẫn ảnh" : "Image URL"}<input className={field} maxLength={500} value={url} onChange={e => setUrl(e.target.value)} /></label>
          </fieldset>
          <div className="flex justify-end gap-3"><button type="button" disabled={busy} onClick={onClose} className="rounded-xl border px-5 py-3">{vi ? "Hủy" : "Cancel"}</button><button disabled={busy} className="rounded-xl bg-[#5865f2] px-5 py-3 font-semibold text-white disabled:opacity-50">{busy ? (vi ? "Đang lưu..." : "Saving...") : (vi ? "Lưu" : "Save")}</button></div>
        </form>
      </section>
    </div>
  )
}
