<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>维保计划管理</h1>
        <p>查看设备定期维保计划、计划状态和审核结果。</p>
      </div>
      <input v-model.trim="keyword" class="search-input" type="text" placeholder="搜索编号、设备、标题" />
    </header>

    <div class="table-card">
      <table>
        <thead>
          <tr>
            <th>计划编号</th>
            <th>设备</th>
            <th>类型</th>
            <th>周期</th>
            <th>计划时间</th>
            <th>状态</th>
            <th>审核结果</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in filteredRows" :key="item.id">
            <td>{{ item.planNo }}</td>
            <td>{{ item.equipmentName || '-' }}</td>
            <td>{{ item.planType || '-' }}</td>
            <td>{{ item.maintainCycleWeeks ? `每${item.maintainCycleWeeks}周` : '-' }}</td>
            <td>{{ item.startTime || '-' }} 至 {{ item.endTime || '-' }}</td>
            <td>{{ item.planStatus || '-' }}</td>
            <td>{{ item.reviewResult || '-' }}</td>
          </tr>
          <tr v-if="!filteredRows.length">
            <td colspan="7" class="empty-cell">暂无计划数据</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { maintenanceApi } from '@/api'

const rows = ref([])
const keyword = ref('')

const filteredRows = computed(() => {
  if (!keyword.value) return rows.value
  const query = keyword.value.toLowerCase()
  return rows.value.filter((item) =>
    [item.planNo, item.equipmentName, item.title, item.planType, item.planStatus]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query))
  )
})

onMounted(async () => {
  rows.value = await maintenanceApi.listPlans()
})
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 8px 0 0; color: #627385; }
.search-input { min-width: 260px; padding: 10px 12px; border: 1px solid #d7e0eb; border-radius: 10px; }
.table-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; overflow: hidden; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { background: #f8fafc; color: #4c6177; }
.empty-cell { text-align: center; color: #748396; }
</style>
