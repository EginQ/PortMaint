const { patrolApi } = require('../../../utils/api')

const resultOptions = ['正常', '异常']

Page({
  data: {
    equipmentOptions: [{ id: 0, label: '请选择设备' }],
    resultOptions,
    equipmentIndex: 0,
    resultIndex: 0,
    remark: '',
    selectedEquipment: null,
    submitting: false
  },

  onShow() {
    patrolApi.getEquipmentList()
      .then(equipmentList => {
        const list = Array.isArray(equipmentList) ? equipmentList : []
        const equipmentOptions = list.length
          ? list.map(item => ({
            id: item.id,
            label: `${item.name} / ${item.location || '未设置位置'}`,
            raw: item
          }))
          : [{ id: 0, label: '暂无设备' }]

        this.setData({
          equipmentOptions,
          equipmentIndex: 0,
          selectedEquipment: list[0] || null
        })
      })
      .catch(err => {
        wx.showToast({
          title: err.message || '设备加载失败',
          icon: 'none'
        })
      })
  },

  handleEquipmentChange(e) {
    const equipmentIndex = Number(e.detail.value)
    const selectedOption = this.data.equipmentOptions[equipmentIndex]

    this.setData({
      equipmentIndex,
      selectedEquipment: selectedOption ? selectedOption.raw || null : null
    })
  },

  handleResultChange(e) {
    const nextIndex = e.currentTarget && e.currentTarget.dataset
      ? Number(e.currentTarget.dataset.index)
      : Number(e.detail.value)
    this.setData({ resultIndex: nextIndex })
  },

  handleRemarkInput(e) {
    this.setData({ remark: e.detail.value })
  },

  submitInspection() {
    if (this.data.submitting) {
      return
    }

    const equipment = this.data.equipmentOptions[this.data.equipmentIndex]
    if (!equipment || !equipment.id) {
      wx.showToast({ title: '请选择设备', icon: 'none' })
      return
    }

    this.setData({ submitting: true })

    patrolApi.submitInspection({
      equipId: equipment.id,
      result: this.data.resultOptions[this.data.resultIndex],
      remark: this.data.remark.trim()
    }).then(() => {
      wx.showToast({ title: '巡检记录已提交', icon: 'success' })
      setTimeout(() => wx.navigateBack(), 500)
    }).catch(err => {
      wx.showToast({ title: err.message || '提交失败', icon: 'none' })
    }).finally(() => {
      this.setData({ submitting: false })
    })
  }
})
