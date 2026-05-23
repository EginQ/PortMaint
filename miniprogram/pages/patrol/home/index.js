const { authApi, patrolApi } = require('../../../utils/api')

Page({
  data: {
    user: null,
    stats: null,
    equipmentList: [],
    recentDefects: []
  },

  onShow() {
    Promise.all([authApi.getCurrentUser(), patrolApi.getDashboard()])
      .then(([user, dashboard]) => {
        if (!user) {
          wx.reLaunch({ url: '/pages/login/index' })
          return
        }
        this.setData({
          user,
          stats: dashboard,
          equipmentList: dashboard.equipmentList,
          recentDefects: dashboard.recentDefects
        })
      })
      .catch(err => {
        wx.showToast({
          title: err.message || '数据加载失败',
          icon: 'none'
        })
      })
  },

  goInspection() {
    wx.navigateTo({ url: '/pages/patrol/inspection/index' })
  },

  goDefect() {
    wx.navigateTo({ url: '/pages/patrol/defect/index' })
  },

  goRoleCenter() {
    wx.navigateTo({ url: '/pages/index/index' })
  }
})
