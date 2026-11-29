import { useState, type FormEvent } from 'react'
import { X, MapPin } from 'lucide-react'
import type { Location, CreateLocationRequest } from '../../../types/location'
import type { Tenant } from '../../../types/tenant'
import { getApiErrorMessage } from '../../../services/apiClient'
interface Props {
  initialData: Location | null
  tenants: Tenant[]
  isSuperAdmin: boolean
  tenantName: string
  onClose: () => void
  onSubmit: (data: CreateLocationRequest) => Promise<void>
}
const field = 'mt-2 w-full rounded-xl border border-[#e8e5f5] px-4 py-3 text-sm outline-none focus:border-indigo-500'
export default function LocationForm({ initialData, tenants, isSuperAdmin, tenantName, onClose, onSubmit }: Props) {
  const [name, setName] = useState(initialData?.name ?? '')
  const [address, setAddress] = useState(initialData?.address ?? '')
  const [description, setDescription] = useState(initialData?.description ?? '')
  const [tenantId, setTenantId] = useState(String(initialData?.tenantId ?? ''))
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (busy) return
    setError('')
    if (!name.trim() || !address.trim()) { setError('Vui lòng nhập tên và địa chỉ.'); return }
    if (!initialData && isSuperAdmin && !tenants.some(t => String(t.id) === tenantId && t.status === 'ACTIVE')) { setError('Vui lòng chọn thương hiệu đang hoạt động.'); return }
    setBusy(true)
    try {
      await onSubmit({ name: name.trim(), address: address.trim(), description: description.trim(), ...(!initialData && isSuperAdmin ? { tenantId: Number(tenantId) } : {}) })
      onClose()
    } catch (err) { setError(getApiErrorMessage(err)) }
    finally { setBusy(false) }
  }
  return <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/40 p-4">
    <form onSubmit={submit} role="dialog" aria-modal="true" aria-labelledby="location-form-title" className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
      <div className="mb-6 flex items-center gap-3"><MapPin className="text-indigo-600"/><h2 id="location-form-title" className="flex-1 text-xl font-bold">{initialData ? 'Chỉnh sửa / Edit location' : 'Thêm địa điểm / Add location'}</h2><button type="button" disabled={busy} onClick={onClose} aria-label="Close"><X/></button></div>
      {error && <p role="alert" className="mb-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">{error}</p>}
      <fieldset disabled={busy} className="space-y-4">
        <label className="block text-sm font-semibold">Thương hiệu / Tenant
          {isSuperAdmin && !initialData ? <select required value={tenantId} onChange={e=>setTenantId(e.target.value)} className={field}><option value="">Chọn thương hiệu</option>{tenants.filter(t=>t.status==='ACTIVE').map(t=><option key={t.id} value={t.id}>{t.name} ({t.code})</option>)}</select> : <input readOnly value={tenantName} className={field+' bg-slate-50'}/>}
        </label>
        <label className="block text-sm font-semibold">Tên địa điểm / Name<input required maxLength={150} value={name} onChange={e=>setName(e.target.value)} className={field}/></label>
        <label className="block text-sm font-semibold">Địa chỉ / Address<input required maxLength={255} value={address} onChange={e=>setAddress(e.target.value)} className={field}/></label>
        <label className="block text-sm font-semibold">Mô tả / Description<textarea rows={4} value={description} onChange={e=>setDescription(e.target.value)} className={field}/></label>
        <p className="text-xs text-slate-500">{initialData ? 'Không thể thay đổi thương hiệu hoặc trạng thái trong form này.' : 'Địa điểm mới mặc định đang hoạt động / Active.'}</p>
        <div className="flex gap-3 pt-3"><button type="button" onClick={onClose} className="flex-1 rounded-xl border p-3">Hủy / Cancel</button><button type="submit" className="flex-1 rounded-xl bg-[#5865f2] p-3 font-semibold text-white disabled:opacity-50">{busy?'Đang lưu...':'Lưu / Save'}</button></div>
      </fieldset>
    </form>
  </div>
}
