<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>审核首页</h1>
        <p>查看计划审核、缺陷审核和当前待办。</p>
      </div>
      <RouterLink class="action-link" to="/audit/plan">进入计划审核</RouterLink>
    </header>

    <section class="metrics">
      <article v-for="item in cards" :key="item.label" class="metric">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </article>
    </section>

    <section class="shortcut-grid">
      <RouterLink to="/audit/plan" class="shortcut-card">
        <strong>维保计划审核</strong>
        <span>处理待审核计划</span>
      </RouterLink>
      <RouterLink to="/audit/defect" class="shortcut-card">
        <strong>缺陷审核中心</strong>
        <span>处理巡检上报缺陷</span>
      </RouterLink>
      <RouterLink to="/stats/maintenance" class="shortcut-card">
        <strong>维保统计</strong>
        <span>查看计划执行与设备到期情况</span>
      </RouterLink>
      <RouterLink to="/stats/defect" class="shortcut-card">
        <strong>故障统计</strong>
        <span>查看故障分布与闭环情况</span>
      </RouterLink>
    </section>

    <section class="content-grid">
      <div class="table-card">
        <div class="card-head">
          <h2>待审核维保计划</h2>
          <RouterLink to="/audit/plan">更多</RouterLink>
        </div>
        <table>
          <thead>
            <tr>
              <th>计划编号</th>
              <th>设备</th>
              <th>类型</th>
              <th>计划时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in summary.pendingPlans || []" :key="item.id">
              <td>{{ item.planNo }}</td>
              <td>{{ item.equipmentName || '-' }}</td>
              <td>{{ item.planType || '-' }}</td>
              <td>{{ item.startTime || '-' }} 至 {{ item.endTime || '-' }}</td>
            </tr>
            <tr v-if="!(summary.pendingPlans || []).length">
              <td colspan="4" class="empty-cell">暂无待审核计划</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="table-card">
        <div class="card-head">
          <h2>待审核缺陷</h2>
          <RouterLink to="/audit/defect">更多</RouterLink>
        </div>
        <table>
          <thead>
            <tr>
              <th>设备</th>
              <th>缺陷描述</th>
              <th>严重级别</th>
              <th>上报时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in summary.pendingDefects || []" :key="item.id">
              <td>{{ item.equipmentName || '-' }}</td>
              <td class="desc-cell">{{ item.defectDesc || '-' }}</td>
              <td>{{ item.severity || '-' }}</td>
              <td>{{ formatDateTime(item.reportTime) }}</td>
            </tr>
            <tr v-if="!(summary.pendingDefects || []).length">
              <td colspan="4" class="empty-cell">暂无待审核缺陷</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { dashboardApi } from '@/api'

const summary = ref({
  pendingPlanCount: 0,
  pendingDefectCount: 0,
  approvedThisMonthCount: 0,
  rejectedThisMonthCount: 0,
  overduePlanCount: 0,
  openDefectCount: 0,
  pendingPlans: [],
  pendingDefects: []
})

const cards = computed(() => [
  { label: '待审核计划', value: summary.value.pendingPlanCount },
  { label: '待审核缺陷', value: summary.value.pendingDefectCount },
  { label: '本月审核通过', value: summary.value.approvedThisMonthCount },
  { label: '本月审核驳回', value: summary.value.rejectedThisMonthCount },
  { label: '超期计划', value: summary.value.overduePlanCount },
  { label: '未闭环故障', value: summary.value.openDefectCount }
])

function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ')
}

onMounted(async () => {
  summary.value = await dashboardApi.fetchSummary()
})
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; align-items: center; }
.page-header h1 { margin: 0; font-size: 24px; color: #1d2b3a; }
.page-header p { margin: 8px 0 0; color: #5f6d7b; }
.action-link { padding: 10px 14px; border-radius: 10px; background: #1f4fa6; color: #fff; text-decoration: none; }
.metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; }
.metric { background: linear-gradient(135deg, #f4f8ff 0%, #ebf2ff 100%); border: 1px solid #dbe6ff; border-radius: 12px; padding: 14px; }
.metric span { display: block; color: #5e6b7a; font-size: 13px; }
.metric strong { display: block; margin-top: 8px; font-size: 24px; color: #1f4fa6; }
.shortcut-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 12px; }
.shortcut-card { display: grid; gap: 6px; background: #fff; border: 1px solid #e7edf5; border-radius: 12px; padding: 16px; text-decoration: none; color: #223548; }
.shortcut-card strong { font-size: 16px; }
.shortcut-card span { color: #67788a; font-size: 13px; }
.content-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; }
.table-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; overflow: hidden; }
.card-head { display: flex; justify-content: space-between; align-items: center; padding: 16px; border-bottom: 1px solid #eef2f7; }
.card-head h2 { margin: 0; font-size: 16px; }
.card-head a { color: #1f4fa6; text-decoration: none; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; vertical-align: top; }
th { background: #f8fafc; color: #4c6177; }
.desc-cell { max-width: 320px; color: #43576b; }
.empty-cell { text-align: center; color: #748396; }
@media (max-width: 960px) { .content-grid { grid-template-columns: 1fr; } }
</style>
