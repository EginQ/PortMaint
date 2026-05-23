<template>
  <div class="page">
    <header class="page-header">
      <div>
        <h1>采购材料提交</h1>
        <p>审核人员可根据设备维修和保养需要，提交采购材料计划并进入后续审批流程。</p>
      </div>
      <button class="ghost-btn" type="button" @click="resetForm">重置表单</button>
    </header>

    <section class="form-card">
      <div class="form-grid">
        <label class="field">
          <span>关联设备</span>
          <select v-model="form.equipId" class="input">
            <option value="">请选择设备</option>
            <option v-for="item in equipmentOptions" :key="item.id" :value="item.id">
              {{ item.name }}
            </option>
          </select>
        </label>

        <label class="field span-2">
          <span>采购标题</span>
          <input
            v-model.trim="form.title"
            class="input"
            type="text"
            placeholder="例如：岸桥减速箱维修材料采购"
          />
        </label>
      </div>

      <div class="section-title">
        <h2>采购明细</h2>
        <button class="ghost-btn" type="button" @click="addItem">新增材料</button>
      </div>

      <div class="items">
        <article v-for="(item, index) in form.items" :key="item.key" class="item-card">
          <div class="item-head">
            <strong>材料 {{ index + 1 }}</strong>
            <button
              class="text-btn"
              type="button"
              :disabled="form.items.length === 1"
              @click="removeItem(index)"
            >
              删除
            </button>
          </div>

          <div class="form-grid">
            <label class="field">
              <span>物资</span>
              <select v-model="item.materialId" class="input" @change="syncMaterial(index)">
                <option value="">请选择物资</option>
                <option v-for="material in materialOptions" :key="material.id" :value="material.id">
                  {{ material.name }} / {{ material.specification || '无规格' }}
                </option>
              </select>
            </label>

            <label class="field">
              <span>数量</span>
              <input v-model.number="item.quantity" class="input" type="number" min="0.01" step="0.01" />
            </label>

            <label class="field">
              <span>单价</span>
              <input v-model.number="item.price" class="input" type="number" min="0" step="0.01" />
            </label>

            <label class="field">
              <span>材料名称</span>
              <input v-model.trim="item.itemName" class="input" type="text" placeholder="可自动带出或手工填写" />
            </label>
          </div>
        </article>
      </div>

      <section class="summary">
        <div class="metric">
          <span>材料条目数</span>
          <strong>{{ form.items.length }}</strong>
        </div>
        <div class="metric">
          <span>预计采购总额</span>
          <strong>¥{{ totalAmount }}</strong>
        </div>
      </section>

      <div class="action-row">
        <button class="ghost-btn" type="button" @click="resetForm">清空</button>
        <button class="primary-btn" type="button" :disabled="submitting" @click="submitForm">
          {{ submitting ? '提交中...' : '提交采购计划' }}
        </button>
      </div>
    </section>

    <section class="history-card">
      <div class="section-title">
        <h2>已提交采购计划</h2>
        <button class="ghost-btn" type="button" @click="loadPurchasePlans">刷新</button>
      </div>

      <table>
        <thead>
          <tr>
            <th>采购单号</th>
            <th>设备</th>
            <th>标题</th>
            <th>条目数</th>
            <th>状态</th>
            <th>审批结果</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in purchasePlans" :key="item.id">
            <td>{{ item.planNo || '-' }}</td>
            <td>{{ item.equipmentName || '-' }}</td>
            <td>{{ item.title || '-' }}</td>
            <td>{{ item.itemCount || 0 }}</td>
            <td>{{ item.planStatus || '-' }}</td>
            <td>{{ item.reviewResult || '-' }}</td>
          </tr>
          <tr v-if="!purchasePlans.length">
            <td colspan="6" class="empty-cell">暂无采购计划</td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { equipmentApi, materialApi } from '@/api'

const equipmentOptions = ref([])
const materialOptions = ref([])
const purchasePlans = ref([])
const submitting = ref(false)

const createEmptyItem = () => ({
  key: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
  materialId: '',
  itemName: '',
  quantity: 1,
  price: 0
})

const form = ref({
  equipId: '',
  title: '',
  items: [createEmptyItem()]
})

