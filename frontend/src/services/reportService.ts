import apiClient from './apiClient'
import type { ApiResponse } from './apiClient'
import type { DispenseReportResponse, MachinePerformanceItemResponse, MachineReportFilters, OrderReportResponse, PageResponse, ReportFilters, RevenueReportResponse, TenantReportFilters, TenantReportItemResponse } from '../types/analyticsApiTypes'

export const reportService = {
  async getRevenue(filters: ReportFilters = {}, signal?: AbortSignal): Promise<RevenueReportResponse> {
    return (await apiClient.get<ApiResponse<RevenueReportResponse>>('/reports/revenue', { params: filters, signal })).data.data
  },
  async getOrders(filters: ReportFilters = {}, signal?: AbortSignal): Promise<OrderReportResponse> {
    return (await apiClient.get<ApiResponse<OrderReportResponse>>('/reports/orders', { params: filters, signal })).data.data
  },
  async getDispense(filters: ReportFilters = {}, signal?: AbortSignal): Promise<DispenseReportResponse> {
    return (await apiClient.get<ApiResponse<DispenseReportResponse>>('/reports/dispense', { params: filters, signal })).data.data
  },
  async getMachines(filters: MachineReportFilters = {}, signal?: AbortSignal): Promise<PageResponse<MachinePerformanceItemResponse>> {
    return (await apiClient.get<ApiResponse<PageResponse<MachinePerformanceItemResponse>>>('/reports/machines', { params: filters, signal })).data.data
  },
  async getTenants(filters: TenantReportFilters = {}, signal?: AbortSignal): Promise<PageResponse<TenantReportItemResponse>> {
    return (await apiClient.get<ApiResponse<PageResponse<TenantReportItemResponse>>>('/reports/tenants', { params: filters, signal })).data.data
  },
}
