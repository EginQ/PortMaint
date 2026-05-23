<template>
  <div class="page">
    <ModulePlaceholder
      title="设备台账"
      description="对应 equipment + equipment_type，管理设备全量主数据。"
      :fields="fields"
    />
  </div>
</template>

<script setup>
import ModulePlaceholder from '@/components/common/ModulePlaceholder.vue'

const fields = [
  { label: '数据库映射', value: '主表=equipment' },
  { label: '业务要点', value: '关联表=equipment_type' },
  { label: '统计/流程关注', value: '关键日期=service_date/last_maintain_date/next_maintain_date' }
]
</script>

<style scoped>
.page {
  display: grid;
  gap: 16px;
}
</style>
