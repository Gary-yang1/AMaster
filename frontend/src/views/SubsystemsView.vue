<template>
  <div class="page">
    <el-card class="page-card">
      <template #header>
        <div class="toolbar">
          <div class="toolbar-left">
            <el-button @click="router.push('/systems')">返回系统</el-button>
            <el-input
              v-model="store.keyword"
              placeholder="搜索子系统名称 / 描述"
              clearable
              style="width: 280px"
              @keyup.enter="store.refresh(systemIdNum)"
            />
          </div>
          <div class="toolbar-right">
            <el-button :loading="store.loading" @click="store.refresh(systemIdNum)">刷新</el-button>
            <el-button type="primary" @click="showCreate = true">新建子系统</el-button>
          </div>
        </div>
      </template>

      <el-table :data="store.items" style="width: 100%">
        <el-table-column prop="name" label="名称" width="220" />
        <el-table-column prop="version" label="版本" width="120" />
        <el-table-column prop="description" label="描述" />
        <el-table-column label="Jar" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.jarPath" type="success" size="small">已上传</el-tag>
            <el-tag v-else type="info" size="small">未上传</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="380" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="goApis(row.id)">API</el-button>
            <el-button size="small" type="primary" plain @click="onUploadClick(row.id)">上传Jar</el-button>
            <el-button size="small" type="success" plain :disabled="!row.jarPath" @click="onScanClick(row.id)">扫描参数</el-button>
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

    <SubsystemFormDialog
      v-model="showCreate"
      :system-id="systemIdNum"
      :initial="editingSubsystem"
      @submit="onCreate"
    />
    <input type="file" ref="fileInput" style="display: none" accept=".jar" @change="onFileChanged" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSubsystemStore } from '@/stores/subsystem'
import SubsystemFormDialog from '@/components/SubsystemFormDialog.vue'
import type { SubsystemCreateReq } from '@/types'
import { uploadJar } from '@/api/subsystems'
import { scanParams } from '@/api/apis'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const store = useSubsystemStore()
const showCreate = ref(false)
const editingSubsystem = ref(null)
const fileInput = ref<HTMLInputElement | null>(null)
const currentUploadId = ref<number | null>(null)

const systemIdNum = computed(() => Number(route.params.systemId))

onMounted(() => store.refresh(systemIdNum.value))

async function onCreate(payload: SubsystemCreateReq) {
  await store.add(payload)
}

function goApis(subsystemId: number) {
  router.push(`/subsystems/${subsystemId}/apis`)
}

function onUploadClick(id: number) {
  currentUploadId.value = id
  fileInput.value?.click()
}

async function onFileChanged(e: Event) {
  const files = (e.target as HTMLInputElement).files
  if (!files || files.length === 0) return
  if (!currentUploadId.value) return
  
  try {
    store.loading = true
    await uploadJar(currentUploadId.value, files[0])
    ElMessage.success('上传成功')
    await store.refresh(systemIdNum.value)
  } catch(e) {
    ElMessage.error('上传失败')
  } finally {
    store.loading = false
    currentUploadId.value = null
    if (fileInput.value) fileInput.value.value = ''
  }
}

async function onScanClick(id: number) {
  try {
    store.loading = true
    const res = await scanParams(id)
    ElMessage.success(`扫描完成，更新了 ${res.count} 个接口`)
  } catch(e) {
    ElMessage.error('扫描失败')
  } finally {
    store.loading = false
  }
}

function onPageChange(p: number) {
  store.page = p - 1
  store.refresh(systemIdNum.value)
}

function onSizeChange(s: number) {
  store.size = s
  store.page = 0
  store.refresh(systemIdNum.value)
}
</script>
