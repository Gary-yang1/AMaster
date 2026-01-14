<template>
  <div class="page">
    <el-card class="page-card">
      <template #header>
        <div class="toolbar">
          <div class="toolbar-left">
            <el-button @click="goBack">返回</el-button>
            <el-select
              v-model="store.method"
              placeholder="Method"
              clearable
              style="width: 140px"
              @change="store.refresh(subsystemIdNum)"
            >
              <el-option label="GET" value="GET" />
              <el-option label="POST" value="POST" />
              <el-option label="PUT" value="PUT" />
              <el-option label="DELETE" value="DELETE" />
              <el-option label="ANY" value="ANY" />
          </el-select>
          <el-input
            v-model="store.keyword"
            placeholder="搜索 path/fullPath/class"
            clearable
            style="width: 260px"
            @keyup.enter="store.refresh(subsystemIdNum)"
          />
          <el-input
            v-model="store.tag"
            placeholder="按标签过滤"
            clearable
            style="width: 180px"
            @keyup.enter="store.refresh(subsystemIdNum)"
          />
          <el-input
            v-model="store.paramName"
            placeholder="按参数名过滤"
            clearable
            style="width: 180px"
            @keyup.enter="store.refresh(subsystemIdNum)"
          />
          </div>
          <div class="toolbar-right">
            <el-button :loading="store.loading" @click="store.refresh(subsystemIdNum)">刷新</el-button>
            <el-button type="primary" :loading="store.loading" @click="showSync = true">同步 API</el-button>
            <el-button @click="exportCsv">导出 CSV</el-button>
          </div>
        </div>
      </template>

      <el-table :data="store.items" style="width: 100%" border stripe @cell-dblclick="onCellDblClick">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="api-expand">
              <el-descriptions :column="1" size="small" border>
                <el-descriptions-item label="参数列表">
                  <el-table
                    :data="parseParams(row.paramTypes)"
                    size="small"
                    border
                    style="width: 100%"
                  >
                    <el-table-column prop="name" label="名称" min-width="160">
                      <template #default="{ row: p }">
                        <el-tag v-if="p.name" size="small" type="info">{{ p.name }}</el-tag>
                        <span v-else class="muted">-</span>
                      </template>
                    </el-table-column>
                    <el-table-column prop="type" label="类型" min-width="280">
                      <template #default="{ row: p }">
                        <el-tag size="small" effect="plain">{{ p.type }}</el-tag>
                      </template>
                    </el-table-column>
                  </el-table>
                  <span v-if="!parseParams(row.paramTypes).length" class="muted">暂无参数</span>
                </el-descriptions-item>
                <el-descriptions-item label="当前标签">
                  <el-space wrap>
                    <el-tag
                      v-for="tag in parseTags(row.tags)"
                      :key="tag"
                      size="small"
                      type="success"
                    >
                      {{ tag }}
                    </el-tag>
                    <span v-if="!parseTags(row.tags).length" class="muted">暂无标签</span>
                  </el-space>
                </el-descriptions-item>
                <el-descriptions-item label="自定义标签">
                  <div class="tag-editor">
                    <div class="tag-editor-list">
                      <el-tag
                        v-for="tag in parseTags(editingTags[row.id] ?? row.tags)"
                        :key="tag"
                        size="small"
                        closable
                        @close="handleRemoveTag(row.id, tag)"
                      >
                        {{ tag }}
                      </el-tag>
                    </div>
                    <div class="tag-editor-actions">
                      <el-input
                        v-model="tagInputs[row.id]"
                        size="small"
                        class="tag-input"
                        placeholder="输入标签"
                        @keyup.enter="handleAddTag(row.id)"
                      >
                        <template #append>
                          <el-button @click="handleAddTag(row.id)">+</el-button>
                        </template>
                      </el-input>
                      <el-button
                        size="small"
                        type="primary"
                        @click="saveTags(row.id)"
                      >
                        保存
                      </el-button>
                    </div>
                  </div>
                </el-descriptions-item>
              </el-descriptions>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="httpMethod" label="Method" width="100" />
        <el-table-column prop="path" label="Path" min-width="250">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.path || row.urlPath }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="标签" min-width="180">
          <template #default="{ row }">
            <el-tag
              v-for="tag in parseTags(row.tags).slice(0, 3)"
              :key="tag"
              size="small"
              style="margin-right: 4px"
            >
              {{ tag }}
            </el-tag>
            <span
              v-if="parseTags(row.tags).length > 3"
              class="muted"
              style="font-size: 12px"
            >
              等 {{ parseTags(row.tags).length }} 个
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="classname" label="Controller" min-width="300" show-overflow-tooltip />
        <el-table-column prop="name0" label="全限定类名" min-width="300" show-overflow-tooltip />
        <el-table-column prop="annotationsJson" label="Annotations" min-width="400" show-overflow-tooltip />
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
    <SyncNeo4jDialog v-model="showSync" @submit="onSyncWithConfig" />
  </div>
