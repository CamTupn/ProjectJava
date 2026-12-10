import apiClient from './apiClient'
import type { ApiPage } from '../types/monitoringApiTypes'
import type { AlertRecord, AlertAction, AlertStatus } from '../types/alertApiTypes'
export const alertService = {
  async list(filters: { tenantId?: number; machineId?: number; locationId?: number; type?: string; severity?: string; search?: string; status?: AlertStatus; page: number; size: number }, signal?: AbortSignal) { return (await apiClient.get<ApiPage<AlertRecord>>('/alerts', { params: filters, signal })).data },
  async machineOptions(tenantId?: number, signal?: AbortSignal) { return (await apiClient.get<{machineId:number;machineCode:string;locationId:number|null;locationName:string|null}[]>('/alerts/machine-options', {params:{tenantId},signal})).data },
  async act(id: number, action: AlertAction) { return (await apiClient.post<AlertRecord>(`/alerts/${id}/${action}`)).data },
}
