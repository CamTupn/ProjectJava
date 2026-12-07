import apiClient from './apiClient'

import type {
  PaymentResponse,
  PaymentFilters,
} from '../types/paymentApiTypes'

export const paymentService = {
  async getAll(
    filters: PaymentFilters = {},
    signal?: AbortSignal,
  ): Promise<PaymentResponse[]> {
    const response = await apiClient.get<
      PaymentResponse[]
    >('/payments', {
      params: filters,
      signal,
    })

    return response.data
  },

  async getById(
    id: number,
    signal?: AbortSignal,
  ): Promise<PaymentResponse> {
    const response = await apiClient.get<
      PaymentResponse
    >(`/payments/${id}`, {
      signal,
    })

    return response.data
  },

  async getByOrderId(
    orderId: number,
    signal?: AbortSignal,
  ): Promise<PaymentResponse[]> {
    const response = await apiClient.get<
      PaymentResponse[]
    >('/payments', {
      params: { orderId },
      signal,
    })

    return response.data
  },
}
