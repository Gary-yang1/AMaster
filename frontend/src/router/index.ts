import { createRouter, createWebHistory } from 'vue-router'
const SystemsView = () => import('@/views/SystemsView.vue')
const SubsystemsView = () => import('@/views/SubsystemsView.vue')
const ApiListView = () => import('@/views/ApiListView.vue')
const TagRulesView = () => import('@/views/TagRulesView.vue')

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', redirect: '/systems' },
    { path: '/systems', component: SystemsView },
    { path: '/systems/:systemId/subsystems', component: SubsystemsView, props: true },
    { path: '/subsystems/:subsystemId/apis', component: ApiListView, props: true },
    { path: '/tags', component: TagRulesView }
  ]
})

export default router
