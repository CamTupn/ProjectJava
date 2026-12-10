export type AlertStatus = 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED' | 'DISMISSED'
export type AlertAction = 'acknowledge' | 'resolve' | 'dismiss'
export interface AlertRecord { id: number; tenantId: number; machineId: number; machineCode: string; slotId: number | null; slotNumber: number | null; deviceEventId: number | null; assignedToUserId: number | null; type: string; severity: string; title: string; message: string | null; status: AlertStatus; triggeredAt: string; acknowledgedAt: string | null; resolvedAt: string | null; createdAt: string; updatedAt: string }
