const { patrolApi } = require('../../../utils/api')

const severityOptions = ['低', '中', '高']

Page({
  data: {
    equipmentOptions: [{ id: 0, label: '请选择设备' }],
    severityOptions,
    equipmentIndex: 0,
    severityIndex: 1,
    defectDesc: '',
    imageUrl: '',
    imagePreviewUrl: '',
    selectedEquipment: null,
    uploading: false,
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

  handleSeverityTap(e) {
    this.setData({ severityIndex: Number(e.currentTarget.dataset.index) })
  },

  handleDescInput(e) {
    this.setData({ defectDesc: e.detail.value })
  },

  chooseImage() {
    if (this.data.uploading) {
      return
    }

    wx.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: ({ tempFilePaths }) => {
        const [filePath] = tempFilePaths || []
        if (!filePath) {
          return
        }

        this.setData({ uploading: true })
        wx.showLoading({ title: '上传中', mask: true })

        patrolApi.uploadDefectImage(filePath)
          .then(res => {
            this.setData({
              imageUrl: res.imageUrl,
              imagePreviewUrl: res.imagePreviewUrl
            })
            wx.showToast({ title: '图片已上传', icon: 'success' })
          })
          .catch(err => {
            wx.showToast({
              title: err.message || '图片上传失败',
              icon: 'none'
            })
          })
          .finally(() => {
            wx.hideLoading()
            this.setData({ uploading: false })
          })
      }
    })
  },

  previewImage() {
    if (!this.data.imagePreviewUrl) {
      return
    }

    wx.previewImage({
      current: this.data.imagePreviewUrl,
      urls: [this.data.imagePreviewUrl]
    })
  },

  removeImage() {
    this.setData({
      imageUrl: '',
      imagePreviewUrl: ''
    })
  },

  submitDefect() {
    if (this.data.submitting || this.data.uploading) {
      return
    }

    if (!this.data.defectDesc.trim()) {
      wx.showToast({ title: '请输入缺陷描述', icon: 'none' })
      return
    }

    const equipment = this.data.equipmentOptions[this.data.equipmentIndex]
    if (!equipment || !equipment.id) {
      wx.showToast({ title: '请选择设备', icon: 'none' })
      return
    }

    this.setData({ submitting: true })

    patrolApi.submitDefect({
      equipId: equipment.id,
      defectDesc: this.data.defectDesc.trim(),
      severity: this.data.severityOptions[this.data.severityIndex],
      imageUrl: this.data.imageUrl
    }).then(() => {
      wx.showToast({ title: '缺陷已上报', icon: 'success' })
      setTimeout(() => wx.navigateBack(), 500)
    }).catch(err => {
      wx.showToast({ title: err.message || '提交失败', icon: 'none' })
    }).finally(() => {
      this.setData({ submitting: false })
    })
  }
})
