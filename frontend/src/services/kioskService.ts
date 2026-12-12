import axios from 'axios'
import type { ApiResponse } from './apiClient'

export interface KioskProduct {
  slotId: number; slotNumber: number; productId: number; name: string
  description: string | null; fragranceNotes: string | null; imageUrl: string | null
  price: number; currency: string; volumePerSprayMl: number; available: boolean; availabilityReason?: string | null
}
export interface KioskOrder {
  id: number; machineId: number; slotId: number; productId: number; productName: string
  unitPrice: number; currency: string; status: string; expiresAt: string; accessToken?: string | null
}
export interface KioskPayment {
  id: number; orderId: number; paymentRef: string; provider: string; amount: number; currency: string; status: string
}
export interface KioskSession { id: number; token: string; machineId: number }
const client = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1', timeout: 15000 })
const key = 'scentstation-kiosk-order-v1'
export const machineId = Number(import.meta.env.VITE_KIOSK_MACHINE_ID)
export const configured = Number.isSafeInteger(machineId) && machineId > 0
export function readSession(): KioskSession | null {
  try {
    const s = JSON.parse(sessionStorage.getItem(key) || 'null') as KioskSession | null
    return s && Number.isSafeInteger(s.id) && s.id > 0 && typeof s.token === 'string' && s.token && s.machineId === machineId ? s : null
  } catch { return null }
}
export function saveSession(order: KioskOrder) {
  if (!order.accessToken || order.machineId !== machineId) throw new Error('Invalid kiosk order session')
  sessionStorage.setItem(key, JSON.stringify({ id: order.id, token: order.accessToken, machineId }))
}
export function clearSession() { sessionStorage.removeItem(key) }
const headers = (s: KioskSession) => ({ 'X-Order-Token': s.token })
export const kioskService = {
  async products(signal?: AbortSignal) {
    return (await client.get<ApiResponse<KioskProduct[]>>(`/kiosk/machines/${machineId}/catalog`, { signal })).data.data
  },
  async create(p: KioskProduct) {
    return (await client.post<ApiResponse<KioskOrder>>('/kiosk/orders', { machineId, slotId: p.slotId, productId: p.productId })).data.data
  },
  async order(s: KioskSession, signal?: AbortSignal) {
    return (await client.get<ApiResponse<KioskOrder>>(`/kiosk/orders/${s.id}`, { headers: headers(s), signal })).data.data
  },
  async payments(s: KioskSession, signal?: AbortSignal) {
    return (await client.get<KioskPayment[]>(`/kiosk/orders/${s.id}/payments`, { headers: headers(s), signal })).data
  },
  async demoEnabled(signal?: AbortSignal) {
    return (await client.get<{ enabled: boolean }>(`/kiosk/machines/${machineId}/demo-payment`, { signal })).data.enabled
  },
  async simulatePayment(s: KioskSession) {
    return (await client.post<KioskPayment>(`/kiosk/orders/${s.id}/demo-payment`, undefined, { headers: headers(s) })).data
  },
  async createPayment(s: KioskSession) {
    return (await client.post<KioskPayment>(`/kiosk/orders/${s.id}/payments`, undefined, { headers: headers(s) })).data
  },
}
export function expiryMs(value: string) {
  // Backend stores LocalDateTime in UTC; explicit offsets are preserved.
  return Date.parse(/(?:Z|[+-]\d\d:\d\d)$/i.test(value) ? value : `${value}Z`)
}
