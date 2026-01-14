<template>
  <div class="page">
    <el-card class="page-card">
      <template #header>
        <div class="toolbar">
          <div class="toolbar-left">
            <el-button :loading="loading" @click="refresh">刷新</el-button>
            <el-button type="primary" @click="showCreate = true">新建标签规则</el-button>
          </div>
        </div>
      </template>

      <el-table :data="items" style="width: 100%">
        <el-table-column prop="label" label="标签" width="180" />
        <el-table-column prop="patterns" label="匹配模式（逗号分隔）" />
        <el-table-column label="启用" width="120">
          <template #default="{ row }">
            <el-switch :model-value="row.enabled" @change="onToggle(row)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="onRemove(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showCreate" title="新建标签规则" width="520px">
      <el-form :model="createForm" label-width="120px">
        <el-form-item label="标签" required>
          <el-input v-model="createForm.label" maxlength="128" show-word-limit />
        </el-form-item>
        <el-form-item label="匹配模式" required>
          <el-input
            v-model="createForm.patterns"
            type="textarea"
            :rows="3"
            maxlength="1024"
            show-word-limit
            placeholder="例如：multipartfile,inputstream,java.io.File"
          />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="createForm.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="onCreate">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showEdit" title="编辑标签规则" width="520px">
      <el-form :model="editForm" label-width="120px">
        <el-form-item label="标签" required>
          <el-input v-model="editForm.label" maxlength="128" show-word-limit />
        </el-form-item>
        <el-form-item label="匹配模式" required>
          <el-input
            v-model="editForm.patterns"
            type="textarea"
            :rows="3"
            maxlength="1024"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="editForm.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEdit = false">取消</el-button>
        <el-button type="primary" :loading="updating" @click="onUpdate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { TagRuleReq, TagRuleResp } from '@/types'
import { createTagRule, deleteTagRule, listTagRules, updateTagRule } from '@/api/tagRules'
import { ElMessage } from 'element-plus'

const items = ref<TagRuleResp[]>([])
const loading = ref(false)

const showCreate = ref(false)
const creating = ref(false)
const createForm = ref<TagRuleReq>({ label: '', patterns: '', enabled: true })

const showEdit = ref(false)
const updating = ref(false)
const editId = ref<number | null>(null)
const editForm = ref<TagRuleReq>({ label: '', patterns: '', enabled: true })

onMounted(() => refresh())

async function refresh() {
  loading.value = true
  try {
    const data = await listTagRules()
    items.value = data
  } finally {
    loading.value = false
  }
}

async function onCreate() {
  if (!createForm.value.label.trim() || !createForm.value.patterns.trim()) {
    ElMessage.error('请填写标签和匹配模式')
    return
  }
  creating.value = true
  try {
    await createTagRule({
      label: createForm.value.label.trim(),
      patterns: createForm.value.patterns.trim(),
      enabled: createForm.value.enabled
    })
    showCreate.value = false
    createForm.value = { label: '', patterns: '', enabled: true }
    ElMessage.success('创建成功')
    await refresh()
  } finally {
    creating.value = false
  }
}

function openEdit(row: TagRuleResp) {
  editId.value = row.id
  editForm.value = { label: row.label, patterns: row.patterns, enabled: row.enabled }
  showEdit.value = true
}

async function onUpdate() {
  if (editId.value == null) return
  if (!editForm.value.label.trim() || !editForm.value.patterns.trim()) {
    ElMessage.error('请填写标签和匹配模式')
    return
  }
  updating.value = true
  try {
    await updateTagRule(editId.value, {
      label: editForm.value.label.trim(),
      patterns: editForm.value.patterns.trim(),
      enabled: editForm.value.enabled
    })
    showEdit.value = false
    ElMessage.success('保存成功')
    await refresh()
  } finally {
    updating.value = false
  }
}

async function onToggle(row: TagRuleResp) {
  await updateTagRule(row.id, { label: row.label, patterns: row.patterns, enabled: !row.enabled })
  row.enabled = !row.enabled
}

async function onRemove(id: number) {
  await deleteTagRule(id)
  ElMessage.success('已删除')
  await refresh()
}
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.toolbar-left {
  display: flex;
  gap: 12px;
  align-items: center;
}
</style>
