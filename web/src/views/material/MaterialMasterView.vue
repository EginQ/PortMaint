<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>物资主数据</h1>
        <p>查看维保物资基础信息、库存、单价和状态。</p>
      </div>
      <input v-model.trim="keyword" class="search-input" type="text" placeholder="搜索物资名称、规格、单位或状态" />
    </header>

    <section class="metrics">
      <article class="metric">
        <span>物资总数</span>
        <strong>{{ filteredRows.length }}</strong>
      </article>
      <article class="metric">
        <span>库存总量</span>
        <strong>{{ totalStock }}</strong>
      </article>
      <article class="metric">
        <span>库存总值</span>
        <strong>{{ totalStockValue }}</strong>
      </article>
      <article class="metric">
        <span>启用物资</span>
        <strong>{{ enabledCount }}</strong>
      </article>
    </section>

    <section class="inventory-overview">
      <article class="chart-card">
        <div class="card-head">
          <div>
            <h2>库存状况饼图</h2>
            <p>按缺货、低库存和库存充足三个维度展示当前物资状态。</p>
          </div>
          <div class="chart-total">
            <span>纳入统计</span>
            <strong>{{ inventorySegments.total }}</strong>
          </div>
        </div>

        <div class="chart-layout">
          <div class="pie-shell">
            <div class="pie-chart" :style="{ background: inventorySegments.gradient }">
              <div class="pie-center">
                <strong>{{ inventorySegments.total }}</strong>
                <span>项物资</span>
              </div>
            </div>
          </div>

          <div class="legend-list">
            <div v-for="segment in inventorySegments.items" :key="segment.label" class="legend-item">
              <span class="legend-dot" :style="{ background: segment.color }"></span>
              <div class="legend-copy">
                <strong>{{ segment.label }}</strong>
                <span>{{ segment.count }} 项 / {{ segment.percent }}%</span>
              </div>
            </div>
          </div>
        </div>
      </article>
    </section>

    <div class="table-card">
      <table>
        <thead>
          <tr>
            <th>物资名称</th>
            <th>规格</th>
            <th>单位</th>
            <th>库存</th>
            <th>单价</th>
            <th>状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in filteredRows" :key="item.id">
            <td>{{ item.name || '-' }}</td>
            <td>{{ item.specification || '-' }}</td>
            <td>{{ item.unit || '-' }}</td>
            <td>{{ formatNumber(item.stock) }}</td>
            <td>¥{{ formatMoney(item.price) }}</td>
            <td>
              <span class="status-badge" :class="item.status === '启用' ? 'ok' : 'muted'">
                {{ item.status || '-' }}
              </span>
            </td>
          </tr>
          <tr v-if="!filteredRows.length">
            <td colspan="6" class="empty-cell">暂无物资数据</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { materialApi } from '@/api'

const rows = ref([])
const keyword = ref('')

const filteredRows = computed(() => {
  if (!keyword.value) return rows.value
  const query = keyword.value.toLowerCase()
  return rows.value.filter((item) =>
    [item.name, item.specification, item.unit, item.status]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query))
  )
})

const totalStock = computed(() =>
  formatNumber(filteredRows.value.reduce((sum, item) => sum + Number(item.stock || 0), 0))
)

const totalStockValue = computed(() =>
  `¥${formatMoney(filteredRows.value.reduce((sum, item) => sum + Number(item.stock || 0) * Number(item.price || 0), 0))}`
)

const enabledCount = computed(() => filteredRows.value.filter((item) => item.status === '启用').length)

