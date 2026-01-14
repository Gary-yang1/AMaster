import { http } from './http'
import type { ApiEndpointResp, PageResult } from '@/types'

export async function listApis(subsystemId: number): Promise<ApiEndpointResp[]> {
  const { data } = await http.get<ApiEndpointResp[]>(`/api/subsystems/${subsystemId}/apis`)
  return data
}

export async function syncApis(subsystemId: number): Promise<{ count: number }> {
  const { data } = await http.post<{ count: number }>(`/api/subsystems/${subsystemId}/apis/sync`)
  return data
}

export async function syncApisWithConfig(
  subsystemId: number,
  cfg: { uri: string; username: string; password: string }
): Promise<{ count: number }> {
  const { data } = await http.post<{ count: number }>(`/api/subsystems/${subsystemId}/sync-apis`, cfg)
  return data
}
export async function pageApis(
  subsystemId: number,
  params: { page: number; size: number; method?: string; keyword?: string; tag?: string; paramName?: string }
): Promise<PageResult<ApiEndpointResp>> {
  const { data } = await http.get<PageResult<ApiEndpointResp>>(
    `/api/subsystems/${subsystemId}/apis/page`,
    { params }
  )
  return data
}

export async function scanParams(subsystemId: number): Promise<{ count: number }> {
  const { data } = await http.post<{ count: number }>(`/api/subsystems/${subsystemId}/scan-params`)
  return data
}

export async function updateApiTags(id: number, tags: string): Promise<ApiEndpointResp> {
  const { data } = await http.put<ApiEndpointResp>(`/api/apis/${id}/tags`, { tags })
  return data
}
