export type SlotStatus = 'AVAILABLE'|'LOW_STOCK'|'EMPTY'|'DISABLED'|'ERROR'
export interface MachineSlot { id:number; machineId:number; slotNumber:number; productId:number|null; productName:string|null; capacityMl:number; currentVolumeMl:number; lowStockThresholdMl:number; status:SlotStatus; createdAt:string; updatedAt:string }
export interface UpdateSlotRequest { slotNumber:number; productId:number|null; capacityMl:number; lowStockThresholdMl:number }
export interface CreateSlotRequest extends UpdateSlotRequest { currentVolumeMl:number }
export interface SlotList { machineId:number; totalSlots:number; slots:MachineSlot[] }
