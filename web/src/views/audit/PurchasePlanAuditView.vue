<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>采购审批中心</h1>
        <p>审核采购材料计划，确认物资采购申请是否通过并留存审批意见。</p>
      </div>
      <div class="toolbar">
        <select v-model="statusFilter" class="select-input">
          <option value="">全部状态</option>
          <option value="待审批">待审批</option>
          <option value="已通过">已通过</option>
          <option value="已驳回">已驳回</option>
        </select>
        <button class="ghost-btn" type="button" @click="loadPlans">刷新</button>
      </div>
    </header>

    <div class="audit-layout">
      <section class="panel list-panel">
        <div class="panel-title">采购计划列表</div>
        <div v-if="loading" class="state-text">数据加载中...</div>
        <div v-else-if="plans.length" class="audit-list">
          <button
            v-for="item in plans"
            :key="item.id"
            type="button"
            class="audit-item"
            :class="{ active: selectedItem?.id === item.id }"
            @click="selectPlan(item)"
          >
            <div class="item-head">
              <strong>{{ item.planNo }}</strong>
              <span class="tag blue">{{ item.planStatus || '-' }}</span>
            </div>
            <p>{{ item.title || '-' }}</p>
            <span>{{ item.equipmentName || '未关联设备' }} / {{ item.itemSummary || '暂无材料' }}</span>
          </button>
        </div>
        <div v-else class="state-text">暂无采购审批数据</div>
      </section>

      <section class="panel detail-panel">
        <template v-if="selectedItem">
          <div class="panel-title">采购计划详情</div>
          <div class="detail-grid">
            <div class="field">
              <label>采购单号</label>
              <span>{{ selectedItem.planNo || '-' }}</span>
            </div>
            <div class="field">
              <label>关联设备</label>
              <span>{{ selectedItem.equipmentName || '-' }}</span>
            </div>
            <div class="field">
              <label>申请人</label>
              <span>{{ selectedItem.creatorName || '-' }}</span>
            </div>
            <div class="field">
              <label>审批状态</label>
              <span>{{ selectedItem.planStatus || '-' }}</span>
            </div>
          </div>

          <div class="block">
            <label class="block-label">采购标题</label>
            <div class="block-content">{{ selectedItem.title || '-' }}</div>
          </div>

          <div class="block">
            <label class="block-label">采购明细</label>
            <div class="table-card">
              <table>
                <thead>
                  <tr>
                    <th>物料名称</th>
                    <th>数量</th>
                    <th>单价</th>
                    <th>金额</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="detail in selectedItem.items || []" :key="detail.id">
                    <td>{{ detail.itemName || '-' }}</td>
                    <td>{{ formatNumber(detail.quantity) }}</td>
                    <td>¥{{ formatMoney(detail.price) }}</td>
                    <td>¥{{ formatMoney(detail.total) }}</td>
                  </tr>
                  <tr v-if="!(selectedItem.items || []).length">
                    <td colspan="4" class="empty-cell">暂无采购明细</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div class="block">
            <label class="block-label">审批意见</label>
            <textarea v-model.trim="reviewComment" class="textarea" placeholder="请输入审批意见" />
          </div>

          <div class="action-row">
            <button class="danger-btn" type="button" :disabled="submitting" @click="submitReview('reject')">
              驳回
            </button>
            <button class="primary-btn" type="button" :disabled="submitting" @click="submitReview('approve')">
              审批通过
            </button>
          </div>
        </template>

        <div v-else class="state-text">请选择左侧采购计划</div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { auditApi } from '@/api'

const plans = ref([])
const selectedItem = ref(null)
const reviewComment = ref('')
const statusFilter = ref('待审批')
const loading = ref(false)
const submitting = ref(false)

function normalizeArray(payload) {
  if (Array.isArray(payload)) return payload
  if (Array.isArray(payload?.items)) return payload.items
  if (Array.isArray(payload?.content)) return payload.content
  if (Array.isArray(payload?.records)) return payload.records
  return []
}

