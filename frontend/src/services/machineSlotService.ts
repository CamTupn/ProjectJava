import apiClient from './apiClient'
import type { MachineSlot, SlotList, CreateSlotRequest, UpdateSlotRequest } from '../types/machineSlot'
export const machineSlotService = {
 async getAll(machineId:number){return (await apiClient.get<SlotList>(`/machines/${machineId}/slots`)).data.slots},
 async getById(id:number){return (await apiClient.get<MachineSlot>(`/machine-slots/${id}`)).data},
 async create(machineId:number,data:CreateSlotRequest){return (await apiClient.post<MachineSlot>(`/machines/${machineId}/slots`,data)).data},
 async update(id:number,data:UpdateSlotRequest){return (await apiClient.put<MachineSlot>(`/machine-slots/${id}`,data)).data},
 async status(id:number,status:'ERROR'|'AVAILABLE'){return (await apiClient.patch<MachineSlot>(`/machine-slots/${id}/status`,{status})).data},
 async disable(id:number){return (await apiClient.delete<MachineSlot>(`/machine-slots/${id}`)).data},
}
