export interface ApiPage<T> { content: T[]; number: number; size: number; totalElements: number; totalPages: number }
export interface MonitoringOverview { totalMachines: number; onlineMachines: number; offlineMachines: number; activeAlerts: number; openAlerts: number; acknowledgedAlerts: number }
export interface MachineMonitoring { machineId: number; machineCode: string; deviceIdentity: string; connectionStatus: string; operationalStatus: string; lastPingAt: string | null; activeAlertCount: number }
export interface SensorReading { id: number; machineId: number; slotId: number | null; sensorType: string; sensorValue: number; unit: string | null; recordedAt: string }
export interface DeviceEvent { id: number; machineId: number; eventType: string; eventCode: string | null; severity: string | null; message: string | null; payload: string | null; occurredAt: string; receivedAt: string }
