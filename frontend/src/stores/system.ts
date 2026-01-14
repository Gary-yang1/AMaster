import { defineStore } from 'pinia'
import type { SystemCreateReq, SystemResp, PageResult } from '@/types'
import { createSystem, deleteSystem, pageSystems } from '@/api/systems'

export const useSystemStore = defineStore('system', {
  state: () => ({
    items: [] as SystemResp[],
    loading: false,
    page: 0,
    size: 20,
    total: 0,
    keyword: ''
  }),
  actions: {
    async refresh() {
      this.loading = true
      try {
        const res: PageResult<SystemResp> = await pageSystems({ page: this.page, size: this.size, keyword: this.keyword })
        this.items = res.records
        this.total = res.total
      } finally {
        this.loading = false
      }
    },
    async add(payload: SystemCreateReq) {
      const created = await createSystem(payload)
      this.items = [created, ...this.items]
    },
    async remove(id: number) {
      await deleteSystem(id)
      this.items = this.items.filter((x) => x.id !== id)
    }
  }
})
