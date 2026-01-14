import { http } from './http'
import type { SubsystemCreateReq, SubsystemResp, PageResult, SubsystemUpdateReq } from '@/types'

export async function pageSubsystems(
  systemId: number,
  params: { page: number; size: number; keyword?: string }
): Promise<PageResult<SubsystemResp>> {
  const { data } = await http.get<PageResult<SubsystemResp>>(`/api/systems/${systemId}/subsystems`, { params })
  return data
}

export async function listSubsystems(systemId: number): Promise<SubsystemResp[]> {
  const page = await pageSubsystems(systemId, { page: 0, size: 100 })
  return page.records
}

export async function createSubsystem(payload: SubsystemCreateReq): Promise<SubsystemResp> {
  const { data } = await http.post<SubsystemResp>(`/api/systems/${payload.systemId}/subsystems`, payload)
  return data
}

export async function updateSubsystem(id: number, payload: SubsystemUpdateReq): Promise<SubsystemResp> {
  const { data } = await http.put<SubsystemResp>(`/api/subsystems/${id}`, payload)
  return data
}

export async function deleteSubsystem(id: number): Promise<void> {
  await http.delete(`/api/subsystems/${id}`)
}

export async function uploadJar(id: number, file: File): Promise<void> {
  const formData = new FormData()
  formData.append('file', file)
  await http.post(`/api/subsystems/${id}/jar`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
