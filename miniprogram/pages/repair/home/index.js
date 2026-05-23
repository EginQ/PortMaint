const { authApi, repairApi } = require('../../../utils/api')

Page({
  data: {
    user: null,
    stats: null,
    defectTasks: [],
    planTasks: [],
    recentRecords: [],
    overdueMaintainList: [],
    dueSoonMaintainList: []
  },

  onShow() {
    Promise.all([authApi.getCurrentUser(), repairApi.getDashboard()])
      .then(([user, dashboard]) => {
        if (!user) {
          wx.reLaunch({ url: '/pages/login/index' })
          return
        }

        this.setData({
          user,
          stats: dashboard,
          defectTasks: dashboard.defectTasks || [],
          planTasks: dashboard.planTasks || [],
          recentRecords: dashboard.recentRecords || [],
          overdueMaintainList: dashboard.overdueMaintainList || [],
          dueSoonMaintainList: dashboard.dueSoonMaintainList || []
        })
      })
      .catch(err => {
        wx.showToast({
          title: err.message || '数据加载失败',
          icon: 'none'
        })
      })
  },

  goRecord() {
    wx.navigateTo({ url: '/pages/repair/record/index' })
  },

  goRoleCenter() {
    wx.navigateTo({ url: '/pages/index/index' })
  }
})
