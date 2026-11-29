import apiClient from './apiClient'
import type { Machine, CreateMachineRequest, UpdateMachineRequest, MachineOperationalStatus } from '../types/machineApi'
export const machineService = {
 async getAll(){return (await apiClient.get<Machine[]>('/machines')).data},
 async getById(id:number){return (await apiClient.get<Machine>(`/machines/${id}`)).data},
 async create(data:CreateMachineRequest){return (await apiClient.post<Machine>('/machines',data)).data},
 async update(id:number,data:UpdateMachineRequest){return (await apiClient.put<Machine>(`/machines/${id}`,data)).data},
 async disable(id:number){await apiClient.delete(`/machines/${id}`)},
 async status(id:number,status:MachineOperationalStatus){return (await apiClient.patch<Machine>(`/machines/${id}/status`,null,{params:{status}})).data},
 async offline(id:number){return (await apiClient.patch<Machine>(`/machines/${id}/connection-status`,null,{params:{status:'OFFLINE'}})).data},
}
