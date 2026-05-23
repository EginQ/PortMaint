const { authApi } = require('../../utils/api')

Page({
  data: {
    currentUser: null
  },

  onShow() {
    authApi.getCurrentUser().then(user => {
      if (!user) {
        wx.reLaunch({ url: '/pages/login/index' })
        return
      }
      this.setData({ currentUser: user })
    })
  },

  handleLogout() {
    authApi.logout().then(() => {
      wx.reLaunch({ url: '/pages/login/index' })
    })
  }
})
