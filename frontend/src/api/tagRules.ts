import { http } from './http'
import type { TagRuleReq, TagRuleResp } from '@/types'

export async function listTagRules(): Promise<TagRuleResp[]> {
  const { data } = await http.get<TagRuleResp[]>('/api/tag-rules')
  return data
}

export async function createTagRule(payload: TagRuleReq): Promise<TagRuleResp> {
  const { data } = await http.post<TagRuleResp>('/api/tag-rules', payload)
  return data
}

export async function updateTagRule(id: number, payload: TagRuleReq): Promise<TagRuleResp> {
  const { data } = await http.put<TagRuleResp>(`/api/tag-rules/${id}`, payload)
  return data
}

export async function deleteTagRule(id: number): Promise<void> {
  await http.delete(`/api/tag-rules/${id}`)
}