const totalAmount = computed(() =>
  form.value.items
    .reduce((sum, item) => sum + Number(item.quantity || 0) * Number(item.price || 0), 0)
    .toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
)

function resetForm() {
  form.value = {
    equipId: '',
    title: '',
    items: [createEmptyItem()]
  }
}

function addItem() {
  form.value.items.push(createEmptyItem())
}

function removeItem(index) {
  form.value.items.splice(index, 1)
}

function syncMaterial(index) {
  const current = form.value.items[index]
  const matched = materialOptions.value.find((item) => item.id === Number(current.materialId))
  if (!matched) return
  current.itemName = matched.name || current.itemName
  current.price = Number(matched.price || 0)
}

async function loadBaseData() {
  const [equipment, materials] = await Promise.all([
    equipmentApi.list(),
    materialApi.listMaterials()
  ])
  equipmentOptions.value = Array.isArray(equipment) ? equipment : []
  materialOptions.value = Array.isArray(materials) ? materials : []
}

async function loadPurchasePlans() {
  const data = await materialApi.listPurchasePlans()
  purchasePlans.value = Array.isArray(data) ? data : []
}

async function submitForm() {
  if (!form.value.equipId) {
    window.alert('请选择关联设备')
    return
  }
  if (!form.value.title) {
    window.alert('请输入采购标题')
    return
  }

  const items = form.value.items.map((item) => ({
    materialId: item.materialId ? Number(item.materialId) : null,
    itemName: item.itemName,
    quantity: Number(item.quantity || 0),
    price: Number(item.price || 0)
  }))

  if (items.some((item) => !item.itemName || item.quantity <= 0)) {
    window.alert('请完整填写采购明细，数量必须大于 0')
    return
  }

  submitting.value = true
  try {
    await materialApi.createPurchasePlan({
      equipId: Number(form.value.equipId),
      title: form.value.title,
      items
    })
    await loadPurchasePlans()
    resetForm()
    window.alert('采购计划已提交')
  } catch (error) {
    window.alert(error.message || '采购计划提交失败')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    await Promise.all([loadBaseData(), loadPurchasePlans()])
  } catch (error) {
    window.alert(error.message || '页面初始化失败')
  }
})
</script>

<style scoped>
.page { display: grid; gap: 16px; }
.page-header { display: flex; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 8px 0 0; color: #627385; }
.form-card, .history-card { background: #fff; border: 1px solid #e7edf5; border-radius: 14px; padding: 18px; }
.form-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.field { display: grid; gap: 8px; }
.field span { color: #637384; font-size: 13px; }
.span-2 { grid-column: span 2; }
.input { width: 100%; padding: 10px 12px; border: 1px solid #d7e0eb; border-radius: 10px; font: inherit; }
.section-title { display: flex; align-items: center; justify-content: space-between; margin: 20px 0 12px; }
.section-title h2 { margin: 0; font-size: 18px; }
.items { display: grid; gap: 12px; }
.item-card { border: 1px solid #e7edf5; border-radius: 12px; padding: 14px; background: #f9fbfd; }
.item-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.summary { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; margin-top: 18px; }
.metric { background: #f7fafc; border: 1px solid #e7edf5; border-radius: 12px; padding: 14px; }
.metric span { display: block; color: #667789; font-size: 13px; }
.metric strong { display: block; margin-top: 8px; font-size: 22px; color: #1f4fa6; }
.action-row { display: flex; justify-content: flex-end; gap: 10px; margin-top: 18px; }
.ghost-btn, .primary-btn, .text-btn { border-radius: 10px; font: inherit; cursor: pointer; }
.ghost-btn { padding: 10px 14px; border: 1px solid #d7e0eb; background: #fff; color: #284866; }
.primary-btn { padding: 10px 14px; border: 1px solid transparent; background: #1f67c1; color: #fff; }
.text-btn { padding: 0; border: none; background: transparent; color: #c74444; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 14px 16px; border-bottom: 1px solid #eef2f7; text-align: left; font-size: 14px; }
th { background: #f8fafc; color: #4c6177; }
.empty-cell { text-align: center; color: #748396; }
@media (max-width: 960px) {
  .form-grid { grid-template-columns: 1fr; }
  .span-2 { grid-column: span 1; }
}
</style>
