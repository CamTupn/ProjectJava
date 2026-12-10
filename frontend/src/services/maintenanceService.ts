import apiClient from './apiClient'
import type { ApiResponse } from './apiClient'
import type { ApiPage } from '../types/monitoringApiTypes'
import type {
  MaintenanceTicket, MaintenanceLog, MaintenanceFilters, MaintenanceUserSummary,
  CreateMaintenanceRequest, AssignMaintenanceRequest, MaintenanceLogRequest,
  ResolveMaintenanceRequest, CloseMaintenanceRequest, CancelMaintenanceRequest,
} from '../types/maintenanceApiTypes'

const BASE_URL = '/maintenance-tickets'
export const maintenanceService = {
  async list(filters: MaintenanceFilters = {}, signal?: AbortSignal): Promise<ApiPage<MaintenanceTicket>> {
    return (await apiClient.get<ApiResponse<ApiPage<MaintenanceTicket>>>(BASE_URL, { params: { page: 0, size: 20, ...filters }, signal })).data.data
  },
  async getById(id: number, signal?: AbortSignal): Promise<MaintenanceTicket> {
    return (await apiClient.get<ApiResponse<MaintenanceTicket>>(`${BASE_URL}/${id}`, { signal })).data.data
  },
  async getTechnicians(signal?: AbortSignal): Promise<MaintenanceUserSummary[]> {
    return (await apiClient.get<ApiResponse<MaintenanceUserSummary[]>>(`${BASE_URL}/technicians`, { signal })).data.data
  },
  async create(request: CreateMaintenanceRequest): Promise<MaintenanceTicket> {
    return (await apiClient.post<ApiResponse<MaintenanceTicket>>(BASE_URL, request)).data.data
  },
  async assign(id: number, request: AssignMaintenanceRequest): Promise<MaintenanceTicket> {
    return (await apiClient.patch<ApiResponse<MaintenanceTicket>>(`${BASE_URL}/${id}/assign`, request)).data.data
  },
  async start(id: number): Promise<MaintenanceTicket> {
    return (await apiClient.patch<ApiResponse<MaintenanceTicket>>(`${BASE_URL}/${id}/start`)).data.data
  },
  async getLogs(id: number, page = 0, size = 20, signal?: AbortSignal): Promise<ApiPage<MaintenanceLog>> {
    return (await apiClient.get<ApiResponse<ApiPage<MaintenanceLog>>>(`${BASE_URL}/${id}/logs`, { params: { page, size }, signal })).data.data
  },
  async addLog(id: number, request: MaintenanceLogRequest): Promise<MaintenanceLog> {
    return (await apiClient.post<ApiResponse<MaintenanceLog>>(`${BASE_URL}/${id}/logs`, request)).data.data
  },
  async resolve(id: number, request: ResolveMaintenanceRequest): Promise<MaintenanceTicket> {
    return (await apiClient.patch<ApiResponse<MaintenanceTicket>>(`${BASE_URL}/${id}/resolve`, request)).data.data
  },
  async close(id: number, request: CloseMaintenanceRequest = {}): Promise<MaintenanceTicket> {
    return (await apiClient.patch<ApiResponse<MaintenanceTicket>>(`${BASE_URL}/${id}/close`, request)).data.data
  },
  async cancel(id: number, request: CancelMaintenanceRequest): Promise<MaintenanceTicket> {
    return (await apiClient.patch<ApiResponse<MaintenanceTicket>>(`${BASE_URL}/${id}/cancel`, request)).data.data
  },
}
