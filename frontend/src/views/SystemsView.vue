<template>
  <div class="page">
    <el-card class="page-card">
      <template #header>
        <div class="toolbar">
          <div class="toolbar-left">
            <el-input
              v-model="store.keyword"
              placeholder="搜索系统名称 / BaseUrl"
              clearable
              style="width: 280px"
              @keyup.enter="store.refresh()"
            />
          </div>
          <div class="toolbar-right">
            <el-button :loading="store.loading" @click="store.refresh()">刷新</el-button>
            <el-button type="primary" @click="showCreate = true">新建系统</el-button>
          </div>
        </div>
      </template>

      <el-table :data="store.items" style="width: 100%">
        <el-table-column prop="name" label="名称" width="220" />
        <el-table-column prop="baseUrl" label="BaseUrl" />
        <el-table-column prop="version" label="版本" width="120" />
        <el-table-column prop="description" label="描述" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="goSubsystems(row.id)">子系统</el-button>
            <el-button size="small" type="danger" @click="store.remove(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="display: flex; justify-content: flex-end; padding-top: 12px">
        <el-pagination
          background
          layout="sizes, prev, pager, next, jumper, ->, total"
          :page-sizes="[10, 20, 50, 100]"
          :page-size="store.size"
          :current-page="store.page + 1"
          :total="store.total"
          @current-change="onPageChange"
          @size-change="onSizeChange"
        />
      </div>
    </el-card>

    <SystemFormDialog v-model="showCreate" @submit="onCreate" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useSystemStore } from '@/stores/system'
import SystemFormDialog from '@/components/SystemFormDialog.vue'
import type { SystemCreateReq } from '@/types'

const router = useRouter()
const store = useSystemStore()
const showCreate = ref(false)

onMounted(() => store.refresh())

async function onCreate(payload: SystemCreateReq) {
  await store.add(payload)
}

function goSubsystems(systemId: number) {
  router.push(`/systems/${systemId}/subsystems`)
}

function onPageChange(p: number) {
  store.page = p - 1
  store.refresh()
}

function onSizeChange(s: number) {
  store.size = s
  store.page = 0
  store.refresh()
}
</script>
