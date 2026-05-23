<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>设备详情</h1>
        <p>查看设备基础信息、保养周期和相关业务记录。</p>
      </div>
      <div class="toolbar">
        <input
          v-model.trim="keyword"
          class="search-input"
          type="text"
          placeholder="搜索设备名称或编号"
        />
        <button class="ghost-btn" type="button" @click="loadEquipmentList">刷新</button>
      </div>
    </header>

    <div class="layout">
      <section class="panel list-panel">
        <div class="panel-title">设备列表</div>
        <div v-if="loadingList" class="state-text">设备加载中...</div>
        <div v-else-if="filteredEquipment.length" class="device-list">
          <button
            v-for="item in filteredEquipment"
            :key="item.id"
            type="button"
            class="device-item"
            :class="{ active: selectedId === item.id }"
            @click="handleSelect(item)"
          >
            <strong>{{ item.name }}</strong>
            <span>{{ item.code }} / {{ item.typeName || '-' }}</span>
            <span>{{ item.location || '未设置位置' }}</span>
          </button>
        </div>
        <div v-else class="state-text">暂无匹配设备</div>
      </section>

      <section class="detail-panel">
        <div v-if="loadingDetail" class="panel detail-card state-card">详情加载中...</div>

        <template v-else-if="detail">
          <section class="panel detail-card">
            <div class="detail-header">
              <div>
                <h2>{{ detail.name }}</h2>
                <p>{{ detail.code }} / {{ detail.typeName || '未分类' }}</p>
              </div>
              <span class="status-pill">{{ detail.status || '未知状态' }}</span>
            </div>

            <div class="detail-grid">
              <div class="detail-item">
                <label>设备型号</label>
                <span>{{ detail.model || '-' }}</span>
              </div>
              <div class="detail-item">
                <label>制造厂商</label>
                <span>{{ detail.manufacturer || '-' }}</span>
              </div>
              <div class="detail-item">
                <label>所在位置</label>
                <span>{{ detail.location || '-' }}</span>
              </div>
              <div class="detail-item">
                <label>投用日期</label>
                <span>{{ detail.serviceDate || '-' }}</span>
              </div>
              <div class="detail-item">
                <label>上次保养</label>
                <span>{{ detail.lastMaintainDate || '-' }}</span>
              </div>
              <div class="detail-item">
                <label>下次保养</label>
                <span>{{ detail.nextMaintainDate || '-' }}</span>
              </div>
              <div class="detail-item">
                <label>保养周期</label>
                <span>{{ detail.maintainCycleWeeks ? `每${detail.maintainCycleWeeks}周` : '-' }}</span>
              </div>
            </div>
          </section>

          <section class="panel timeline-card">
            <div class="panel-row">
              <div class="panel-title">关联记录</div>
              <button class="ghost-btn" type="button" @click="loadTimeline">刷新记录</button>
            </div>

            <div v-if="loadingTimeline" class="state-text">记录加载中...</div>

            <template v-else>
              <div class="timeline-group">
                <div class="group-title">保养计划</div>
                <div v-if="timeline.planTasks.length" class="record-list">
                  <article v-for="item in timeline.planTasks" :key="`plan-${item.id}`" class="record-card">
                    <strong>{{ item.title }}</strong>
                    <p>{{ item.planNo }} / {{ item.planType || '-' }} / {{ item.planStatus || '-' }}</p>
                    <p>{{ item.startTime || '-' }} 至 {{ item.endTime || '-' }}</p>
                  </article>
                </div>
                <div v-else class="state-text compact">暂无保养计划</div>
              </div>

              <div class="timeline-group">
                <div class="group-title">维修记录</div>
                <div v-if="timeline.recentRecords.length" class="record-list">
                  <article v-for="item in timeline.recentRecords" :key="`record-${item.id}`" class="record-card">
                    <strong>{{ item.recordType || '-' }}</strong>
                    <p>{{ item.maintenanceTime || '-' }}</p>
                    <p>{{ item.maintenanceDesc || '-' }}</p>
                    <p>处理结果：{{ item.result || '-' }}</p>
                  </article>
                </div>
                <div v-else class="state-text compact">暂无维修记录</div>
              </div>

              <div class="timeline-group">
                <div class="group-title">缺陷记录</div>
                <div v-if="timeline.defectTasks.length" class="record-list">
                  <article v-for="item in timeline.defectTasks" :key="`defect-${item.id}`" class="record-card">
                    <strong>{{ item.severity || '-' }}</strong>
                    <p>{{ item.defectDesc || '-' }}</p>
                    <p>状态：{{ item.status || '-' }}</p>
                  </article>
                </div>
                <div v-else class="state-text compact">暂无缺陷记录</div>
              </div>
            </template>
          </section>
        </template>

        <div v-else class="panel detail-card state-card">请选择左侧设备查看详情</div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { equipmentApi } from '@/api'

const route = useRoute()
const router = useRouter()

const equipmentList = ref([])
const loadingList = ref(false)
const loadingDetail = ref(false)
const loadingTimeline = ref(false)
const selectedId = ref(null)
const detail = ref(null)
const keyword = ref('')
const timeline = ref({
  planTasks: [],
  recentRecords: [],
  defectTasks: []
})

const filteredEquipment = computed(() => {
  if (!keyword.value) {
    return equipmentList.value
  }
  const query = keyword.value.toLowerCase()
  return equipmentList.value.filter((item) =>
    [item.name, item.code, item.typeName, item.location]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query))
  )
})

