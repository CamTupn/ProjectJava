import { useEffect, useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import { machineService } from '../../../services/machineService'
import { tenantService } from '../../../services/tenantService'
import type { Machine } from '../../../types/machineApi'
import type { Tenant } from '../../../types/tenant'
import type { ScopeRow } from '../../../components/filters/scopeTypes'
import { getApiErrorMessage } from '../../../services/apiClient'
export const control = 'w-full rounded-xl border border-gray-200 bg-white px-3 py-3 text-sm'
export const panel = 'rounded-2xl border border-gray-100 bg-white p-5 shadow-sm'
export const button = 'rounded-xl border border-gray-200 px-3 py-2 text-sm font-medium hover:bg-gray-50 disabled:opacity-40'
export const primary = 'rounded-xl bg-indigo-600 px-4 py-3 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-40'
export function label(value: string | null | undefined, vi: boolean) {
  const labels: Record<string,string> = { ONLINE:'Trực tuyến', OFFLINE:'Mất kết nối', ACTIVE:'Hoạt động', MAINTENANCE:'Bảo trì', DISABLED:'Vô hiệu hóa', ERROR:'Lỗi', AVAILABLE:'Khả dụng', EMPTY:'Hết nước hoa', OPEN:'Mới', ACKNOWLEDGED:'Đã tiếp nhận', RESOLVED:'Đã xử lý', DISMISSED:'Đã bỏ qua', LOW_STOCK:'Sắp hết nước hoa', EMPTY_SLOT:'Khe hết nước hoa', MACHINE_OFFLINE:'Máy mất kết nối', DEVICE_ERROR:'Lỗi thiết bị', INVENTORY_MISMATCH:'Sai lệch tồn kho', TEMPERATURE:'Nhiệt độ', LIQUID_LEVEL:'Mức chất lỏng', INFO:'Thông tin', WARNING:'Cảnh báo', CRITICAL:'Nghiêm trọng' }
  return value ? (vi ? labels[value] ?? value : value.replaceAll('_',' ')) : '—'
}
export function useMetadata(loadMachines = true) {
  const { user } = useAuth()
  const superAdmin = user?.role === 'PLATFORM_SUPER_ADMIN'
  const inventory = user?.role === 'INVENTORY_STAFF'
  const [data, setData] = useState<{ machines: Machine[]; tenants: Tenant[]; error: string; loading: boolean }>({machines:[],tenants:[],error:'',loading:true})
  useEffect(() => {
    let active = true
    Promise.all([(inventory || !loadMachines) ? Promise.resolve([] as Machine[]) : machineService.getAll(), superAdmin ? tenantService.getAll() : Promise.resolve([] as Tenant[])]).then(([machines,tenants]) => {
      if(active) setData({machines,tenants,error:'',loading:false})
    }).catch(error => { if(active) setData({machines:[],tenants:[],error:getApiErrorMessage(error),loading:false}) })
    return () => { active = false }
  }, [superAdmin, inventory, loadMachines, user?.id, user?.tenantId])
  const rows: ScopeRow[] = data.machines.map(m => ({tenantId:m.tenantId, tenantName:data.tenants.find(t=>t.id===m.tenantId)?.name ?? user?.tenantName ?? null, tenantCode:data.tenants.find(t=>t.id===m.tenantId)?.code ?? user?.tenantCode ?? null, locationId:m.locationId, locationName:m.location?.name ?? null, machineId:m.id, machineCode:m.machineCode}))
  return {...data,rows,superAdmin,inventory}
}
