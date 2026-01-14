<template>
  <el-container style="height: 100%">
    <el-aside width="220px" style="background: #001529">
      <div style="height: 56px; display: flex; align-items: center; padding: 0 16px; color: #fff; font-weight: 700">
        API 管理
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#001529"
        text-color="#cfd3dc"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/systems">系统管理</el-menu-item>
        <el-menu-item index="/tags">标签管理</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header
        style="
          height: 56px;
          display: flex;
          align-items: center;
          justify-content: space-between;
          background: #ffffff;
          border-bottom: 1px solid var(--el-border-color-lighter);
        "
      >
        <el-breadcrumb separator="/">
          <el-breadcrumb-item to="/systems">系统管理</el-breadcrumb-item>
          <el-breadcrumb-item v-if="crumbs.length >= 2" :to="crumbs[1].to">{{ crumbs[1].label }}</el-breadcrumb-item>
          <el-breadcrumb-item v-if="crumbs.length >= 3">{{ crumbs[2].label }}</el-breadcrumb-item>
        </el-breadcrumb>

        <div style="display: flex; gap: 12px; align-items: center">
          <el-link href="http://localhost:8080/swagger-ui.html" target="_blank">Swagger</el-link>
          <el-link href="http://localhost:8080/actuator/health" target="_blank">Health</el-link>
        </div>
      </el-header>

      <el-main style="padding: 0">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const activeMenu = computed(() => {
  if (route.path.startsWith('/systems')) return '/systems'
  if (route.path.startsWith('/subsystems')) return '/systems'
  if (route.path.startsWith('/tags')) return '/tags'
  return '/systems'
})

const crumbs = computed(() => {
  const path = route.path
  if (path.startsWith('/systems/') && path.includes('/subsystems')) {
    const systemId = String(route.params.systemId ?? '')
    return [
      { label: '系统管理', to: '/systems' },
      { label: `系统 ${systemId} 子系统`, to: `/systems/${systemId}/subsystems` }
    ]
  }
  if (path.startsWith('/subsystems/') && path.endsWith('/apis')) {
    const subsystemId = String(route.params.subsystemId ?? '')
    return [
      { label: '系统管理', to: '/systems' },
      { label: `子系统 ${subsystemId}`, to: '' },
      { label: 'API 列表', to: '' }
    ]
  }
  if (path.startsWith('/tags')) {
    return [{ label: '标签管理', to: '/tags' }]
  }
  return [{ label: '系统管理', to: '/systems' }]
})
</script>
