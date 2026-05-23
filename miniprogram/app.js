App({
  globalData: {
    apiBaseUrl: 'http://127.0.0.1:8080',
    currentUser: null,
    accessToken: ''
  },

  onLaunch() {
    const currentUser = wx.getStorageSync('currentUser')
    const accessToken = wx.getStorageSync('accessToken')
    if (currentUser) {
      this.globalData.currentUser = currentUser
    }
    if (accessToken) {
      this.globalData.accessToken = accessToken
    }
  }
})
