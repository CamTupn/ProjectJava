import type { ManagementLanguage } from '../../i18n/useManagementLanguage'
import { locationKey, type ScopeRow, type ScopeValue } from './scopeTypes'
function unique<T>(rows: T[], key: (row: T) => string, label: (row: T) => string) { return [...new Map(rows.map(row => [key(row), label(row)])).entries()].filter(([id]) => id !== '').sort((a,b) => a[1].localeCompare(b[1])) }
export default function ScopeFilters({ rows, value, onChange, language, showTenant, disabled = false, requireMachine = false }: { rows: ScopeRow[]; value: ScopeValue; onChange: (next: ScopeValue) => void; language: ManagementLanguage; showTenant: boolean; disabled?: boolean; requireMachine?: boolean }) {
  const vi = language === 'vi'
  const brands = unique(rows, r => String(r.tenantId), r => [r.tenantName ?? r.tenantCode ?? `#${r.tenantId}`, r.tenantName ? r.tenantCode : null].filter(Boolean).join(' — '))
  const brandRows = rows.filter(r => !value.tenant || String(r.tenantId) === value.tenant)
  const locations = unique(brandRows, locationKey, r => r.locationName ?? (vi ? 'Chưa có tên' : 'Unnamed'))
  const machines = unique(brandRows.filter(r => !value.location || locationKey(r) === value.location), r => String(r.machineId), r => [r.machineCode ?? `#${r.machineId}`, r.locationName, showTenant && !value.tenant ? r.tenantName ?? r.tenantCode : null].filter(Boolean).join(' — '))
  const control = 'w-full min-w-0 rounded-xl border border-gray-200 bg-white px-3 py-3 text-sm disabled:opacity-50'
  const select = (label: string, all: string, selected: string, options: [string,string][], update: (id: string) => void) => <label className="block min-w-0 space-y-1 text-sm font-medium text-slate-600"><span>{label}</span><select className={control} value={selected} disabled={disabled} onChange={e => update(e.target.value)}><option value="">{all}</option>{options.map(([id,name]) => <option key={id} value={id}>{name}</option>)}</select></label>
  return <div className={`grid gap-3 ${showTenant ? 'md:grid-cols-3' : 'md:grid-cols-2'}`}>
    {showTenant && select(vi?'Thương hiệu':'Brand',vi?'Tất cả thương hiệu':'All brands',value.tenant,brands,tenant => onChange({tenant,location:'',machine:''}))}
    {select(vi?'Địa điểm':'Location',vi?'Tất cả địa điểm':'All locations',value.location,locations,location => onChange({...value,location,machine:''}))}
    {select(vi?'Máy nước hoa':'Machine',requireMachine ? (vi?'Chọn máy':'Select machine') : (vi?'Tất cả máy':'All machines'),value.machine,machines,machine => onChange({...value,machine}))}
  </div>
}
