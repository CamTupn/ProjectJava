import apiClient from './apiClient'
import type { ApiResponse } from './apiClient'
import type { AlertDashboardResponse, AnalyticsScope, DashboardFilters, DashboardOverviewResponse, DispenseDashboardResponse, InventoryDashboardResponse, MachineDashboardResponse, MaintenanceDashboardResponse, OrderDashboardResponse, RevenueDashboardResponse } from '../types/analyticsApiTypes'

export const dashboardService = {
  async getOverview(filters: DashboardFilters = {}, signal?: AbortSignal): Promise<DashboardOverviewResponse> {
    return (await apiClient.get<ApiResponse<DashboardOverviewResponse>>('/dashboard/overview', { params: filters, signal })).data.data
  },
  async getMachines(filters: AnalyticsScope = {}, signal?: AbortSignal): Promise<MachineDashboardResponse> {
    return (await apiClient.get<ApiResponse<MachineDashboardResponse>>('/dashboard/machines', { params: filters, signal })).data.data
  },
  async getOrders(filters: DashboardFilters = {}, signal?: AbortSignal): Promise<OrderDashboardResponse> {
    return (await apiClient.get<ApiResponse<OrderDashboardResponse>>('/dashboard/orders', { params: filters, signal })).data.data
  },
  async getRevenue(filters: DashboardFilters = {}, signal?: AbortSignal): Promise<RevenueDashboardResponse> {
    return (await apiClient.get<ApiResponse<RevenueDashboardResponse>>('/dashboard/revenue', { params: filters, signal })).data.data
  },
  async getDispense(filters: DashboardFilters = {}, signal?: AbortSignal): Promise<DispenseDashboardResponse> {
    return (await apiClient.get<ApiResponse<DispenseDashboardResponse>>('/dashboard/dispense', { params: filters, signal })).data.data
  },
  async getInventory(filters: AnalyticsScope = {}, signal?: AbortSignal): Promise<InventoryDashboardResponse> {
    return (await apiClient.get<ApiResponse<InventoryDashboardResponse>>('/dashboard/inventory', { params: filters, signal })).data.data
  },
  async getAlerts(filters: AnalyticsScope = {}, signal?: AbortSignal): Promise<AlertDashboardResponse> {
    return (await apiClient.get<ApiResponse<AlertDashboardResponse>>('/dashboard/alerts', { params: filters, signal })).data.data
  },
  async getMaintenance(filters: AnalyticsScope = {}, signal?: AbortSignal): Promise<MaintenanceDashboardResponse> {
    return (await apiClient.get<ApiResponse<MaintenanceDashboardResponse>>('/dashboard/maintenance', { params: filters, signal })).data.data
  },
}