</template>

<style scoped>
.api-expand {
  padding: 12px 16px;
}

.tag-editor {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tag-editor-list {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.tag-editor-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tag-input {
  width: 200px;
}
</style>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useApiStore } from '@/stores/api'
import SyncNeo4jDialog from '@/components/SyncNeo4jDialog.vue'
import { syncApisWithConfig, updateApiTags } from '@/api/apis'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const store = useApiStore()

const subsystemIdNum = computed(() => Number(route.params.subsystemId))

onMounted(() => store.refresh(subsystemIdNum.value))

const editingTags = ref<Record<number, string>>({})
const tagInputs = ref<Record<number, string>>({})

function splitTopLevelComma(value: string): string[] {
  const out: string[] = []
  let depth = 0
  let buf = ''
  for (let i = 0; i < value.length; i++) {
    const ch = value[i]
    if (ch === '<') {
      depth++
      buf += ch
    } else if (ch === '>') {
      depth = Math.max(0, depth - 1)
      buf += ch
    } else if (ch === ',' && depth === 0) {
      const token = buf.trim()
      if (token.length > 0) out.push(token)
      buf = ''
    } else {
      buf += ch
    }
  }
  const last = buf.trim()
  if (last.length > 0) out.push(last)
  return out
}

function parseParams(value?: string): { type: string; name?: string }[] {
  if (!value) return []
  const items = splitTopLevelComma(value)
  const result: { type: string; name?: string }[] = []
  for (const item of items) {
    let type = item
    let name: string | undefined
    const idx = item.lastIndexOf(' ')
    if (idx > 0) {
      const maybeName = item.slice(idx + 1).trim()
      const maybeType = item.slice(0, idx).trim()
      if (maybeName && maybeType) {
        type = maybeType
        name = maybeName
      }
    }
    result.push({ type, name })
  }
  return result
}

function parseTags(value?: string) {
  if (!value) return []
  return value
    .split(',')
    .map((s) => s.trim())
    .filter((s) => s.length > 0)
}

function ensureEditingValue(id: number) {
  if (!(id in editingTags.value)) {
    const row = store.items.find((x) => x.id === id)
    editingTags.value[id] = row?.tags ?? ''
  }
}

function handleAddTag(id: number) {
  ensureEditingValue(id)
  const input = (tagInputs.value[id] ?? '').trim()
  if (!input) return
  const current = editingTags.value[id] ?? ''
  const set = new Set(parseTags(current))
  set.add(input)
  editingTags.value[id] = Array.from(set).join(',')
  tagInputs.value[id] = ''
}

function handleRemoveTag(id: number, tag: string) {
  ensureEditingValue(id)
  const current = editingTags.value[id] ?? ''
  const list = parseTags(current).filter((t) => t !== tag)
  editingTags.value[id] = list.join(',')
}

async function saveTags(id: number) {
  // If there's pending input in the box, add it first
  const pending = (tagInputs.value[id] ?? '').trim()
  if (pending) {
    handleAddTag(id)
  }

  ensureEditingValue(id)
  const tags = editingTags.value[id] ?? ''
  await updateApiTags(id, tags)
  const row = store.items.find((x) => x.id === id)
  if (row) {
    row.tags = tags
  }
  ElMessage.success('标签已更新')
}

function goBack() {
  router.back()
}

function onPageChange(p: number) {
  store.page = p - 1
  store.refresh(subsystemIdNum.value)
}

function onSizeChange(s: number) {
  store.size = s
  store.page = 0
  store.refresh(subsystemIdNum.value)
}

function exportCsv() {
  const base = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'
  const params = new URLSearchParams()
  if (store.method) params.set('method', store.method)
  if (store.keyword) params.set('keyword', store.keyword)
  if (store.tag) params.set('tag', store.tag)
  if (store.paramName) params.set('paramName', store.paramName)
  const url = `${base}/api/subsystems/${subsystemIdNum.value}/apis/export?${params.toString()}`
  window.open(url, '_blank')
}

const showSync = ref(false)
async function onSyncWithConfig(cfg: { uri: string; username: string; password: string }) {
  await syncApisWithConfig(subsystemIdNum.value, cfg)
  await store.refresh(subsystemIdNum.value)
}

function onCellDblClick(row: any, column: any) {
  let content = ''
  if (column.property === 'path') {
    content = row.path || row.urlPath
  } else if (column.property) {
    content = row[column.property]
  }

  if (content) {
    navigator.clipboard.writeText(String(content)).then(() => {
      ElMessage.success('已复制到剪贴板')
    }).catch(() => {
      ElMessage.error('复制失败')
    })
  }
}
</script>
