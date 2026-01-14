export type SystemCreateReq = {
  name: string
  baseUrl: string
  version?: string
  description?: string
  classPrefix?: string
}

export type SystemResp = {
  id: number
  name: string
  baseUrl: string
  version?: string
  description?: string
}

export type SubsystemCreateReq = {
  systemId: number
  name: string
  version?: string
  description?: string
  classPrefix?: string
}

export type SubsystemUpdateReq = Omit<SubsystemCreateReq, 'systemId'>

export type SubsystemResp = {
  id: number
  systemId: number
  name: string
  version?: string
  description?: string
  classPrefix?: string
  jarPath?: string
}

export type ApiEndpointResp = {
  id: number
  subsystemId: number
  classname?: string
  name0?: string
  urlPath?: string
  annotationsJson?: string
  httpMethod?: string
  fullPath?: string
  path?: string
  tags?: string
  paramTypes?: string
}

export type PageResult<T> = {
  records: T[]
  total: number
  page: number
  size: number
}

export type TagRuleResp = {
  id: number
  label: string
  patterns: string
  enabled: boolean
}

export type TagRuleReq = {
  label: string
  patterns: string
  enabled?: boolean
}
