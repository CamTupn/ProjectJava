import apiClient from './apiClient'

import type { ApiResponse } from './apiClient'

import type {
  OrderResponse,
  OrderFilters,
} from '../types/orderApiTypes'

export const orderService = {
  async getAll(
    filters: OrderFilters = {},
    signal?: AbortSignal,
  ): Promise<OrderResponse[]> {
    const response = await apiClient.get<
      ApiResponse<OrderResponse[]>
    >('/orders', {
      params: filters,
      signal,
    })

    return response.data.data
  },

  async getById(
    id: number,
    signal?: AbortSignal,
  ): Promise<OrderResponse> {
    const response = await apiClient.get<
      ApiResponse<OrderResponse>
    >(`/orders/${id}`, {
      signal,
    })

    return response.data.data
  },
}
