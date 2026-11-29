import apiClient from './apiClient'
import type { Location, CreateLocationRequest, UpdateLocationRequest } from '../types/location'
export const locationService = {
  async getAll(): Promise<Location[]> {
    return (await apiClient.get<Location[]>('/locations')).data
  },
  async getById(id: number): Promise<Location> {
    return (await apiClient.get<Location>(`/locations/${id}`)).data
  },
  async create(data: CreateLocationRequest): Promise<Location> {
    return (await apiClient.post<Location>('/locations', data)).data
  },
  async update(id: number, data: UpdateLocationRequest): Promise<Location> {
    return (await apiClient.put<Location>(`/locations/${id}`, data)).data
  },
  async deactivate(id: number): Promise<void> {
    await apiClient.delete(`/locations/${id}`)
  },
}