function normalizeArray(payload) {
  if (Array.isArray(payload)) {
    return payload
  }
  if (Array.isArray(payload?.items)) {
    return payload.items
  }
  if (Array.isArray(payload?.content)) {
    return payload.content
  }
  if (Array.isArray(payload?.records)) {
    return payload.records
  }
  return []
}

async function loadEquipmentList() {
  loadingList.value = true
  try {
    const data = await equipmentApi.list()
    equipmentList.value = normalizeArray(data)
    if (!selectedId.value && equipmentList.value.length) {
      await handleSelect(equipmentList.value[0])
      return
    }
    if (selectedId.value && !equipmentList.value.some((item) => item.id === selectedId.value)) {
      selectedId.value = null
      detail.value = null
      timeline.value = { planTasks: [], recentRecords: [], defectTasks: [] }
    }
  } catch (error) {
    window.alert(error.message || '设备列表加载失败')
  } finally {
    loadingList.value = false
  }
}

async function loadDetail(id) {
  if (!id) {
    return
  }
  loadingDetail.value = true
  try {
    detail.value = await equipmentApi.detail(id)
  } catch (error) {
    window.alert(error.message || '设备详情加载失败')
  } finally {
    loadingDetail.value = false
  }
}

async function loadTimeline() {
  if (!selectedId.value) {
    return
  }
  loadingTimeline.value = true
  try {
    const data = await equipmentApi.maintenanceTimeline(selectedId.value)
    timeline.value = {
      planTasks: normalizeArray(data?.planTasks || data?.plans || []),
      recentRecords: normalizeArray(data?.recentRecords || data?.records || []),
      defectTasks: normalizeArray(data?.defectTasks || data?.defects || [])
    }
  } catch (error) {
    timeline.value = {
      planTasks: [],
      recentRecords: [],
      defectTasks: []
    }
  } finally {
    loadingTimeline.value = false
  }
}

async function handleSelect(item) {
  selectedId.value = item.id
  router.replace({
    path: '/equipment/detail',
    query: { id: String(item.id) }
  })
  await Promise.all([loadDetail(item.id), loadTimeline()])
}

watch(
  () => route.query.id,
  async (id) => {
    const nextId = Number(id)
    if (!nextId || Number.isNaN(nextId) || nextId === selectedId.value) {
      return
    }
    selectedId.value = nextId
    await Promise.all([loadDetail(nextId), loadTimeline()])
  }
)

onMounted(async () => {
  const routeId = Number(route.query.id)
  if (!Number.isNaN(routeId) && routeId > 0) {
    selectedId.value = routeId
  }
  await loadEquipmentList()
  if (selectedId.value && !detail.value) {
    await Promise.all([loadDetail(selectedId.value), loadTimeline()])
  }
})
</script>

<style scoped>
.page {
  display: grid;
  gap: 16px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  flex-wrap: wrap;
}

.page-header h1 {
  margin: 0;
  font-size: 24px;
  color: #1d2b3a;
}

.page-header p {
  margin: 8px 0 0;
  color: #617181;
}

.toolbar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.search-input {
  min-width: 240px;
  padding: 10px 12px;
  border: 1px solid #d7e0eb;
  border-radius: 10px;
  background: #fff;
}

.ghost-btn {
  border: 1px solid #d7e0eb;
  background: #fff;
  color: #284866;
  border-radius: 10px;
  padding: 10px 14px;
  cursor: pointer;
}

.layout {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 16px;
}

.panel {
  background: #fff;
  border: 1px solid #e7edf5;
  border-radius: 14px;
  padding: 16px;
}

.list-panel {
  min-height: 640px;
}

.detail-panel {
  display: grid;
  gap: 16px;
}

.panel-title {
  font-size: 16px;
  font-weight: 700;
  color: #213246;
  margin-bottom: 14px;
}

.device-list {
  display: grid;
  gap: 10px;
}

.device-item {
  text-align: left;
  border: 1px solid #e4ebf4;
  background: #f8fbff;
  border-radius: 12px;
  padding: 14px;
  cursor: pointer;
  display: grid;
  gap: 6px;
}

.device-item strong {
  color: #213246;
}

.device-item span {
  font-size: 13px;
  color: #66788d;
}

.device-item.active {
  border-color: #2f74c0;
  background: #edf5ff;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  margin-bottom: 16px;
}

.detail-header h2 {
  margin: 0;
  color: #1c3048;
}

.detail-header p {
  margin: 6px 0 0;
  color: #647588;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  padding: 8px 12px;
  border-radius: 999px;
  background: #edf5ff;
  color: #23528b;
  font-size: 13px;
  font-weight: 600;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 14px;
}

.detail-item {
  display: grid;
  gap: 6px;
  padding: 14px;
  border-radius: 12px;
  background: #f8fafc;
}

.detail-item label {
  color: #738397;
  font-size: 13px;
}

.detail-item span {
  color: #1d2b3a;
  font-weight: 600;
}

.panel-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-bottom: 8px;
}

.timeline-group + .timeline-group {
  margin-top: 18px;
}

.group-title {
  font-size: 14px;
  font-weight: 700;
  color: #31455b;
  margin-bottom: 10px;
}

.record-list {
  display: grid;
  gap: 10px;
}

.record-card {
  padding: 14px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #ebf0f6;
}

.record-card strong {
  color: #213246;
}

.record-card p {
  margin: 6px 0 0;
  color: #66788d;
  font-size: 13px;
}

.state-card,
.state-text {
  color: #6d7c8c;
}

.compact {
  font-size: 13px;
}

@media (max-width: 1024px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .list-panel {
    min-height: auto;
  }
}
</style>
