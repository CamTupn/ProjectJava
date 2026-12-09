import type { DispenseStatus } from '../../../types/dispenseApiTypes'
import { dispenseLabels, statusDescriptions } from './dispenseLabels'
export default function DispenseStatusBadge({ status, language }: { status: DispenseStatus; language: 'vi' | 'en' }) {
  const label = dispenseLabels[status]
  return <span title={statusDescriptions[status]?.[language]} className={`inline-block rounded-full px-3 py-1 text-xs font-medium ${label?.style ?? 'bg-gray-100 text-gray-600'}`}>{label?.[language] ?? status}</span>
}
