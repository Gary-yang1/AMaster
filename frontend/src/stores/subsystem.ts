import { defineStore } from 'pinia'
import type { SubsystemCreateReq, SubsystemResp, PageResult, SubsystemUpdateReq } from '@/types'
import { createSubsystem, deleteSubsystem, pageSubsystems, updateSubsystem } from '@/api/subsystems'

export const useSubsystemStore = defineStore('subsystem', {
  state: () => ({
    items: [] as SubsystemResp[],
    loading: false,
    systemId: null as number | null,
    page: 0,
    size: 20,
    total: 0,
    keyword: ''
  }),
  actions: {
    async refresh(systemId: number) {
      this.systemId = systemId
      this.loading = true
      try {
        const res: PageResult<SubsystemResp> = await pageSubsystems(systemId, {
          page: this.page,
          size: this.size,
          keyword: this.keyword
        })
        this.items = res.records
        this.total = res.total
      } finally {
        this.loading = false
      }
    },
    async add(payload: SubsystemCreateReq) {
      const created = await createSubsystem(payload)
      this.items = [created, ...this.items]
    },
    async update(id: number, payload: SubsystemUpdateReq) {
      const updated = await updateSubsystem(id, payload)
      const index = this.items.findIndex((x) => x.id === id)
      if (index !== -1) {
        this.items[index] = updated
      }
    },
    async remove(id: number) {
      await deleteSubsystem(id)
      this.items = this.items.filter((x) => x.id !== id)
    }
  }
})
