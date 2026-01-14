<template>
  <el-dialog v-model="visible" title="同步 API 配置" width="560px" destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" status-icon>
      <el-form-item label="URI" prop="uri">
        <el-input v-model="form.uri" placeholder="bolt://localhost:7687" />
      </el-form-item>
      <el-form-item label="用户名" prop="username">
        <el-input v-model="form.username" />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input v-model="form.password" type="password" show-password />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">同步</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'

const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'submit', payload: { uri: string; username: string; password: string }): void
}>()

const visible = ref(props.modelValue)
watch(
  () => props.modelValue,
  (v) => {
    visible.value = v
  }
)
watch(visible, (v) => emit('update:modelValue', v))

const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<{ uri: string; username: string; password: string }>({
  uri: 'bolt://localhost:7687',
  username: 'neo4j',
  password: ''
})

const rules: FormRules<typeof form> = {
  uri: [{ required: true, message: '请输入 URI', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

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
