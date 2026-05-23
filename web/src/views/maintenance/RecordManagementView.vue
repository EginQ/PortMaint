<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>维保记录管理</h1>
        <p>查看维修和保养执行记录，追踪来源计划或缺陷任务。</p>
      </div>
      <input v-model.trim="keyword" class="search-input" type="text" placeholder="搜索设备、类型、结果" />
    </header>

    <div class="table-card">
      <table>
        <thead>
          <tr>
            <th>时间</th>
            <th>设备</th>
            <th>来源</th>
            <th>记录类型</th>
            <th>处理结果</th>
            <th>处理内容</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in filteredRows" :key="item.id">
            <td>{{ item.maintenanceTime || '-' }}</td>
            <td>{{ item.equipmentName || '-' }}</td>
            <td>{{ item.planId ? `计划 #${item.planId}` : item.defectId ? `缺陷 #${item.defectId}` : '-' }}</td>
            <td>{{ item.recordType || '-' }}</td>
            <td>{{ item.result || '-' }}</td>
            <td class="desc">{{ item.maintenanceDesc || '-' }}</td>
          </tr>
          <tr v-if="!filteredRows.length">
            <td colspan="6" class="empty-cell">暂无维保记录</td>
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
    [item.equipmentName, item.recordType, item.result, item.maintenanceDesc]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query))
  )
})

onMounted(async () => {
  rows.value = await maintenanceApi.listRecords()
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
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; vertical-align: top; }
th { background: #f8fafc; color: #4c6177; }
.desc { max-width: 420px; white-space: pre-wrap; }
.empty-cell { text-align: center; color: #748396; }
</style>
