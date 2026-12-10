import apiClient from './apiClient'
import type { ApiPage, MonitoringOverview, MachineMonitoring, SensorReading, DeviceEvent } from '../types/monitoringApiTypes'
export const monitoringService = {
  async overview(tenantId?: number, signal?: AbortSignal) { return (await apiClient.get<MonitoringOverview>('/monitoring/overview', { params: { tenantId }, signal })).data },
  async machine(id: number, tenantId?: number, signal?: AbortSignal) { return (await apiClient.get<MachineMonitoring>(`/monitoring/machines/${id}`, { params: { tenantId }, signal })).data },
  async sensors(id: number, page: number, tenantId?: number, signal?: AbortSignal) { return (await apiClient.get<ApiPage<SensorReading>>(`/monitoring/machines/${id}/sensor-readings`, { params: { tenantId, page, size: 20 }, signal })).data },
  async events(id: number, page: number, tenantId?: number, signal?: AbortSignal) { return (await apiClient.get<ApiPage<DeviceEvent>>(`/monitoring/machines/${id}/device-events`, { params: { tenantId, page, size: 20 }, signal })).data },
}
