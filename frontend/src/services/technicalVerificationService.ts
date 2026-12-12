import apiClient, { type ApiResponse } from './apiClient'
import type { ApiPage } from '../types/monitoringApiTypes'
export type Outcome = 'SUCCESS' | 'FAILED' | 'PARTIAL' | 'UNKNOWN'
export type RejectionReason = 'INSUFFICIENT_EVIDENCE' | 'CONFLICTING_EVIDENCE' | 'INCORRECT_REPORT' | 'FURTHER_INVESTIGATION_REQUIRED'
export interface VerificationReport {
  technicianName?: string | null; reviewerName?: string | null; maintenanceTicketTitle?: string | null;
  reportId: number; commandId: number; technicianId: number; maintenanceLogId: number;
  maintenanceTicketId: number | null; evidenceDescription: string | null; outcome: Outcome;
  actualVolumeMl: number | null; status: 'PENDING' | 'APPROVED' | 'REJECTED'; createdAt: string;
  reviewerId: number | null; decidedAt: string | null; rejectionReason: RejectionReason | null;
}
const base = (id: number) => `/dispense-commands/${id}/technical-verifications`
export const technicalVerificationService = {
  async request(id: number) {
    return (await apiClient.post<ApiResponse<import('../types/maintenanceApiTypes').MaintenanceTicket>>(`${base(id)}/request`)).data.data
  },
  async list(id: number, page: number, signal: AbortSignal) {
    return (await apiClient.get<ApiResponse<ApiPage<VerificationReport>>>(base(id), { params: { page, size: 10 }, signal })).data.data
  },
  async submit(id: number, body: { maintenanceLogId: number; outcome: Outcome; actualVolumeMl: number | null }) {
    return (await apiClient.post<ApiResponse<{ reportId: number }>>(base(id), body)).data.data
  },
  async decide(id: number, reportId: number, body: { decision: 'APPROVE' | 'REJECT'; rejectionReason?: RejectionReason }) {
    return (await apiClient.post<ApiResponse<{ decision: string; commandStatus: string; inventoryChanged: boolean }>>(`${base(id)}/${reportId}/decision`, body)).data.data
  },
}
