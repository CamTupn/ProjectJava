import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import { X, MapPin } from 'lucide-react'
import { type Location } from '../../../types/location'
export default function LocationDetail({ location, tenantName, onClose }: { location: Location; tenantName: string; onClose: () => void }) {
  const [language] = useManagementLanguage()
  const vi = language === 'vi'

  const rows = [['ID', location.id], [(vi ? "Thương hiệu" : "Brand"), tenantName], [(vi ? "Địa chỉ" : "Address"), location.address], [(vi ? "Mô tả" : "Description"), location.description || '—'], [(vi ? "Trạng thái" : "Status"), (location.status === 'ACTIVE' ? (vi ? "Đang hoạt động" : "Active") : (vi ? "Ngừng hoạt động" : "Inactive"))], [(vi ? "Ngày tạo" : "Created"), location.createdAt ? new Date(location.createdAt).toLocaleString((vi ? 'vi-VN' : 'en-US')) : '—'], [(vi ? "Cập nhật" : "Updated"), location.updatedAt ? new Date(location.updatedAt).toLocaleString((vi ? 'vi-VN' : 'en-US')) : '—']]
  return <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/40 p-4"><section role="dialog" aria-modal="true" aria-labelledby="location-detail-title" className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
    <div className="mb-5 flex items-center justify-between"><h2 id="location-detail-title" className="text-xl font-bold">{vi ? "Chi tiết địa điểm" : "Details"}</h2><button onClick={onClose} aria-label="Close"><X/></button></div>
    <div className="mb-4 flex items-center gap-3 rounded-xl bg-indigo-50 p-4 text-indigo-700"><MapPin/><strong>{location.name}</strong></div>
    {rows.map(([label,value])=><div key={label} className="border-b border-slate-100 py-3 text-sm"><p className="text-slate-500">{label}</p><p className="mt-1 break-words font-medium">{value}</p></div>)}
    <button onClick={onClose} className="mt-5 w-full rounded-xl bg-[#5865f2] p-3 text-white">{vi ? "Đóng" : "Close"}</button>
  </section></div>
}
