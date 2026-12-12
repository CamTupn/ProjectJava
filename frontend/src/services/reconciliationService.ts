import apiClient, { type ApiResponse } from './apiClient'
import type { OrderResponse } from '../types/orderApiTypes'
import type { DispenseCommand, DispenseExecution } from '../types/dispenseApiTypes'
export type Evidence = { id: number; outcome: string; actualVolumeMl: number | null; occurredAt: string }
export type CommandContext = { command: DispenseCommand; execution: DispenseExecution | null; deviceEvidence: Evidence[]; moreDeviceEvidence: boolean }
export type Incident = { code: string; team: string; canSynchronize: boolean; executionId: number | null }
export type OrderContext = { incident?: Incident; order: OrderResponse; dispense: CommandContext | null; payments: { id: number; status: string; amount: number; currency: string; provider: string; paidAt: string | null }[] }
export type AuditEntry = { id: number; actorUserId: number | null; action: string; createdAt: string; oldValues: Record<string, unknown> | null; newValues: Record<string, unknown> | null }
export type History = { content: AuditEntry[]; totalPages: number }
export type Kind = 'ORDER' | 'DISPENSE_COMMAND'
export type Request = { evidenceType: 'DEVICE_EVENT' | 'DISPENSE_EXECUTION' | 'PAYMENT'; evidenceId: number; reasonCode: string }
export type DispenseRequest = Request & { outcome: 'SUCCESS' | 'FAILED'; actualVolumeMl: number }
export type Result = { status: string; inventoryChanged: boolean; disposition?: string; slotHasUnreconciledCommands?: boolean }
const base = (kind: Kind, id: number) => `/${kind === 'ORDER' ? 'orders' : 'dispense-commands'}/${id}`
export const reconciliationService = {
  async order(id: number, signal: AbortSignal) { return (await apiClient.get<ApiResponse<OrderContext>>(`${base('ORDER', id)}/reconciliation`, { signal })).data.data },
  async command(id: number, signal: AbortSignal) { return (await apiClient.get<ApiResponse<CommandContext>>(`${base('DISPENSE_COMMAND', id)}/reconciliation`, { signal })).data.data },
  async history(type: Kind, entityId: number, page: number, signal: AbortSignal) { return (await apiClient.get<ApiResponse<History>>('/reconciliations', { params: { type, entityId, page, size: 10 }, signal })).data.data },
  async reconcile(kind: Kind, id: number, body: Request | DispenseRequest) { return (await apiClient.post<ApiResponse<Result>>(`${base(kind, id)}/reconcile`, body)).data.data },
}
