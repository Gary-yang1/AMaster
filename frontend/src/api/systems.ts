import { http } from './http'
import type { SystemCreateReq, SystemResp, PageResult } from '@/types'

export async function pageSystems(params: { page: number; size: number; keyword?: string }): Promise<PageResult<SystemResp>> {
  const { data } = await http.get<PageResult<SystemResp>>('/api/systems', { params })
  return data
}

export async function listSystems(): Promise<SystemResp[]> {
  const page = await pageSystems({ page: 0, size: 100 })
  return page.records
}

export async function createSystem(payload: SystemCreateReq): Promise<SystemResp> {
  const { data } = await http.post<SystemResp>('/api/systems', payload)
  return data
}

export async function deleteSystem(id: number): Promise<void> {
  await http.delete(`/api/systems/${id}`)
}
