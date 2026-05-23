function getAppInstance() {
  return getApp()
}

function getBaseUrl() {
  return getAppInstance().globalData.apiBaseUrl
}

function resolveAssetUrl(path) {
  if (!path) {
    return ''
  }
  if (/^https?:\/\//.test(path)) {
    return path
  }
  return `${getBaseUrl()}${path}`
}

function getToken() {
  return wx.getStorageSync('accessToken')
}

function saveCurrentUser(user) {
  const app = getAppInstance()
  app.globalData.currentUser = user
  wx.setStorageSync('currentUser', user)
}

function saveToken(token) {
  const app = getAppInstance()
  app.globalData.accessToken = token
  wx.setStorageSync('accessToken', token)
}

function clearSession() {
  const app = getAppInstance()
  app.globalData.currentUser = null
  app.globalData.accessToken = ''
  wx.removeStorageSync('currentUser')
  wx.removeStorageSync('accessToken')
}

function resolveRoleKey(roleName) {
  const normalized = (roleName || '').toLowerCase()
  if (normalized.includes('repair') || normalized.includes('维修')) {
    return 'repair'
  }
  if (normalized.includes('patrol') || normalized.includes('巡检')) {
    return 'patrol'
  }
  return 'default'
}

function resolveHomePath(roleKey) {
  if (roleKey === 'patrol') {
    return '/pages/patrol/home/index'
  }
  if (roleKey === 'repair') {
    return '/pages/repair/home/index'
  }
  return '/pages/index/index'
}

function normalizeUser(user) {
  if (!user) {
    return null
  }

  const roleKey = user.roleKey || resolveRoleKey(user.roleName)
  return {
    ...user,
    roleKey,
    homePath: user.homePath || resolveHomePath(roleKey)
  }
}

function request({ url, method = 'GET', data, auth = true }) {
  return new Promise((resolve, reject) => {
    const header = {
      'Content-Type': 'application/json'
    }

    if (auth && getToken()) {
      header.Authorization = `Bearer ${getToken()}`
    }

    wx.request({
      url: `${getBaseUrl()}${url}`,
      method,
      data,
      header,
      success(res) {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(res.data)
          return
        }

        if (res.statusCode === 401) {
          clearSession()
          wx.reLaunch({ url: '/pages/login/index' })
        }

        reject(res.data || { message: 'Request failed' })
      },
      fail(err) {
        reject(err || { message: 'Network error' })
      }
    })
  })
}

function upload({ url, filePath, name = 'file', auth = true }) {
  return new Promise((resolve, reject) => {
    const header = {}

    if (auth && getToken()) {
      header.Authorization = `Bearer ${getToken()}`
    }

    wx.uploadFile({
      url: `${getBaseUrl()}${url}`,
      filePath,
      name,
      header,
      success(res) {
        let data = {}

        try {
          data = JSON.parse(res.data || '{}')
        } catch (err) {
          reject({ message: 'Invalid server response' })
          return
        }

        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(data)
          return
        }

        if (res.statusCode === 401) {
          clearSession()
          wx.reLaunch({ url: '/pages/login/index' })
        }

        reject(data || { message: 'Upload failed' })
      },
      fail(err) {
        reject(err || { message: 'Upload failed' })
      }
    })
  })
}

const authApi = {
  login(payload) {
    return request({
      url: '/api/auth/login',
      method: 'POST',
      data: payload,
      auth: false
    }).then(res => {
      const user = normalizeUser(res.user)
      saveToken(res.accessToken)
      saveCurrentUser(user)
      return user
    })
  },

  switchRole(roleKey) {
    const currentUser = normalizeUser(wx.getStorageSync('currentUser'))
    if (!currentUser) {
      return Promise.resolve(null)
    }

    const nextUser = {
      ...currentUser,
      roleKey,
      homePath: resolveHomePath(roleKey)
    }
    saveCurrentUser(nextUser)
    return Promise.resolve(nextUser)
  },

  getCurrentUser() {
    const cached = normalizeUser(wx.getStorageSync('currentUser'))
    if (!getToken()) {
      return Promise.resolve(cached)
    }

    return request({ url: '/api/auth/me' })
      .then(user => {
        const normalizedUser = normalizeUser(user)
        saveCurrentUser(normalizedUser)
        return normalizedUser
      })
      .catch(() => cached)
  },

  logout() {
    return request({
      url: '/api/auth/logout',
      method: 'POST'
    })
      .catch(() => true)
      .then(() => {
        clearSession()
        return true
      })
  }
}

const patrolApi = {
  getDashboard() {
    return request({ url: '/api/mini/patrol/dashboard' })
  },

  getEquipmentList() {
    return request({ url: '/api/mini/equipment' })
  },

  submitInspection(payload) {
    return request({
      url: '/api/mini/patrol/inspections',
      method: 'POST',
      data: payload
    })
  },

  submitDefect(payload) {
    return request({
      url: '/api/mini/patrol/defects',
      method: 'POST',
      data: payload
    })
  },

  uploadDefectImage(filePath) {
    return upload({
      url: '/api/mini/patrol/defects/upload',
      filePath
    }).then(res => ({
      ...res,
      imagePreviewUrl: resolveAssetUrl(res.imageUrl)
    }))
  }
}

const repairApi = {
  getDashboard() {
    return request({ url: '/api/mini/repair/dashboard' })
  },

  listMaterials() {
    return request({ url: '/api/materials' })
  },

  submitRecord(payload) {
    return request({
      url: '/api/mini/repair/records',
      method: 'POST',
      data: payload
    })
  }
}

module.exports = {
  authApi,
  patrolApi,
  repairApi,
  resolveAssetUrl
}
