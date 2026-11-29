import { X, Package } from 'lucide-react'
import { PRODUCT_STATUS_LABELS, type Product } from '../../../types/product'
export default function ProductDetail({ product, tenantName, onClose }: { product: Product; tenantName: string; onClose: () => void }) {
  const rows = [['ID', product.id], ['Thương hiệu / Tenant', tenantName], ['SKU', product.sku], ['Giá / Price', `${product.price.toLocaleString('vi-VN')} đ`], ['Dung tích / Volume', `${product.volumePerSprayMl} ml`], ['Hương thơm / Notes', product.fragranceNotes], ['Mô tả / Description', product.description], ['Image URL', product.imageUrl], ['Trạng thái / Status', PRODUCT_STATUS_LABELS[product.status]], ['Ngày tạo / Created', product.createdAt], ['Cập nhật / Updated', product.updatedAt]]
  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/40 p-4">
      <section role="dialog" aria-modal="true" aria-labelledby="product-detail-title" className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-5 flex items-center justify-between"><h2 id="product-detail-title" className="text-xl font-bold">Chi tiết / Product details</h2><button aria-label="Close" onClick={onClose}><X /></button></div>
        <div className="mb-4 flex items-center gap-3 rounded-xl bg-violet-50 p-4 text-violet-700"><Package /><strong>{product.name}</strong></div>
        {rows.map(([label, value]) => <div key={label} className="flex justify-between gap-4 border-b border-slate-100 py-3 text-sm"><span className="text-slate-500">{label}</span><span className="min-w-0 break-all text-right">{value ?? '—'}</span></div>)}
        <button onClick={onClose} className="mt-5 w-full rounded-xl bg-[#5865f2] p-3 text-white">Đóng / Close</button>
      </section>
    </div>
  )
}
