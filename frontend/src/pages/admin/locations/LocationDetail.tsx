import { X, MapPin } from 'lucide-react'
import { LOCATION_STATUS_LABELS, type Location } from '../../../types/location'
export default function LocationDetail({ location, tenantName, onClose }: { location: Location; tenantName: string; onClose: () => void }) {
  const rows = [['ID', location.id], ['Thương hiệu / Tenant', tenantName], ['Địa chỉ / Address', location.address], ['Mô tả / Description', location.description || '—'], ['Trạng thái / Status', LOCATION_STATUS_LABELS[location.status]], ['Ngày tạo / Created', location.createdAt ? new Date(location.createdAt).toLocaleString('vi-VN') : '—'], ['Cập nhật / Updated', location.updatedAt ? new Date(location.updatedAt).toLocaleString('vi-VN') : '—']]
  return <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/40 p-4"><section role="dialog" aria-modal="true" aria-labelledby="location-detail-title" className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
    <div className="mb-5 flex items-center justify-between"><h2 id="location-detail-title" className="text-xl font-bold">Chi tiết địa điểm / Details</h2><button onClick={onClose} aria-label="Close"><X/></button></div>
    <div className="mb-4 flex items-center gap-3 rounded-xl bg-indigo-50 p-4 text-indigo-700"><MapPin/><strong>{location.name}</strong></div>
    {rows.map(([label,value])=><div key={label} className="border-b border-slate-100 py-3 text-sm"><p className="text-slate-500">{label}</p><p className="mt-1 break-words font-medium">{value}</p></div>)}
    <button onClick={onClose} className="mt-5 w-full rounded-xl bg-[#5865f2] p-3 text-white">Đóng / Close</button>
  </section></div>
}
