<template>
  <el-dialog v-model="visible" :title="title" width="560px" destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" status-icon>
      <el-form-item label="名称" prop="name">
        <el-input v-model="form.name" placeholder="例如：支付子系统" clearable />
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
import type { SubsystemCreateReq, SubsystemResp } from '@/types'

const props = defineProps<{ modelValue: boolean; systemId: number; initial?: SubsystemResp | null }>()
const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'submit', payload: SubsystemCreateReq): void
}>()

const visible = ref(props.modelValue)
watch(
  () => props.modelValue,
  (v) => {
    visible.value = v
  }
)
watch(visible, (v) => emit('update:modelValue', v))

const title = computed(() => (props.initial?.id ? '编辑子系统' : '新建子系统'))

const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<Omit<SubsystemCreateReq, 'systemId'>>({
  name: '',
  version: '',
  description: ''
})

const rules: FormRules<Omit<SubsystemCreateReq, 'systemId'>> = {
  name: [{ required: true, message: '请输入子系统名称', trigger: 'blur' }]
}

watch(
  () => [props.initial, visible.value] as const,
  ([initial, v]) => {
    if (!v) return
    form.name = initial?.name ?? ''
    form.version = initial?.version ?? ''
    form.description = initial?.description ?? ''
    form.classPrefix = initial?.classPrefix ?? ''
  },
  { immediate: true }
)

async function submit() {
  saving.value = true
  try {
    await formRef.value?.validate()
    emit('submit', { systemId: props.systemId, ...form })
    visible.value = false
  } finally {
    saving.value = false
  }
}
</script>