const inventorySegments = computed(() => {
  const outOfStock = filteredRows.value.filter((item) => Number(item.stock || 0) <= 0).length
  const lowStock = filteredRows.value.filter((item) => {
    const stock = Number(item.stock || 0)
    return stock > 0 && stock <= 10
  }).length
  const healthyStock = Math.max(filteredRows.value.length - outOfStock - lowStock, 0)
  const total = filteredRows.value.length || 1

  const rawItems = [
    { label: '缺货', count: outOfStock, color: '#d95c4f' },
    { label: '低库存', count: lowStock, color: '#e8a93a' },
    { label: '库存充足', count: healthyStock, color: '#2f73da' }
  ]

  let start = 0
  const items = rawItems.map((item) => {
    const percent = filteredRows.value.length ? Number(((item.count / filteredRows.value.length) * 100).toFixed(1)) : 0
    const end = start + (item.count / total) * 360
    const segment = {
      ...item,
      percent,
      start,
      end
    }
    start = end
    return segment
  })

  const gradient = items.every((item) => item.count === 0)
    ? '#dfe7f1'
    : `conic-gradient(${items
        .filter((item) => item.count > 0)
        .map((item) => `${item.color} ${item.start}deg ${item.end}deg`)
        .join(', ')})`

  return {
    total: filteredRows.value.length,
    items,
    gradient
  }
})

function formatNumber(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatMoney(value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

onMounted(async () => {
  rows.value = await materialApi.listMaterials()
})
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 8px 0 0; color: #627385; }
.search-input { min-width: 280px; padding: 10px 12px; border: 1px solid #d7e0eb; border-radius: 10px; }
.metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; }
.metric { background: #fff; border: 1px solid #e7edf5; border-radius: 12px; padding: 14px; }
.metric span { display: block; color: #667789; font-size: 13px; }
.metric strong { display: block; margin-top: 8px; font-size: 24px; color: #1f4fa6; }
.inventory-overview { display: grid; }
.chart-card { background: linear-gradient(135deg, #fff 0%, #f7fbff 100%); border: 1px solid #e7edf5; border-radius: 14px; padding: 18px; }
.card-head { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; align-items: flex-start; }
.card-head h2 { margin: 0; font-size: 18px; }
.card-head p { margin: 8px 0 0; color: #627385; }
.chart-total { min-width: 110px; padding: 12px 14px; border-radius: 12px; background: #edf5ff; text-align: right; }
.chart-total span { display: block; font-size: 12px; color: #5e7390; }
.chart-total strong { display: block; margin-top: 6px; font-size: 24px; color: #1f4fa6; }
.chart-layout { display: grid; grid-template-columns: 240px minmax(0, 1fr); gap: 24px; align-items: center; margin-top: 18px; }
.pie-shell { display: grid; place-items: center; }
.pie-chart { width: 190px; height: 190px; border-radius: 50%; display: grid; place-items: center; box-shadow: inset 0 0 0 1px rgba(255,255,255,0.7); }
.pie-center { width: 108px; height: 108px; border-radius: 50%; background: #fff; display: grid; place-items: center; box-shadow: 0 8px 20px rgba(26, 57, 100, 0.08); text-align: center; }
.pie-center strong { display: block; font-size: 28px; color: #1f4fa6; line-height: 1; }
.pie-center span { display: block; margin-top: 6px; font-size: 12px; color: #6f8195; }
.legend-list { display: grid; gap: 12px; }
.legend-item { display: flex; align-items: center; gap: 12px; padding: 12px 14px; border-radius: 12px; background: #fff; border: 1px solid #edf2f7; }
.legend-dot { width: 12px; height: 12px; border-radius: 50%; flex: 0 0 auto; }
.legend-copy { display: grid; gap: 4px; }
.legend-copy strong { font-size: 14px; color: #1f2d3d; }
.legend-copy span { font-size: 13px; color: #6c7d90; }
.table-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; overflow: hidden; }
.status-badge { display: inline-flex; padding: 4px 10px; border-radius: 999px; font-size: 12px; }
.status-badge.ok { background: #e8f7ee; color: #21864a; }
.status-badge.muted { background: #eef2f7; color: #6c7d90; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { background: #f8fafc; color: #4c6177; }
.empty-cell { text-align: center; color: #748396; }
@media (max-width: 960px) {
  .chart-layout { grid-template-columns: 1fr; }
}
</style>
