<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>物资消耗流水</h1>
        <p>记录维保过程中物资使用数量和金额，支持按设备与物资追溯。</p>
      </div>
      <input v-model.trim="keyword" class="search-input" type="text" placeholder="搜索设备、物资、规格或消耗类型" />
    </header>

    <section class="metrics">
      <article class="metric">
        <span>消耗记录数</span>
        <strong>{{ filteredRows.length }}</strong>
      </article>
      <article class="metric">
        <span>总消耗数量</span>
        <strong>{{ totalQuantity }}</strong>
      </article>
      <article class="metric">
        <span>总消耗金额</span>
        <strong>{{ totalAmount }}</strong>
      </article>
      <article class="metric">
        <span>涉及物资种类</span>
        <strong>{{ distinctMaterialCount }}</strong>
      </article>
    </section>

    <div class="table-card">
      <table>
        <thead>
          <tr>
            <th>时间</th>
            <th>设备</th>
            <th>物资</th>
            <th>规格</th>
            <th>数量</th>
            <th>单价</th>
            <th>金额</th>
            <th>消耗类型</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in filteredRows" :key="item.id">
            <td>{{ item.createTime || '-' }}</td>
            <td>{{ item.equipmentName || '-' }}</td>
            <td>{{ item.materialName || '-' }}</td>
            <td>{{ item.specification || '-' }}</td>
            <td>{{ formatNumber(item.quantity) }}</td>
            <td>¥{{ formatMoney(item.price) }}</td>
            <td>¥{{ formatMoney(item.total) }}</td>
            <td>{{ item.usageType || '-' }}</td>
          </tr>
          <tr v-if="!filteredRows.length">
            <td colspan="8" class="empty-cell">暂无物资消耗记录</td>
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
    [item.equipmentName, item.materialName, item.specification, item.usageType]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query))
  )
})

const totalQuantity = computed(() =>
  formatNumber(filteredRows.value.reduce((sum, item) => sum + Number(item.quantity || 0), 0))
)

const totalAmount = computed(() =>
  `¥${formatMoney(filteredRows.value.reduce((sum, item) => sum + Number(item.total || 0), 0))}`
)

const distinctMaterialCount = computed(() =>
  new Set(filteredRows.value.map((item) => item.materialId).filter(Boolean)).size
)

function formatNumber(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatMoney(value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

onMounted(async () => {
  rows.value = await materialApi.listUsage()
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
.table-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; overflow: hidden; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { background: #f8fafc; color: #4c6177; }
.empty-cell { text-align: center; color: #748396; }
</style>
