<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>采购材料管理</h1>
        <p>查看采购计划、审批状态及采购明细，为维保物资采购提供支撑。</p>
      </div>
      <input
        v-model.trim="keyword"
        class="search-input"
        type="text"
        placeholder="搜索采购单号、设备、标题、物料或状态"
      />
    </header>

    <section class="metrics">
      <article class="metric">
        <span>采购计划数</span>
        <strong>{{ filteredRows.length }}</strong>
      </article>
      <article class="metric">
        <span>物料条目数</span>
        <strong>{{ totalItemCount }}</strong>
      </article>
      <article class="metric">
        <span>采购总金额</span>
        <strong>{{ totalAmount }}</strong>
      </article>
      <article class="metric">
        <span>待审批计划</span>
        <strong>{{ pendingCount }}</strong>
      </article>
    </section>

    <div class="table-card">
      <table>
        <thead>
          <tr>
            <th>采购单号</th>
            <th>设备</th>
            <th>采购标题</th>
            <th>材料摘要</th>
            <th>条目数</th>
            <th>状态</th>
            <th>审批结果</th>
            <th>创建时间</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="item in filteredRows"
            :key="item.id"
            :class="{ active: selectedPlan && selectedPlan.id === item.id }"
            @click="selectedPlan = item"
          >
            <td>{{ item.planNo || '-' }}</td>
            <td>{{ item.equipmentName || '-' }}</td>
            <td>{{ item.title || '-' }}</td>
            <td>{{ item.itemSummary || '-' }}</td>
            <td>{{ item.itemCount || 0 }}</td>
            <td>
              <span class="status-badge" :class="resolveStatusClass(item.planStatus)">
                {{ item.planStatus || '-' }}
              </span>
            </td>
            <td>{{ item.reviewResult || '-' }}</td>
            <td>{{ item.createTime || '-' }}</td>
          </tr>
          <tr v-if="!filteredRows.length">
            <td colspan="8" class="empty-cell">暂无采购计划数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <section class="detail-card">
      <header class="detail-header">
        <div>
          <h2>采购明细</h2>
          <p v-if="selectedPlan">
            {{ selectedPlan.planNo || '-' }} / {{ selectedPlan.title || '-' }}
          </p>
          <p v-else>选择上方采购计划后查看明细</p>
        </div>
        <div v-if="selectedPlan" class="detail-meta">
          <span>申请人：{{ selectedPlan.creatorName || '-' }}</span>
          <span>审批人：{{ selectedPlan.reviewUserName || '-' }}</span>
        </div>
      </header>

      <table>
        <thead>
          <tr>
            <th>物料名称</th>
            <th>数量</th>
            <th>单价</th>
            <th>小计</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="detail in selectedItems" :key="detail.id">
            <td>{{ detail.itemName || '-' }}</td>
            <td>{{ formatNumber(detail.quantity) }}</td>
            <td>¥{{ formatMoney(detail.price) }}</td>
            <td>¥{{ formatMoney(detail.total) }}</td>
          </tr>
          <tr v-if="!selectedItems.length">
            <td colspan="4" class="empty-cell">暂无采购明细</td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { materialApi } from '@/api'

const rows = ref([])
const keyword = ref('')
const selectedPlan = ref(null)

const filteredRows = computed(() => {
  if (!keyword.value) return rows.value
  const query = keyword.value.toLowerCase()
  return rows.value.filter((item) =>
    [
      item.planNo,
      item.equipmentName,
      item.title,
      item.planStatus,
      item.reviewResult,
      item.itemSummary,
      ...(item.items || []).map((detail) => detail.itemName)
    ]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query))
  )
})

const totalItemCount = computed(() =>
  filteredRows.value.reduce((sum, item) => sum + Number(item.itemCount || 0), 0)
)

const totalAmount = computed(() =>
  `¥${formatMoney(
    filteredRows.value.reduce(
      (sum, item) => sum + (item.items || []).reduce((itemSum, detail) => itemSum + Number(detail.total || 0), 0),
      0
    )
  )}`
)

const pendingCount = computed(() =>
  filteredRows.value.filter((item) =>
    ['待审批', '待审核', 'PENDING', 'SUBMITTED'].includes(String(item.planStatus || '').toUpperCase())
      || ['待审批', '待审核'].includes(item.planStatus)
  ).length
)

const selectedItems = computed(() => selectedPlan.value?.items || [])

function formatNumber(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatMoney(value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function resolveStatusClass(status) {
  const normalized = String(status || '').toUpperCase()
  if (['APPROVED', '已通过', '已审批'].includes(normalized) || ['已通过', '已审批'].includes(status)) return 'ok'
  if (['REJECTED', '已驳回'].includes(normalized) || status === '已驳回') return 'danger'
  return 'pending'
}

onMounted(async () => {
  rows.value = await materialApi.listPurchasePlans()
  selectedPlan.value = rows.value[0] || null
})
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 8px 0 0; color: #627385; }
.search-input { min-width: 320px; padding: 10px 12px; border: 1px solid #d7e0eb; border-radius: 10px; }
.metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; }
.metric { background: #fff; border: 1px solid #e7edf5; border-radius: 12px; padding: 14px; }
.metric span { display: block; color: #667789; font-size: 13px; }
.metric strong { display: block; margin-top: 8px; font-size: 24px; color: #1f4fa6; }
.table-card, .detail-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; overflow: hidden; }
.detail-card { overflow: visible; }
.detail-header { display: flex; justify-content: space-between; gap: 12px; align-items: center; padding: 16px; border-bottom: 1px solid #eef2f7; flex-wrap: wrap; }
.detail-header h2 { margin: 0; font-size: 18px; }
.detail-header p { margin: 6px 0 0; color: #627385; }
.detail-meta { display: flex; gap: 16px; color: #627385; font-size: 13px; flex-wrap: wrap; }
.status-badge { display: inline-flex; padding: 4px 10px; border-radius: 999px; font-size: 12px; }
.status-badge.ok { background: #e8f7ee; color: #21864a; }
.status-badge.pending { background: #fff5db; color: #a86d00; }
.status-badge.danger { background: #fdebec; color: #c74444; }
.active { background: #f4f8ff; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { background: #f8fafc; color: #4c6177; }
tbody tr { cursor: pointer; }
.detail-card tbody tr { cursor: default; }
.empty-cell { text-align: center; color: #748396; }
</style>
