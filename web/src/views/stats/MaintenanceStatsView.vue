<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>维保统计</h1>
        <p>查看维保计划执行、维保记录完成和设备到期提醒。</p>
      </div>
    </header>

    <section class="metrics">
      <article v-for="item in cards" :key="item.label" class="metric">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </article>
    </section>

    <section class="panel-grid">
      <div class="panel">
        <div class="panel-head">
          <h2>计划状态分布</h2>
        </div>
        <div v-for="item in data.planStatusStats || []" :key="item.label" class="stat-row">
          <div class="row-label">
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
          </div>
          <div class="bar-track">
            <div class="bar-fill" :style="{ width: ratio(item.value, data.totalPlanCount) + '%' }"></div>
          </div>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2>计划类型分布</h2>
        </div>
        <div v-for="item in data.planTypeStats || []" :key="item.label" class="stat-row">
          <div class="row-label">
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
          </div>
          <div class="bar-track">
            <div class="bar-fill warm" :style="{ width: ratio(item.value, data.totalPlanCount) + '%' }"></div>
          </div>
        </div>
      </div>
    </section>

    <section class="table-section">
      <div class="table-card">
        <div class="panel-head">
          <h2>设备维保次数 TOP</h2>
        </div>
        <table>
          <thead>
            <tr>
              <th>设备</th>
              <th>次数</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in data.equipmentStats || []" :key="item.label">
              <td>{{ item.label }}</td>
              <td>{{ item.value }}</td>
            </tr>
            <tr v-if="!(data.equipmentStats || []).length">
              <td colspan="2" class="empty-cell">暂无数据</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="table-card">
        <div class="panel-head">
          <h2>近 6 个月维保记录</h2>
        </div>
        <table>
          <thead>
            <tr>
              <th>月份</th>
              <th>记录数</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in data.monthlyStats || []" :key="item.label">
              <td>{{ item.label }}</td>
              <td>{{ item.value }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { statsApi } from '@/api'

const data = ref({
  totalPlanCount: 0,
  approvedPlanCount: 0,
  completedPlanCount: 0,
  totalRecordCount: 0,
  completedRecordCount: 0,
  overdueEquipmentCount: 0,
  dueSoonEquipmentCount: 0,
  planCompletionRate: 0,
  recordCompletionRate: 0,
  planStatusStats: [],
  planTypeStats: [],
  equipmentStats: [],
  monthlyStats: []
})

const cards = computed(() => [
  { label: '维保计划总数', value: data.value.totalPlanCount },
  { label: '已审核计划', value: data.value.approvedPlanCount },
  { label: '已完成计划', value: data.value.completedPlanCount },
  { label: '维保记录总数', value: data.value.totalRecordCount },
  { label: '记录完成率', value: `${data.value.recordCompletionRate}%` },
  { label: '超期设备', value: data.value.overdueEquipmentCount },
  { label: '7日内到期设备', value: data.value.dueSoonEquipmentCount }
])

function ratio(value, total) {
  if (!total) return 0
  return Math.min(100, Math.round((value / total) * 100))
}

onMounted(async () => {
  data.value = await statsApi.maintenance()
})
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 8px 0 0; color: #627385; }
.metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; }
.metric { background: #fff; border: 1px solid #e7edf5; border-radius: 12px; padding: 14px; }
.metric span { display: block; color: #667789; font-size: 13px; }
.metric strong { display: block; margin-top: 8px; font-size: 24px; color: #1f4fa6; }
.panel-grid, .table-section { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; }
.panel, .table-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; padding: 16px; }
.panel-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.panel-head h2 { margin: 0; font-size: 16px; }
.stat-row { display: grid; gap: 8px; margin-bottom: 12px; }
.row-label { display: flex; justify-content: space-between; gap: 12px; color: #2b3d50; }
.bar-track { height: 10px; border-radius: 999px; background: #edf2f8; overflow: hidden; }
.bar-fill { height: 100%; border-radius: 999px; background: linear-gradient(90deg, #2f73da 0%, #6aa6ff 100%); }
.bar-fill.warm { background: linear-gradient(90deg, #d97b2b 0%, #f0b46c 100%); }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 12px 0; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { color: #4c6177; }
.empty-cell { text-align: center; color: #748396; }
@media (max-width: 960px) { .panel-grid, .table-section { grid-template-columns: 1fr; } }
</style>
