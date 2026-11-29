export type MachineConnectionStatus = 'ONLINE' | 'OFFLINE'
export type MachineOperationalStatus = 'ACTIVE' | 'MAINTENANCE' | 'DISABLED' | 'ERROR'
export interface Machine {
 id: number; tenantId: number; locationId: number | null;
 location: {id:number; name:string; address:string; status:string} | null;
 machineCode:string; serialNumber:string; deviceIdentity:string;
 connectionStatus:MachineConnectionStatus; operationalStatus:MachineOperationalStatus;
 firmwareVersion:string | null; lastPingAt:string | null; createdAt:string; updatedAt:string;
}
export interface UpdateMachineRequest { machineCode:string; serialNumber:string; deviceIdentity:string; locationId:number|null; firmwareVersion:string }
export interface CreateMachineRequest extends UpdateMachineRequest { tenantId?:number; connectionStatus?:MachineConnectionStatus; operationalStatus?:MachineOperationalStatus }
export type MachineRequest = CreateMachineRequest
