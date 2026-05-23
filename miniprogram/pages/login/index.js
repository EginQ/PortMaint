const { authApi } = require('../../utils/api')

Page({
  data: {
    username: '',
    password: '',
    error: '',
    loading: false,
    quickAccounts: [
      { username: 'patrol01', password: '123456', label: '巡检账号' },
      { username: 'repair01', password: '123456', label: '维修账号' }
    ]
  },

  onShow() {
    authApi.getCurrentUser()
      .then(user => {
        if (user && user.homePath) {
          wx.reLaunch({ url: user.homePath })
        }
      })
      .catch(() => {})
  },

  handleUsernameInput(e) {
    this.setData({ username: e.detail.value, error: '' })
  },

  handlePasswordInput(e) {
    this.setData({ password: e.detail.value, error: '' })
  },

  useQuickAccount(e) {
    const { username, password } = e.currentTarget.dataset
    this.setData({ username, password, error: '' })
  },

  submitLogin() {
    const { username, password } = this.data

    if (!username || !password) {
      this.setData({ error: '请输入账号和密码' })
      return
    }

    this.setData({ loading: true, error: '' })

    authApi.login({ username, password })
      .then(user => {
        wx.reLaunch({ url: user.homePath })
      })
      .catch(err => {
        this.setData({ error: err.message || '登录失败，请重试' })
      })
      .finally(() => {
        this.setData({ loading: false })
      })
  }
})
