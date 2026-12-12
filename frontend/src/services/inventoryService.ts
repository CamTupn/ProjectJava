import apiClient from './apiClient'

export interface InventorySlot {
  slotId: number; machineId: number; machineCode: string; slotNumber: number
  productId: number | null; productName: string | null; capacityMl: number
  currentVolumeMl: number; remainingCapacityMl: number; lowStockThresholdMl: number
  status: 'AVAILABLE' | 'LOW_STOCK' | 'EMPTY' | 'ERROR' | 'DISABLED'
}
export interface RefillEvidence {
  slotId: number; productId: number | null; currentVolumeMl: number; capacityMl: number
  connectionStatus: string; readingId: number | null; measuredVolumeMl: number | null
  recordedAt: string | null; fresh: boolean; blockedReason: string | null
  refillLocked: boolean
}
export interface RefillRecord {
  id: number; slotId: number; machineId: number; productId: number; productName: string
  performedByUserId: number | null; volumeAddedMl: number; notes: string | null
  refilledAt: string; createdAt: string; slotCurrentVolumeMl: number | null; slotStatus: string | null
}
export interface RefillHistory { refill: RefillRecord; performerName: string | null }
export interface VerifiedRefill {
  slotId: number; expectedProductId: number; expectedCurrentVolumeMl: number
  volumeMl: number; notes: string; physicallyRefilled: boolean
}
export const inventoryService = {
  async list(signal?: AbortSignal) { return (await apiClient.get<InventorySlot[]>('/inventory', { signal })).data },
  async evidence(slotId: number, signal?: AbortSignal) { return (await apiClient.get<RefillEvidence>(`/inventory/refill-evidence/${slotId}`, { signal })).data },
  async history(slotId: number, signal?: AbortSignal) { return (await apiClient.get<RefillHistory[]>(`/inventory/refill-evidence/${slotId}/history`, { params: {limit: 50}, signal })).data },
  async lock(slotId: number) { await apiClient.post(`/inventory/refill-evidence/${slotId}/lock`) },
  async cancel(slotId: number) { await apiClient.post(`/inventory/refill-evidence/${slotId}/cancel`) },
  async record(data: VerifiedRefill) { return (await apiClient.post<RefillRecord>('/inventory/refill-evidence', data)).data },
}
