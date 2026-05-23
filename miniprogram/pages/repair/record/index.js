const { repairApi } = require('../../../utils/api')

const sourceOptions = ['缺陷任务', '定期保养']
const resultOptions = ['已完成', '需跟进']

function createEmptyMaterialConsume() {
  return {
    materialIndex: 0,
    quantity: ''
  }
}

Page({
  data: {
    sourceOptions,
    resultOptions,
    sourceIndex: 0,
    taskOptions: [{ id: 0, label: '请选择任务' }],
    taskIndex: 0,
    defectTasks: [],
    planTasks: [],
    selectedTask: null,
    desc: '',
    resultIndex: 0,
    materialOptions: [{ id: 0, name: '请选择材料' }],
    materialConsumes: [createEmptyMaterialConsume()],
    loading: false,
    submitting: false
  },

  onShow() {
    this.loadTaskData()
    this.loadMaterials()
  },

  loadTaskData() {
    this.setData({ loading: true })

    repairApi.getDashboard()
      .then(dashboard => {
        const defectTasks = Array.isArray(dashboard.defectTasks) ? dashboard.defectTasks : []
        const planTasks = Array.isArray(dashboard.planTasks) ? dashboard.planTasks : []

        this.setData({
          defectTasks,
          planTasks
        })

        this.refreshTaskOptions(0)
      })
      .catch(err => {
        wx.showToast({
          title: err.message || '数据加载失败',
          icon: 'none'
        })
      })
      .finally(() => {
        this.setData({ loading: false })
      })
  },

  loadMaterials() {
    repairApi.listMaterials()
      .then(materials => {
        const list = Array.isArray(materials) ? materials : []
        const materialOptions = list.length
          ? [{ id: 0, name: '请选择材料' }].concat(
              list.map(item => ({
                id: item.id,
                name: `${item.name || '未命名'} / ${item.specification || '无规格'} / 库存${item.stock || 0}`
              }))
            )
          : [{ id: 0, name: '暂无可选材料' }]

        this.setData({ materialOptions })
      })
      .catch(err => {
        wx.showToast({
          title: err.message || '材料加载失败',
          icon: 'none'
        })
      })
  },

  refreshTaskOptions(sourceIndex) {
    const sourceKey = sourceIndex === 0 ? 'defectTasks' : 'planTasks'
    const taskList = this.data[sourceKey] || []

    const taskOptions = taskList.length
      ? taskList.map(item => ({
          id: item.id,
          label: sourceIndex === 0
            ? `${item.equipmentName || '未关联设备'} / ${item.defectDesc || '缺陷任务'}`
            : `${item.planNo || ''} / ${item.equipmentName || '未关联设备'} / ${item.planType || '保养'}`
        }))
      : [{ id: 0, label: sourceIndex === 0 ? '暂无缺陷任务' : '暂无保养任务' }]

    this.setData({
      sourceIndex,
      taskOptions,
      taskIndex: 0,
      selectedTask: taskList[0] || null
    })
  },

  handleSourceChange(e) {
    this.refreshTaskOptions(Number(e.detail.value))
  },

  handleTaskChange(e) {
    const taskIndex = Number(e.detail.value)
    const sourceKey = this.data.sourceIndex === 0 ? 'defectTasks' : 'planTasks'
    const taskList = this.data[sourceKey] || []

    this.setData({
      taskIndex,
      selectedTask: taskList[taskIndex] || null
    })
  },

  handleResultChange(e) {
    this.setData({ resultIndex: Number(e.detail.value) })
  },

  handleDescInput(e) {
    this.setData({ desc: e.detail.value })
  },

  addMaterialConsume() {
    this.setData({
      materialConsumes: this.data.materialConsumes.concat(createEmptyMaterialConsume())
    })
  },

  removeMaterialConsume(e) {
    const index = Number(e.currentTarget.dataset.index)
    const next = this.data.materialConsumes.slice()
    next.splice(index, 1)

    this.setData({
      materialConsumes: next.length ? next : [createEmptyMaterialConsume()]
    })
  },

  handleMaterialChange(e) {
    const index = Number(e.currentTarget.dataset.index)
    const materialIndex = Number(e.detail.value)
    const materialConsumes = this.data.materialConsumes.slice()
    materialConsumes[index] = {
      ...materialConsumes[index],
      materialIndex
    }
    this.setData({ materialConsumes })
  },

  handleQuantityInput(e) {
    const index = Number(e.currentTarget.dataset.index)
    const quantity = e.detail.value
    const materialConsumes = this.data.materialConsumes.slice()
    materialConsumes[index] = {
      ...materialConsumes[index],
      quantity
    }
    this.setData({ materialConsumes })
  },

  submitRecord() {
    if (this.data.submitting) {
      return
    }

    if (!this.data.selectedTask || !this.data.selectedTask.id) {
      wx.showToast({ title: '请选择任务', icon: 'none' })
      return
    }

    if (!this.data.desc.trim()) {
      wx.showToast({ title: '请输入处理内容', icon: 'none' })
      return
    }

    const materials = this.data.materialConsumes
      .map(item => {
        const selected = this.data.materialOptions[item.materialIndex]
        return {
          materialId: selected && selected.id ? selected.id : null,
          quantity: Number(item.quantity || 0)
        }
      })
      .filter(item => item.materialId)

    if (!materials.length) {
      wx.showToast({ title: '请至少选择一种消耗材料', icon: 'none' })
      return
    }

    if (materials.some(item => !item.quantity || item.quantity <= 0)) {
      wx.showToast({ title: '材料数量必须大于0', icon: 'none' })
      return
    }

    const isDefectTask = this.data.sourceIndex === 0
    const task = this.data.selectedTask

    this.setData({ submitting: true })

    repairApi.submitRecord({
      planId: isDefectTask ? undefined : task.id,
      defectId: isDefectTask ? task.id : undefined,
      equipId: task.equipId,
      recordType: isDefectTask ? '维修' : '保养',
      maintenanceDesc: this.data.desc.trim(),
      result: this.data.resultOptions[this.data.resultIndex],
      materials
    }).then(() => {
      wx.showToast({ title: '记录已提交', icon: 'success' })
      setTimeout(() => wx.navigateBack(), 500)
    }).catch(err => {
      wx.showToast({ title: err.message || '提交失败', icon: 'none' })
    }).finally(() => {
      this.setData({ submitting: false })
    })
  }
})
