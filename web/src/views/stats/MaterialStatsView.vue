<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>物资统计</h1>
        <p>查看物资消耗总量、金额趋势、物资 TOP 和设备成本分布。</p>
      </div>
    </header>

    <section class="metrics">
      <article class="metric">
        <span>消耗记录数</span>
        <strong>{{ data.totalUsageCount }}</strong>
      </article>
      <article class="metric">
        <span>总消耗数量</span>
        <strong>{{ formatNumber(data.totalQuantity) }}</strong>
      </article>
      <article class="metric">
        <span>总消耗金额</span>
        <strong>¥{{ formatMoney(data.totalCost) }}</strong>
      </article>
      <article class="metric">
        <span>物资种类数</span>
        <strong>{{ data.distinctMaterialCount }}</strong>
      </article>
    </section>

    <section class="panel-grid">
      <div class="panel">
        <div class="panel-head">
          <h2>消耗类型分布</h2>
        </div>
        <div v-for="item in data.usageTypeStats || []" :key="item.label" class="stat-row">
          <div class="row-label">
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
          </div>
          <div class="bar-track">
            <div class="bar-fill" :style="{ width: ratio(item.value, data.totalUsageCount) + '%' }"></div>
          </div>
        </div>
        <div v-if="!(data.usageTypeStats || []).length" class="empty-block">暂无数据</div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h2>近 6 个月消耗金额</h2>
        </div>
        <table>
          <thead>
            <tr>
              <th>月份</th>
              <th>金额</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in data.monthlyCostStats || []" :key="item.label">
              <td>{{ item.label }}</td>
              <td>¥{{ formatMoney(item.value) }}</td>
            </tr>
            <tr v-if="!(data.monthlyCostStats || []).length">
              <td colspan="2" class="empty-cell">暂无数据</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="table-section">
      <div class="table-card">
        <div class="panel-head">
          <h2>物资消耗金额 TOP</h2>
        </div>
        <table>
          <thead>
            <tr>
              <th>物资</th>
              <th>金额</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in data.topMaterials || []" :key="item.label">
              <td>{{ item.label }}</td>
              <td>¥{{ formatMoney(item.value) }}</td>
            </tr>
            <tr v-if="!(data.topMaterials || []).length">
              <td colspan="2" class="empty-cell">暂无数据</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="table-card">
        <div class="panel-head">
          <h2>设备物资消耗金额 TOP</h2>
        </div>
        <table>
          <thead>
            <tr>
              <th>设备</th>
              <th>金额</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in data.topEquipment || []" :key="item.label">
              <td>{{ item.label }}</td>
              <td>¥{{ formatMoney(item.value) }}</td>
            </tr>
            <tr v-if="!(data.topEquipment || []).length">
              <td colspan="2" class="empty-cell">暂无数据</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { statsApi } from '@/api'

const data = ref({
  totalUsageCount: 0,
  totalQuantity: 0,
  totalCost: 0,
  distinctMaterialCount: 0,
  usageTypeStats: [],
  topMaterials: [],
  topEquipment: [],
  monthlyCostStats: []
})

function ratio(value, total) {
  if (!total) return 0
  return Math.min(100, Math.round((value / total) * 100))
}

function formatNumber(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatMoney(value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

onMounted(async () => {
  data.value = await statsApi.material()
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
.empty-block { color: #748396; padding: 12px 0; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 12px 0; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { color: #4c6177; }
.empty-cell { text-align: center; color: #748396; }
@media (max-width: 960px) { .panel-grid, .table-section { grid-template-columns: 1fr; } }
</style>
