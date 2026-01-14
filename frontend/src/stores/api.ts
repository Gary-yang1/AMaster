import { defineStore } from 'pinia'
import type { ApiEndpointResp, PageResult } from '@/types'
import { pageApis, syncApis } from '@/api/apis'

export const useApiStore = defineStore('api', {
  state: () => ({
    items: [] as ApiEndpointResp[],
    loading: false,
    subsystemId: null as number | null,
    page: 0,
    size: 20,
    total: 0,
    method: '',
    keyword: '',
    tag: '',
    paramName: ''
  }),
  actions: {
    async refresh(subsystemId: number) {
      this.subsystemId = subsystemId
      this.loading = true
      try {
        const res: PageResult<ApiEndpointResp> = await pageApis(
          subsystemId,
          {
            page: this.page,
            size: this.size,
            method: this.method,
            keyword: this.keyword,
            tag: this.tag,
            paramName: this.paramName
          }
        )
        this.items = res.records
        this.total = res.total
      } finally {
        this.loading = false
      }
    },
    async sync(subsystemId: number) {
      await syncApis(subsystemId)
      await this.refresh(subsystemId)
    }
  }
})
