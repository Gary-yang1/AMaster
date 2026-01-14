<template>
  <el-dialog v-model="visible" :title="title" width="560px" destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" status-icon>
      <el-form-item label="名称" prop="name">
        <el-input v-model="form.name" placeholder="例如：订单系统" clearable />
      </el-form-item>
      <el-form-item label="BaseUrl" prop="baseUrl">
        <el-input v-model="form.baseUrl" placeholder="例如：http://localhost:8081" clearable />
      </el-form-item>
      <el-form-item label="版本">
        <el-input v-model="form.version" placeholder="例如：v1" clearable />
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="form.description" type="textarea" :rows="3" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { SystemCreateReq, SystemResp } from '@/types'

const props = defineProps<{ modelValue: boolean; initial?: SystemResp | null }>()
const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'submit', payload: SystemCreateReq): void
}>()

const visible = ref(props.modelValue)
watch(
  () => props.modelValue,
  (v) => {
    visible.value = v
  }
)
watch(visible, (v) => emit('update:modelValue', v))

const title = computed(() => (props.initial?.id ? '编辑系统' : '新建系统'))

const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<SystemCreateReq>({
  name: '',
  baseUrl: '',
  version: '',
  description: ''
})

const rules: FormRules<SystemCreateReq> = {
  name: [{ required: true, message: '请输入系统名称', trigger: 'blur' }],
  baseUrl: [{ required: true, message: '请输入 BaseUrl', trigger: 'blur' }]
}

watch(
  () => [props.initial, visible.value] as const,
  ([initial, v]) => {
    if (!v) return
    form.name = initial?.name ?? ''
    form.baseUrl = initial?.baseUrl ?? ''
    form.version = initial?.version ?? ''
    form.description = initial?.description ?? ''
  },
  { immediate: true }
)

async function submit() {
  saving.value = true
  try {
    await formRef.value?.validate()
    emit('submit', { ...form })
    visible.value = false
  } finally {
    saving.value = false
  }
}
</script>