function selectPlan(item) {
  selectedItem.value = item
  reviewComment.value = ''
}

function formatNumber(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatMoney(value) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadPlans() {
  loading.value = true
  try {
    const query = statusFilter.value ? `?planStatus=${encodeURIComponent(statusFilter.value)}` : ''
    const data = await auditApi.listPurchasePlanAudits(query)
    plans.value = normalizeArray(data)
    selectedItem.value = plans.value[0] || null
    reviewComment.value = ''
  } catch (error) {
    plans.value = []
    selectedItem.value = null
    window.alert(error.message || '采购审批列表加载失败')
  } finally {
    loading.value = false
  }
}

async function submitReview(action) {
  if (!selectedItem.value) return

  submitting.value = true
  const approved = action === 'approve'
  const comment = reviewComment.value || ''

  try {
    await auditApi.reviewPurchasePlan(selectedItem.value.id, {
      reviewResult: approved ? '通过' : '驳回',
      reviewComment: comment,
      reviewRemark: comment,
      planStatus: approved ? '已通过' : '已驳回'
    })
    await loadPlans()
  } catch (error) {
    window.alert(error.message || '采购审批提交失败')
  } finally {
    submitting.value = false
  }
}

watch(statusFilter, loadPlans)
onMounted(loadPlans)
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 8px 0 0; color: #637384; }
.toolbar { display: flex; gap: 10px; flex-wrap: wrap; }
.select-input, .ghost-btn, .primary-btn, .danger-btn, .textarea { border-radius: 10px; font: inherit; }
.select-input { padding: 10px 12px; border: 1px solid #d7e0eb; background: #fff; }
.ghost-btn, .primary-btn, .danger-btn { border: 1px solid transparent; padding: 10px 14px; cursor: pointer; }
.ghost-btn { border-color: #d7e0eb; background: #fff; color: #284866; }
.primary-btn { background: #1f67c1; color: #fff; }
.danger-btn { background: #fff1f1; color: #b42318; border-color: #f3c9c9; }
.audit-layout { display: grid; grid-template-columns: 360px minmax(0, 1fr); gap: 16px; }
.panel { background: #fff; border: 1px solid #e6edf5; border-radius: 14px; padding: 16px; }
.panel-title { margin-bottom: 14px; font-size: 16px; font-weight: 700; }
.audit-list { display: grid; gap: 10px; }
.audit-item { border: 1px solid #e4ebf4; background: #f9fbfe; border-radius: 12px; padding: 14px; text-align: left; cursor: pointer; }
.audit-item.active { border-color: #2f74c0; background: #edf5ff; }
.item-head { display: flex; justify-content: space-between; gap: 10px; align-items: center; }
.item-head strong { color: #1f2d3d; }
.tag { padding: 4px 10px; border-radius: 999px; font-size: 12px; }
.tag.blue { background: #edf5ff; color: #245796; }
.audit-item p, .audit-item span { margin: 8px 0 0; color: #66788d; font-size: 13px; }
.detail-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; }
.field { display: grid; gap: 6px; padding: 14px; border-radius: 12px; background: #f8fafc; }
.field label, .block-label { color: #748396; font-size: 13px; }
.field span { font-weight: 600; }
.block { margin-top: 16px; }
.block-content { margin-top: 8px; padding: 14px; border-radius: 12px; background: #f8fafc; color: #33475b; min-height: 64px; white-space: pre-wrap; }
.table-card { margin-top: 8px; border: 1px solid #eef2f7; border-radius: 12px; overflow: hidden; }
.textarea { width: 100%; min-height: 120px; margin-top: 8px; padding: 12px; border: 1px solid #d7e0eb; resize: vertical; }
.action-row { margin-top: 16px; display: flex; justify-content: flex-end; gap: 10px; flex-wrap: wrap; }
.state-text { color: #6b7a8b; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { background: #f8fafc; color: #4c6177; }
.empty-cell { text-align: center; color: #748396; }
@media (max-width: 1024px) {
  .audit-layout { grid-template-columns: 1fr; }
}
</style>
