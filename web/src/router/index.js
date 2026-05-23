import { createRouter, createWebHistory } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'
import LoginView from '@/views/auth/LoginView.vue'
import DashboardView from '@/views/dashboard/DashboardView.vue'
import PlanAuditView from '@/views/audit/PlanAuditView.vue'
import DefectAuditView from '@/views/audit/DefectAuditView.vue'
import PurchaseMaterialSubmitView from '@/views/audit/PurchaseMaterialSubmitView.vue'
import PurchasePlanAuditView from '@/views/audit/PurchasePlanAuditView.vue'
import EquipmentLedgerView from '@/views/equipment/EquipmentLedgerView.vue'
import EquipmentDetailView from '@/views/equipment/EquipmentDetailView.vue'
import PlanManagementView from '@/views/maintenance/PlanManagementView.vue'
import RecordManagementView from '@/views/maintenance/RecordManagementView.vue'
import InspectionManagementView from '@/views/maintenance/InspectionManagementView.vue'
import DefectWorkorderView from '@/views/maintenance/DefectWorkorderView.vue'
import MaterialMasterView from '@/views/material/MaterialMasterView.vue'
import PurchaseMaterialView from '@/views/material/PurchaseMaterialView.vue'
import MaterialUsageView from '@/views/material/MaterialUsageView.vue'
import MaintenanceStatsView from '@/views/stats/MaintenanceStatsView.vue'
import DefectStatsView from '@/views/stats/DefectStatsView.vue'
import MaterialStatsView from '@/views/stats/MaterialStatsView.vue'
import UserRoleView from '@/views/system/UserRoleView.vue'
import { isAuthenticated } from '@/utils/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: LoginView,
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    component: AdminLayout,
    meta: { requiresAuth: true },
    children: [
      { path: '', name: 'dashboard', component: DashboardView },
      { path: 'audit/plan', name: 'audit-plan', component: PlanAuditView },
      { path: 'audit/defect', name: 'audit-defect', component: DefectAuditView },
      { path: 'audit/purchase', name: 'audit-purchase', component: PurchaseMaterialSubmitView },
      { path: 'audit/purchase-approve', name: 'audit-purchase-approve', component: PurchasePlanAuditView },
      { path: 'equipment/ledger', name: 'equipment-ledger', component: EquipmentLedgerView },
      { path: 'equipment/detail', name: 'equipment-detail', component: EquipmentDetailView },
      { path: 'maintenance/plan', name: 'maintenance-plan', component: PlanManagementView },
      { path: 'maintenance/record', name: 'maintenance-record', component: RecordManagementView },
      { path: 'maintenance/inspection', name: 'maintenance-inspection', component: InspectionManagementView },
      { path: 'maintenance/defect', name: 'maintenance-defect', component: DefectWorkorderView },
      { path: 'material/master', name: 'material-master', component: MaterialMasterView },
      { path: 'material/purchase', name: 'material-purchase', component: PurchaseMaterialView },
      { path: 'material/usage', name: 'material-usage', component: MaterialUsageView },
      { path: 'stats/maintenance', name: 'stats-maintenance', component: MaintenanceStatsView },
      { path: 'stats/defect', name: 'stats-defect', component: DefectStatsView },
      { path: 'stats/material', name: 'stats-material', component: MaterialStatsView },
      { path: 'system/users', name: 'system-users', component: UserRoleView }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.path === '/login' && isAuthenticated()) {
    const redirect = typeof to.query.redirect === 'string' ? to.query.redirect : '/'
    return redirect || '/'
  }

  if (to.meta.requiresAuth && !isAuthenticated()) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    }
  }

  return true
})

export default router
