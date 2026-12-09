import apiClient from './apiClient'
import axios from 'axios'
import type { DispenseCommand, DispenseExecution, DispenseStatus } from '../types/dispenseApiTypes'
export const dispenseService = {
  async getAll(filters: { machineId?: number; status?: DispenseStatus } = {}, signal?: AbortSignal) {
    return (await apiClient.get<DispenseCommand[]>('/dispense-commands', { params: filters, signal })).data
  },
  async getById(id: number, signal?: AbortSignal) {
    return (await apiClient.get<DispenseCommand>(`/dispense-commands/${id}`, { signal })).data
  },
  async getExecution(id: number, signal?: AbortSignal): Promise<DispenseExecution | null> {
    try {
      return (await apiClient.get<DispenseExecution>(`/dispense-commands/${id}/execution`, { signal })).data
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 404) return null
      throw error
    }
  },
}
